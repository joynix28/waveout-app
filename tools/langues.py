#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
"""Écrit les fichiers strings.xml à partir de tools/langues/*.txt (une ligne par texte : clé = texte).

    python3 tools/langues.py          écrit les fichiers
    python3 tools/langues.py verifier s'arrête s'il manque une phrase, ou si un %1$s s'est perdu
"""
import pathlib, re, sys
ICI = pathlib.Path(__file__).parent; RES = ICI.parent / "app/src/main/res"
def lire(l):
    d = {}
    for n in (ICI / f"langues/{l}.txt").read_text("utf-8").splitlines():
        if n.strip() and not n.startswith("#"): k, v = n.split(" = ", 1); d[k.strip()] = v.strip()
    # En français, rien ne doit séparer un mot de sa ponctuation double ni de ses guillemets.
    if l == "fr": d = {k: re.sub(r" (?=[:;!?»%])", "\u00a0", v).replace("« ", "«\u00a0").replace("%1$s Hz", "%1$s\u00a0Hz") for k, v in d.items()}
    return d
toutes = {f.stem: lire(f.stem) for f in (ICI / "langues").glob("*.txt")}; en = toutes["en"]; mal = 0
for l, d in sorted(toutes.items()):
    for k in en.keys() - d.keys(): print(f"{l} : il manque {k}"); mal += 1
    for k in d.keys() - en.keys(): print(f"{l} : {k} en trop"); mal += 1
    for k in en.keys() & d.keys():
        if sorted(re.findall(r"%\d\$\w", en[k])) != sorted(re.findall(r"%\d\$\w", d[k])): print(f"{l} : {k}, un %1$s s'est perdu"); mal += 1
    if "verifier" not in sys.argv:
        x = lambda v: v.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')
        f = RES / ("values" if l == "en" else f"values-{l}") / "strings.xml"; f.parent.mkdir(exist_ok=True)
        f.write_text('<?xml version="1.0" encoding="utf-8"?>\n<!-- Écrit par tools/langues.py -->\n<resources>\n' + "".join(f'    <string name="{k}">{x(v)}</string>\n' for k, v in d.items()) + "</resources>\n", "utf-8")
print(f"{len(en)} phrases, {len(toutes)} langues"); sys.exit(1 if mal and "verifier" in sys.argv else 0)
