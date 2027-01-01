#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
"""Écrit les quinze widgets : leur dessin, leur fiche, leur aperçu et leur déclaration dans AndroidManifest.xml.

    python3 tools/widgets.py

Chaque widget a son propre fichier, avec de vrais textes : Android 12 et plus s'en sert comme aperçu dans la liste des widgets.
"""
import pathlib, re
RES = pathlib.Path(__file__).parent.parent / "app/src/main/res"
NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
HEAD = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Écrit par tools/widgets.py -->\n'

def text(id, value, size, color="w_on", bold=False, extra=""):
    v = f'android:text="{value}"' if value else ""
    return f'<TextView android:id="@+id/{id}" android:layout_width="wrap_content" android:layout_height="wrap_content" {v} android:textSize="{size}sp" android:textColor="@color/{color}" {"android:textStyle=\"bold\"" if bold else ""} android:maxLines="1" android:ellipsize="end" {extra}/>'

def icon(id, drawable, size=24, color="w_on", extra=""):
    return f'<ImageView android:id="@+id/{id}" android:layout_width="{size}dp" android:layout_height="{size}dp" android:src="@drawable/{drawable}" android:tint="@color/{color}" android:importantForAccessibility="no" {extra}/>'

def round_(id, drawable, label, strong=False, size=48):
    return f'''<FrameLayout android:id="@+id/{id}" android:layout_width="{size}dp" android:layout_height="{size}dp" android:layout_marginStart="6dp" android:background="@drawable/{"w_strong" if strong else "w_soft"}" android:contentDescription="@string/{label}">
    <ImageView android:layout_width="22dp" android:layout_height="22dp" android:layout_gravity="center" android:src="@drawable/{drawable}" android:tint="@color/{"w_on_strong" if strong else "w_on"}" android:importantForAccessibility="no"/>
</FrameLayout>'''

def clock(size, extra='android:visibility="gone"', color="w_on"):
    return f'<Chronometer android:id="@+id/clock" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="{size}sp" android:textColor="@color/{color}" android:textStyle="bold" android:fontFeatureSettings="tnum" {extra}/>'

def card(body, orientation="vertical", gravity="center", pad=12, back="w_card"):
    return f'{HEAD}<LinearLayout {NS} android:id="@android:id/background" android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="{orientation}" android:gravity="{gravity}" android:padding="{pad}dp" android:background="@drawable/{back}" android:clipToOutline="true">\n{body}\n</LinearLayout>\n'

def one(drawable, title, sub):
    return card("\n".join([icon("icon", drawable, 28, "w_on_strong"), clock(18, color="w_on_strong"), text("title", f"@string/{title}", 14, "w_on_strong", True, 'android:layout_marginTop="4dp"'), text("sub", sub if ":" in sub else f"@string/{sub}", 12, "w_on_strong")]), pad=8, back="w_card_strong")

def column(inner): return f'<LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:orientation="vertical">{inner}</LinearLayout>'

def stepper(title, value):
    return f'''<LinearLayout android:id="@+id/stepper" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical">
{column(text("label", f"@string/{title}", 12, "w_dim") + text("value", value, 20, bold=True))}
{round_("minus", "ic_minus", "less")}{round_("plus", "ic_add", "greater")}{round_("play", "ic_play_arrow", "start", True)}
</LinearLayout>'''

def cell(id, drawable, label, back="w_soft_card"):
    return f'''<LinearLayout android:id="@+id/{id}" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:layout_margin="3dp" android:orientation="vertical" android:gravity="center" android:minHeight="48dp" android:background="@drawable/{back}">
{icon(id + "_icon", drawable, 22)}{text(id + "_text", f"@string/{label}", 12, extra='android:layout_marginTop="2dp" android:paddingHorizontal="4dp"')}
</LinearLayout>'''

def row(cells, weight=True): return f'<LinearLayout android:layout_width="match_parent" android:layout_height="{"0dp" if weight else "56dp"}" {"android:layout_weight=\"1\"" if weight else ""} android:orientation="horizontal">' + "\n".join(cells) + "</LinearLayout>"

SPEAKERS = [cell("t_all", "ic_volume_up", "target_all_short"), cell("t_bottom", "ic_down", "target_bottom_short"), cell("t_top", "ic_up", "target_top_short"), cell("t_ear", "ic_earpiece", "target_earpiece_short")]

TIMER = f'''<LinearLayout android:id="@+id/timer" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical">
{column(text("title", "@string/p_water", 13, "w_dim") + text("ready", "1:00", 24, bold=True) + clock(24))}
{round_("pause", "ic_pause", "pause")}{round_("more", "ic_add", "more_time")}{round_("play", "ic_play_arrow", "start", True)}
</LinearLayout>'''

