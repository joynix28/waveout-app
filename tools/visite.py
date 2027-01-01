#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
"""Ouvre l'application sur un téléphone simulé, touche chaque écran et le photographie. S'arrête en erreur si elle se ferme toute seule.

    python3 tools/visite.py <apk> <dossier> <version d'Android> [langue]
"""
import pathlib, re, subprocess, sys, time
import xml.etree.ElementTree as X
APK, OUT, API = sys.argv[1], pathlib.Path(sys.argv[2]), int(sys.argv[3]); PKG = "io.github.joynix28.waveout"; OUT.mkdir(parents=True, exist_ok=True); miss = []
LANG = sys.argv[4] if len(sys.argv) > 4 else "fr"
def texts(l): return dict(n.split(" = ", 1) for n in (pathlib.Path(__file__).parent / f"langues/{l}.txt").read_text("utf-8").splitlines() if " = " in n)
FR, HERE = texts("fr"), texts(LANG); SAME = {v: HERE[k] for k, v in reversed(FR.items())}
def tr(t): return SAME.get(t, t)
def plain(t): return (t or "").replace("\u00a0", " ")
def sh(*a, t=60): return subprocess.run(["adb", *a], capture_output=True, text=True, timeout=t, errors="replace").stdout
def shell(c, t=60): return sh("shell", c, t=t)
def tree():
    for _ in range(5):
        shell("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml"); s = shell("cat /sdcard/u.xml")
        if s.startswith("<?xml"):
            x = X.fromstring(s); w = [n for n in x.iter("node") if n.get("text") in ("Wait", "Attendre") and n.get("package") == "android"]
            # Le lanceur du téléphone simulé cale parfois : sa fenêtre cacherait tout le reste.
            if w: a, b, c, d = map(int, re.findall(r"\d+", w[0].get("bounds"))); shell(f"input tap {(a + c) // 2} {(b + d) // 2}"); time.sleep(2); continue
            return x
        time.sleep(1)
    return X.Element("x")
def find(t, last=False):
    t = tr(t)
    r = [n for n in tree().iter("node") if t in (plain(n.get("text")), plain(n.get("content-desc")))]
    return r[-1 if last else 0] if r else None
def tap(t, last=False, wait=1.5, tries=1):
    for _ in range(tries):
        n = find(t, last)
        if n is not None:
            a, b, c, d = map(int, re.findall(r"\d+", n.get("bounds"))); shell(f"input tap {(a + c) // 2} {(b + d) // 2}"); time.sleep(wait); return True
        shell("input swipe 540 1700 540 900 300"); time.sleep(1)
    miss.append(t); print("introuvable :", t); return False
def stop():
    """Arrête par la touche média : la séance y répond comme à celle d'un casque."""
    shell("cmd media_session dispatch stop" if API >= 28 else "input keyevent 86"); time.sleep(2)
def photo(n): time.sleep(.6); (OUT / f"{n}.png").write_bytes(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout)
def down(k=1):
    for _ in range(k): shell("input swipe 540 1800 540 700 400"); time.sleep(1)
def up():
    for _ in range(5): shell("input swipe 540 700 540 2000 150")
    time.sleep(1)
