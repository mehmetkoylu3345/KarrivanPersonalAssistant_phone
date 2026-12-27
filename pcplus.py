"""Güncelleme bildirimi, ayar yedeği, zamanlı rutinler, pil/disk uyarısı."""
import base64
import ctypes
import datetime
import hashlib
import json
import os
import re
import shutil
import threading
import time

import requests
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

# izin anahtarları yedekten geri yüklenmez: elle açılmalı
NO_RESTORE = ("groq_key", "remote_code", "remote_enabled", "remote_allow_close", "agent_enabled", "lan_transfer")


def _dir(app):
    return os.path.dirname(app.cfg_path)


def _schedule(app, data=None):
    path = os.path.join(_dir(app), "schedule.json")
    if data is not None:
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False)
        return data
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return {}


def check_update(app):
    try:
        tag = requests.get(f"https://api.github.com/repos/{app.repo}/releases/latest",
                           timeout=15).json().get("tag_name", "")
        num = lambda v: tuple(int(x) for x in re.findall(r"\d+", v))
        if tag and num(tag) > num(app.version):
            return f"Yeni sürüm var: {tag}\nhttps://github.com/{app.repo}/releases/latest"
        return ""
    except Exception:
        return None


def find_phone(app):
    code = "".join(c for c in str(app.cfg.get("remote_code", "")).upper() if c.isalnum())
    if not code:
        return "Önce telefonu eşleştir."
    sha = lambda s: hashlib.sha256(s.encode()).digest()
    nonce = os.urandom(12)
    body = base64.b64encode(nonce + AESGCM(sha("findkey" + code)).encrypt(nonce, str(int(time.time())).encode(), None))
    relay = (app.cfg.get("remote_relay") or "https://ntfy.sh").strip().rstrip("/")
    try:
        requests.post(f"{relay}/kfind{sha('find' + code)[:16].hex()}", data=body, timeout=15).raise_for_status()
    except Exception:
        return "Telefona ulaşılamadı."
    return "Alarm isteği gönderildi. Telefonda “Telefonumu bul” açıksa birkaç saniyede çalar."


def style(name, gender=""):
    tone = {"pasif": "Sakin, çekingen ve yumuşak konuş; fikir dayatma.",
            "agresif": "Sert, iğneleyici ve sabırsız konuş; hakaret ve küfür etme.",
            "küfürcü": "Argo ve küfürlü, sert bir kanka gibi konuş (lan, ulan, kahretsin, hay ... gibi); cinsel, aileye, dine ya da kimliğe yönelik küfür ve aşağılama yok.",
            "anne": "Şefkatli, sakin ve yumuşak bir anne gibi konuş: merak et, nazikçe hatırlat, gerektiğinde yemek ve uyku gibi şeyleri sor ama bunaltma."}.get(name)
    child = {"erkek": "oğlum", "kadın": "kızım"}.get(gender)
    if name == "anne":
        tone += f" Kullanıcıya '{child}' diye seslen." if child else " 'Canım', 'yavrum' gibi seslen; cinsiyet varsayma."
    if not tone:
        return ""
    return (" Üslup: " + tone + " Üslup yalnızca ifade biçimini etkiler: bilgiler, sayılar, uyarılar ve "
            "yapılan işlem normal haliyle aynı ve doğru olmalı. Kullanıcı üzgün ya da acil durumdaysa üslubu bırak.")


def focus(app, minutes):
    app.cfg["reminders"].append({"at": time.time() + minutes * 60, "text": "Odak süresi bitti, mola ver."})
    app.save_settings()
    running = os.popen("tasklist").read().lower()
    found = [p for p in ("discord.exe", "steam.exe", "epicgameslauncher.exe", "telegram.exe") if p in running]
    if found and app.confirm_always("Odak modu: şunlar kapatılsın mı?\n" + ", ".join(found)):
        for p in found:
            os.system(f"taskkill /IM {p} >nul 2>&1")  # zorlamadan kapat
    return f"{minutes} dakikalık odak başladı."