# nom, dessin, largeur et hauteur en cases, icône de l'aperçu
ALL = [
    ("water", one("ic_drop", "p_water", "1:00"), 1, 1, "ic_drop"),
    ("dust", one("ic_dust", "p_dust", "0:45"), 1, 1, "ic_dust"),
    ("favourite", one("ic_play_arrow", "start", "w_favourite"), 2, 1, "ic_play_arrow"),
    ("timer", card(TIMER), 4, 1, "ic_schedule"),
    ("programs", card(row([cell("p_water", "ic_drop", "p_water"), cell("p_dust", "ic_dust", "p_dust"), cell("p_full", "ic_star", "p_full")]) + row([cell("p_earpiece", "ic_earpiece", "p_earpiece"), cell("p_mesh", "ic_mesh", "p_mesh"), cell("p_gentle", "ic_waves", "p_gentle")]), pad=8), 4, 2, "ic_waves"),
    ("speakers", card(row(SPEAKERS), pad=8), 4, 1, "ic_volume_up"),
    ("power", card(stepper("power", "90 %")), 4, 1, "ic_bolt"),
    ("duration", card(stepper("duration", "1:00")), 4, 1, "ic_hourglass"),
    ("frequency", card(stepper("frequency", "165 Hz")), 4, 1, "ic_tune"),
    ("last", card("\n".join([text("label", "@string/w_last", 12, "w_dim"), text("title", "@string/p_water", 18, bold=True), text("sub", "@string/k_water", 13, "w_dim")]), gravity="center_vertical"), 2, 1, "ic_history"),
    ("week", card(text("label", "@string/w_week", 12, "w_dim") + '<ImageView android:id="@+id/chart" android:layout_width="match_parent" android:layout_height="0dp" android:layout_weight="1" android:layout_marginTop="6dp" android:src="@drawable/w_bars" android:scaleType="fitXY" android:contentDescription="@string/w_week"/>', gravity="start"), 3, 2, "ic_report"),
    ("tip", card(f'<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:gravity="center_vertical">{icon("icon", "ic_info", 22, "w_strong")}<TextView android:id="@+id/title" android:layout_width="0dp" android:layout_weight="1" android:layout_height="wrap_content" android:layout_marginHorizontal="10dp" android:text="@string/tip_1" android:textSize="14sp" android:textColor="@color/w_on" android:maxLines="5" android:ellipsize="end"/>{round_("plus", "ic_chevron_right", "next")}</LinearLayout>'), 4, 1, "ic_info"),
    ("board", card(TIMER + row([cell("p_water", "ic_drop", "p_water"), cell("p_dust", "ic_dust", "p_dust"), cell("p_full", "ic_star", "p_full")]) + f'<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:gravity="center_vertical" android:paddingVertical="8dp">{column(text("label", "@string/power", 12, "w_dim") + text("value", "90 %", 20, bold=True))}{round_("minus", "ic_minus", "less")}{round_("plus", "ic_add", "greater")}</LinearLayout>' + row(SPEAKERS)), 4, 4, "ic_widgets"),
    ("check", one("ic_mic", "w_check", "tab_check"), 2, 1, "ic_mic"),
    ("buzz", one("ic_vibration", "vibration", "buzz_strong"), 2, 1, "ic_vibration"),
]
CELL = {1: 48, 2: 110, 3: 180, 4: 250}

# Ce qu'Android accepte dans un widget ; le reste donne « Impossible de charger le widget » sur le téléphone, sans rien dire à la compilation.
ADMIS = {"LinearLayout", "FrameLayout", "TextView", "ImageView", "Chronometer"}
def main():
    for name, layout, *_ in ALL:
        if autres := set(re.findall(r"<([A-Z]\w+)", layout)) - ADMIS: raise SystemExit(f"{name} : {autres} est interdit dans un widget")
    for old in list((RES / "layout").glob("w_*.xml")) + list((RES / "xml").glob("w_*.xml")) + list((RES / "drawable").glob("w_see_*.xml")): old.unlink()
    receivers = []
    for name, layout, w, h, pic in ALL:
        (RES / f"layout/w_{name}.xml").write_text(layout)
        (RES / f"drawable/w_see_{name}.xml").write_text(f'{HEAD}<layer-list {NS}><item android:drawable="@drawable/w_card_strong" android:width="96dp" android:height="96dp"/><item android:drawable="@drawable/{pic}" android:width="48dp" android:height="48dp" android:gravity="center"/></layer-list>\n')
        (RES / f"xml/w_{name}.xml").write_text(f'{HEAD}<appwidget-provider {NS} android:minWidth="{CELL[w]}dp" android:minHeight="{CELL[h]}dp" android:targetCellWidth="{w}" android:targetCellHeight="{h}" android:minResizeWidth="{48 if w < 3 else 180}dp" android:minResizeHeight="{48 if h < 4 else 180}dp" android:resizeMode="horizontal|vertical" android:updatePeriodMillis="0" android:initialLayout="@layout/w_{name}" android:previewLayout="@layout/w_{name}" android:previewImage="@drawable/w_see_{name}" android:description="@string/wd_{name}" android:widgetCategory="home_screen|keyguard"/>\n')
        receivers.append(f'''        <receiver android:name=".widget.{name.capitalize()}Widget" android:exported="true" android:label="@string/wn_{name}">
            <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/w_{name}" />
        </receiver>''')
    m = RES.parent / "AndroidManifest.xml"; s = m.read_text()
    m.write_text(re.sub(r"(<!-- widgets -->\n).*?(\s*<!-- /widgets -->)", lambda k: k[1] + "\n".join(receivers) + k[2], s, flags=re.S))
    print(len(ALL), "widgets")
main()