sh("install", "-r", APK, t=180); shell("logcat -c"); shell("settings put system screen_off_timeout 1800000"); shell("settings put global hide_error_dialogs 1")
# Une eau qui bouge sans fin empêche uiautomator de lire l'écran : on visite sans animations, et on les remet à la fin.
shell("settings put global animator_duration_scale 0")
if API >= 33: shell(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS"); shell(f"cmd locale set-app-locales {PKG} --locales {LANG}")
shell(f"pm grant {PKG} android.permission.RECORD_AUDIO")
shell(f"am start -W -n {PKG}/.MainActivity"); time.sleep(6)
if API < 33: tap({"fr": "Français", "en": "English"}[LANG])
photo("00-bienvenue")
for i in range(1, 6): tap("Suivant"); photo(f"0{i}-didacticiel")
tap("C'est parti"); tap("Plus", last=True)
if API >= 31 and tap("Apparence et langue", tries=2): tap("Couleurs du fond d'écran"); shell("input keyevent 4"); time.sleep(1)
shell("input keyevent 4"); time.sleep(1.5); photo("10-nettoyer"); down(); photo("11-nettoyer"); down(); photo("12-nettoyer"); up()
n = [x for x in tree().iter("node") if (x.get("text") or "").startswith(tr("Démarrer"))]
if n: a, b, c, d = map(int, re.findall(r"\d+", n[0].get("bounds"))); shell(f"input tap {(a + c) // 2} {(b + d) // 2}"); time.sleep(6)
else: miss.append("Démarrer")
photo("20-seance"); playing = PKG in shell("dumpsys activity services " + PKG + " | grep -i isForeground=true") or "isForeground=true" in shell(f"dumpsys activity services {PKG}")
print("service au premier plan :", playing); audio = shell("dumpsys audio | grep -i -A2 'AudioPlaybackConfiguration' | tail -12"); print(audio); vol = shell("dumpsys media.audio_flinger | grep -iE 'Standby|Sample rate' | head"); print(vol)
if not playing: miss.append("le service ne joue pas")
shell("cmd statusbar expand-notifications"); time.sleep(2); photo("21-notification"); shell("cmd statusbar collapse"); time.sleep(1)
shell("input keyevent 4"); time.sleep(1.5); photo("22-reduite"); stop(); photo("23-apres")
tap("Programmes", last=True); photo("30-programmes"); tap("Eau", wait=2); photo("31-programme")
tap("Labo", last=True); photo("40-labo"); tap("Écouter"); time.sleep(2); photo("41-labo-joue"); stop(); down(); photo("42-labo"); down(); photo("43-labo"); down(); photo("44-labo")
tap("Vérifier", last=True); photo("50-verifier"); down(); photo("51-verifier")
if tap("Mesurer", tries=3, wait=18): photo("52-mesure")
tap("Plus", last=True); photo("60-plus")
for i, t in enumerate(["Téléphone mouillé", "Comment ça marche", "Journal", "Widgets", "Apparence et langue", "Séance et volume", "Mode Shizuku", "À propos"]):
    up()
    if tap(t, tries=3):
        if find(tr("Retour")) is None: print("pas ouvert du premier coup :", t); tap(t)
        photo(f"7{i}")
        if t == "Widgets":
            for w in ("Eau express", "Poussière express", "Mon programme", "Six programmes", "Haut-parleurs", "Chrono", "Puissance", "Durée", "Fréquence", "Dernière séance", "Semaine", "Conseil", "Tableau de bord"):
                if tap(w, tries=4):
                    ok = [x for x in tree().iter("node") if re.match(r"(?i)(add|ajouter)( |$)", x.get("text") or "") and x.get("package") != PKG]
                    if ok: a, b, c, d = map(int, re.findall(r"\d+", ok[-1].get("bounds"))); shell(f"input tap {(a + c) // 2} {(b + d) // 2}"); time.sleep(1.5)
                    else: miss.append("poser " + w); photo("77-poser"); shell("input keyevent 4")
        shell("input keyevent 4"); time.sleep(1.2)
shell(f"am start -W -n {PKG}/.MainActivity"); time.sleep(2); shell("cmd uimode night yes"); time.sleep(2); up(); tap("Nettoyer", last=True); photo("80-nuit"); tap("Labo", last=True); photo("81-nuit-labo")
shell("input swipe 200 2260 900 2260 900"); photo("82-goutte"); shell("cmd uimode night no")
shell("wm size 2400x1080"); time.sleep(4); tap("Nettoyer", last=True); photo("83-paysage"); shell("wm size 1600x2560; wm density 280"); time.sleep(4); photo("85-tablette"); shell("wm size reset; wm density reset"); time.sleep(3)
shell("settings put system font_scale 1.8"); time.sleep(3); tap("Nettoyer", last=True); photo("84-grand-texte"); shell("settings put system font_scale 1.0")
shell("settings put global animator_duration_scale 1"); shell(f"am force-stop {PKG}"); shell(f"am start -W -n {PKG}/.MainActivity"); time.sleep(5)
for i in range(3): shell("input swipe 950 1200 150 1200 250"); time.sleep(1)
subprocess.Popen(["adb", "shell", "input swipe 200 2230 900 2230 2500"]); time.sleep(1.4); photo("86-goutte-tiree"); time.sleep(2); photo("87-goutte-posee")
shell("input keyevent 3"); time.sleep(2)
for i in range(6): photo(f"9{i}-accueil"); shell("input swipe 900 1100 150 1100 200"); time.sleep(1.5)
log = sh("logcat", "-d", "-v", "time", t=60); (OUT / "journal.txt").write_text("\n".join(l for l in log.splitlines() if re.search(r"waveout|AndroidRuntime|FATAL|ANR in|AudioTrack|RemoteViews", l, re.I))[-400000:])
dead = [m.start() for m in re.finditer(r"FATAL EXCEPTION|ANR in " + re.escape(PKG), log)]; mine = [log[i:i + 2500] for i in dead if PKG in log[i:i + 600]]
(OUT / "resume.txt").write_text("arrêts : %d\nintrouvables : %s\nservice : %s\n\n%s\n%s" % (len(mine), miss, playing, audio, "\n\n".join(mine)))
print((OUT / "resume.txt").read_text()); sys.exit(1 if mine else 0)