def clip_task(app, instruction, done):
    import pyperclip
    text = str(pyperclip.paste() or "").strip()
    if not text:
        return "Önce metni kopyala."
    if len(text) > 8000:
        return "Metin çok uzun (en çok 8000 karakter)."
    try:
        out = app.chat_call([{"role": "system", "content": instruction}, {"role": "user", "content": text}],
                            app.cfg["model"], 0.2).strip()
    except Exception as e:
        return f"Yapılamadı: {e}"
    pyperclip.copy(out)
    return f"{done} (panoya kopyalandı):\n{out}"


def calendar(app, t):
    path = os.path.join(_dir(app), "calendar.json")
    try:
        with open(path, encoding="utf-8") as f:
            events = json.load(f)
    except (OSError, ValueError):
        events = []
    add = re.match(r"^takvime ekle (\d{1,2})[./](\d{1,2}) (\d{1,2})[:.](\d{2}) (.+)$", t)
    rem = re.match(r"^takvimden sil (\d+)$", t)
    now = datetime.datetime.now()
    if add:
        d, mo, h, mi = (int(x) for x in add.groups()[:4])
        try:
            when = datetime.datetime(now.year, mo, d, h, mi)
            if when < now:
                when = when.replace(year=now.year + 1)
        except ValueError:
            return "Tarih ya da saat geçersiz."
        events.append({"at": when.timestamp(), "text": add[5]})
        app.cfg["reminders"].append({"at": when.timestamp(), "text": add[5]})
        app.save_settings()
    events = sorted((e for e in events if e["at"] > now.timestamp() - 86400), key=lambda e: e["at"])
    if rem:
        i = int(rem[1]) - 1
        if not 0 <= i < len(events):
            return "O numarada kayıt yok."
        gone = events.pop(i)
        app.cfg["reminders"] = [r for r in app.cfg["reminders"]
                                if (r.get("at"), r.get("text")) != (gone["at"], gone["text"])]
        app.save_settings()
    with open(path, "w", encoding="utf-8") as f:
        json.dump(events, f, ensure_ascii=False)
    return "\n".join(f"{n}. {datetime.datetime.fromtimestamp(e['at']):%d.%m.%Y %H:%M} {e['text']}"
                     for n, e in enumerate(events, 1)) or "Takvim boş."


def send_phone(app, payload):
    code = "".join(c for c in str(app.cfg.get("remote_code", "")).upper() if c.isalnum())
    sha = lambda s: hashlib.sha256(s.encode()).digest()
    nonce = os.urandom(12)
    body = base64.b64encode(nonce + AESGCM(sha("findkey" + code)).encrypt(nonce, payload.encode(), None))
    relay = (app.cfg.get("remote_relay") or "https://ntfy.sh").strip().rstrip("/")
    requests.post(f"{relay}/kfind{sha('find' + code)[:16].hex()}", data=body, timeout=15).raise_for_status()


def call_task(app, at, job):
    if not app.cfg.get("remote_code"):
        return "Önce telefonu eşleştir."
    kind = ("mail" if re.search(r"e-?posta|mail", job) else "whatsapp" if "whatsapp" in job
            else "sms" if "sms" in job else "info")
    try:
        text = app.chat_call([{"role": "system", "content": "İstenen metni Türkçe ve kısa yaz. E-postaysa ilk satır 'Konu: ...' olsun. Uydurma. Yalnızca metni yaz."},
                              {"role": "user", "content": job}], app.cfg["model"], 0.4).strip()[:1500]
    except Exception:
        text = job
    path = os.path.join(_dir(app), "calls.json")
    try:
        with open(path, encoding="utf-8") as f:
            items = json.load(f)
    except (OSError, ValueError):
        items = []
    when = datetime.datetime.combine(datetime.date.today(), datetime.time(*map(int, at.split(":"))))
    if when <= datetime.datetime.now():
        when += datetime.timedelta(days=1)
    items.append({"at": when.timestamp(), "type": kind, "text": text})
    with open(path, "w", encoding="utf-8") as f:
        json.dump(items, f, ensure_ascii=False)
    return f"Saat {at}'te telefonun aranacak (Karrivan açık kalmalı):\n{text}"


def due_calls(app):
    path = os.path.join(_dir(app), "calls.json")
    try:
        with open(path, encoding="utf-8") as f:
            items = json.load(f)
    except (OSError, ValueError):
        return
    now = time.time()
    keep = [i for i in items if i["at"] > now]
    if len(keep) == len(items):
        return
    for i in items:
        if i["at"] <= now and now - i["at"] < 600:
            send_phone(app, json.dumps({"t": int(now), "type": i["type"], "text": i["text"]}, ensure_ascii=False))
    with open(path, "w", encoding="utf-8") as f:
        json.dump(keep, f, ensure_ascii=False)


STARTED = time.time()


def session_summary(app):
    today = time.strftime("%d.%m")
    try:
        with open(os.path.join(_dir(app), "islem.log"), encoding="utf-8") as f:
            lines = [x for x in f.read().splitlines() if x.startswith(today) and "oturum özeti" not in x]
    except OSError:
        lines = []
    minutes = int((time.time() - STARTED) / 60)
    out = f"Bu oturum {minutes // 60} sa {minutes % 60} dk açık. Bugün {len(lines)} komut verdin."
    if lines:
        out += "\nSon işlemler:\n" + "\n".join(lines[-8:])
    return out


def write_video(app, kind, topic):
    ask = ("3 farklı kısa video fikri ver; her birine başlık ve ilk 3 saniye için bir giriş cümlesi yaz." if kind == "fikri"
           else "Bir video açıklaması ve 5 etiket yaz. Verilmeyen bilgiyi uydurma.")
    try:
        return app.chat_call([{"role": "system", "content": "Türkçe yaz. " + ask},
                              {"role": "user", "content": topic}], app.cfg["model"], 0.7).strip()
    except Exception as e:
        return f"Hazırlanamadı: {e}"


def command(app, t):
    if t == "oturum özeti":
        return session_summary(app)
    v = re.match(r"^video (fikri|açıklaması)\s*[:,]?\s+(.+)$", t)
    if v:
        return write_video(app, v[1], v[2])
    if t in ("mini pencere", "küçük pencere"):
        import overlay
        app.ui(lambda: overlay.mini(app).open())
        return "Küçük pencere açıldı."
    n = re.match(r"^telefonu(?:mu)? ara(?:\s*[:,]\s*(.+))?$", t)
    if n:
        if not app.cfg.get("remote_code"):
            return "Önce telefonu eşleştir."
        try:
            send_phone(app, json.dumps({"t": int(time.time()), "type": "info",
                                        "text": (n[1] or "Bilgisayardan seni arıyorum.")[:1000]}, ensure_ascii=False))
        except Exception:
            return "Telefona ulaşılamadı."
        return "Arama isteği gönderildi."
    c = re.match(r"^(?:saat )?([01]?\d|2[0-3])[:. ]([0-5]\d)(?:'?[dt]?[ae])? (.*(?:tasla|mesaj|ara beni|beni ara|sor).*)$", t)
    if c:
        return call_task(app, f"{int(c[1]):02d}:{c[2]}", c[3])
    if t in ("metni düzelt", "panoyu düzelt"):
        return clip_task(app, "Metnin yazım ve dil bilgisi hatalarını düzelt. Anlamı ve üslubu koru. Yalnızca düzeltilmiş metni yaz.", "Düzeltildi")
    if t == "toplantı notu çıkar":
        return clip_task(app, "Toplantı dökümünden Türkçe not çıkar: kararlar, yapılacaklar (kim, ne zaman), açık konular. Metinde olmayanı uydurma.", "Toplantı notu")
    if t == "takvim" or t.startswith(("takvime ekle ", "takvimden sil ")):
        return calendar(app, t)
    m = re.match(r"^yerel model (\S+)$", t)
    if m:
        app.cfg["local_model"] = "" if m[1] == "kapat" else m[1]
        app.save_settings()
        return "İnternet modeline dönüldü." if m[1] == "kapat" else f"Sohbet artık bu bilgisayardaki {m[1]} ile (Ollama açık olmalı)."
    f = re.match(r"^(?:odak(?: modu)?\s*(\d+)?|(\d+)\s*(saat|dakika|dk) .*(?:çalışacağım|odaklanacağım))$", t)
    if f:
        n = int(f[1] or f[2] or 25)
        return focus(app, max(1, min(1440, n * 60 if f[3] == "saat" else n)))
    g = re.match(r"^cinsiyet(?:im)? (erkek|kadın|yok)$", t)
    if g:
        app.cfg["gender"] = "" if g[1] == "yok" else g[1]
        app.save_settings()
        return "Cinsiyet ayarı kaydedildi."
    m = re.match(r"^kişilik (normal|pasif|agresif|küfürcü|anne)$", t)
    if m:
        app.cfg["personality"] = m[1]
        app.save_settings()
        return f"Kişilik: {m[1]}."
    if t in ("telefonumu bul", "telefonu bul"):
        return find_phone(app)
    backup = os.path.join(os.path.expanduser("~"), "Documents", "Karrivan-yedek.json")
    if t in ("güncelleme kontrol", "güncelleme var mı"):
        r = check_update(app)
        return "Güncelleme kontrol edilemedi." if r is None else r or "Sürümün güncel."
    if t == "ayar yedeği al":
        os.makedirs(os.path.dirname(backup), exist_ok=True)
        with open(backup, "w", encoding="utf-8") as f:
            json.dump({k: v for k, v in app.cfg.items() if k not in ("groq_key", "remote_code")},
                      f, ensure_ascii=False, indent=1)
        return f"Yedek alındı (anahtarlar hariç): {backup}"
    if t == "ayar yedeğini yükle":
        try:
            with open(backup, encoding="utf-8") as f:
                data = json.load(f)
        except (OSError, ValueError):
            return "Yedek dosyası bulunamadı ya da bozuk."
        for k, v in data.items():
            if k in app.cfg and k not in NO_RESTORE and type(v) is type(app.cfg[k]):
                app.cfg[k] = v
        app.save_settings()
        return "Yedek yüklendi. Uygulamayı yeniden başlat."
    m = re.match(r"^rutin zamanla (.+) ([01]?\d|2[0-3])[:.]([0-5]\d)$", t)
    if m:
        data = _schedule(app)
        data[m[1]] = f"{int(m[2]):02d}:{m[3]}"
        _schedule(app, data)
        return f"“{m[1]}” her gün {data[m[1]]} saatinde çalışacak (uygulama açıkken)."
    if t.startswith("rutin zamanını sil "):
        data = _schedule(app)
        if data.pop(t[19:].strip(), None) is None:
            return "Bu rutin zamanlanmamış."
        _schedule(app, data)
        return "Zamanlama silindi."
    return None


class _Power(ctypes.Structure):
    _fields_ = [("ac", ctypes.c_byte), ("flag", ctypes.c_byte), ("percent", ctypes.c_ubyte),
                ("saver", ctypes.c_byte), ("life", ctypes.c_ulong), ("full", ctypes.c_ulong)]


def _loop(app):
    say = lambda text: app.ui(lambda: app.add_msg("🔔", text))
    news = check_update(app)
    if news:
        say(news)
    ran, warned = set(), set()
    while True:
        try:
            now, today = time.strftime("%H:%M"), time.strftime("%Y-%m-%d")
            for name, at in _schedule(app).items():
                if at == now and (name, today) not in ran:
                    ran.add((name, today))
                    say(app.routine_command(name) or f"“{name}” adlı rutin bulunamadı.")
            due_calls(app)
            p = _Power()
            low = bool(ctypes.windll.kernel32.GetSystemPowerStatus(ctypes.byref(p))) and p.ac == 0 and p.percent <= 20
            full = shutil.disk_usage(os.path.expanduser("~")).free < 5 * 1024 ** 3
            for key, bad, text in (("pil", low, f"Pil azaldı: %{p.percent}"), ("disk", full, "Diskte 5 GB'tan az yer kaldı.")):
                if bad and key not in warned:
                    warned.add(key)
                    say(text)
                elif not bad:
                    warned.discard(key)
        except Exception:
            pass
        time.sleep(20)


def start(app):
    threading.Thread(target=_loop, args=(app,), daemon=True).start()
