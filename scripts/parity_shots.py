"""Capture only selected prototype routes on a disposable emulator build."""
import json, re, subprocess, sys, time
import xml.etree.ElementTree as ET
from pathlib import Path

pkg = "com.personallife.app.debug.shots"
out = Path("build/parity")
out.mkdir(exist_ok=True)
states = json.loads(Path("docs/design/states/states.json").read_text(encoding="utf8"))
routes = {
    "forms": [
        "tab_task task_add 22", "tab_task task_filter 21", "tab_task task_habits habit_add 23",
        "tab_journal journal_new 10", "tab_journal journal_filter 12", "tab_journal journal_row_1 14",
        "tab_journal reading_manage 15", "home_academic_card 3", "tab_journal reading_timer 16", "tab_journal reading_log 17",
        "tab_fitness workout_new 29", "tab_fitness workout_preset_0 28",
        "tab_fitness fitness_steps rest_break_3 31", "tab_fitness fitness_nutrition 33 nutrition_main_action 34"],
    "extras": ["tab_you you_profile 38", "tab_you you_apps apps_edit 39",
               "tab_you you_apps drawer_focus_toggle app_search :YouTube drawer_app_.* 4"],
    "overlays": ["daily_streak 8", "tab_task task_habits habit_streak 26",
                 "tab_you 35 you_apps 36", "tab_you you_bank_insight 37"],
    "screens": ["1 home_focus_toggle 2", "> 5 home_task_input :Latihan 6", "tab_journal 9 journal_search :pencarian 11",
                "tab_task 18 task_tab_upcoming 19 task_tab_done 20 task_habits 25",
                "tab_fitness 27 fitness_steps 30 32", "! > 7 tab_journal 13 tab_task 24"],
    "settings": ["tab_you you_settings 40 go_look 41", "tab_you you_settings go_permissions 42",
                 "tab_you you_settings go_battery 43", "tab_you you_settings you_backup_open 44",
                 "tab_you you_chat 45"],
    "large": ["1"],
}
def adb(*args):
    return subprocess.check_output(["adb", "-s", "emulator-5554", *args], timeout=90)

def shell(*args):
    return adb("shell", *args)

def tap(tag):
    for attempt in range(3):
        xml = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        if b"</hierarchy>" not in xml:
            continue
        nodes = ET.fromstring(xml[:xml.index(b"</hierarchy>")+12]).iter("node")
        ids = {n.get("resource-id"): n.get("bounds") for n in nodes if n.get("package")==pkg}
        for key, bounds in ids.items():
            if key and re.fullmatch(tag, key):
                l,t,r,b = map(int, re.findall(r"\d+", bounds))
                if b-t > 24:
                    shell("input","tap",str((l+r)//2),str((t+b)//2))
                    return
        if attempt < 2:
            scroll()
    raise RuntimeError((tag, list(ids)))

def scroll():
    shell("input","swipe","470","1660","470","655","380")
    time.sleep(.5)

group = sys.argv[1]
selected = routes[group] if group in routes else [r for g,rs in routes.items() if g!="large"
           for r in rs if set(r.split()) & set(group.split(","))]
if not selected or shell("getprop","ro.boot.qemu").strip()!=b"1":
    raise RuntimeError(group)
size = shell("wm","size").decode()
prior = size.split("Override size: ")[-1].strip() if "Override" in size else "reset"
failures = []
def seed(empty=False):
    if b"Success" not in shell("pm","clear",pkg):
        raise RuntimeError("Install the -Pshots build")
    if b"result=42" not in shell("am","broadcast","--include-stopped-packages","-n",
            pkg+"/com.personallife.app.DemoSeeder","--ez","emptyLists",str(empty).lower(),"--es","theme","DARK" if group=="large" else "LIGHT"):
        raise RuntimeError("Seeder")
    if int(shell("getprop","ro.build.version.sdk")) >= 33:
        shell("pm","grant",pkg,"android.permission.POST_NOTIFICATIONS")
try:
    shell("wm","size","1032x2236")
    shell("settings","put","system","font_scale","1.3" if group=="large" else "1.0")
    seed()
    for path in selected:
        try:
            if "reading_timer" in path:
                seed()
            if path.startswith("!"):
                seed(True)
            shell("am","force-stop",pkg)
            shell("am","start","-W","-n",pkg+"/com.personallife.app.MainActivity")
            time.sleep(1.4)
            for action in path.split():
                if action.isdecimal():
                    time.sleep(1.2)
                    name = "large.png" if group=="large" else states[int(action)-1]["image"]
                    (out/name).write_bytes(adb("exec-out","screencap","-p"))
                    print("shot",name)
                elif action == ">":
                    scroll()
                elif action.startswith(":"):
                    for letter in action[1:]:
                        shell("input","text",letter)
                    shell("input","keyevent","KEYCODE_BACK")
                elif action!="!":
                    tap(action)
                time.sleep(.65)
        except Exception as error:
            print(path, error)
            failures.append(path)
finally:
    shell("settings","put","system","font_scale","1.0")
    shell("wm","size",prior)
if failures:
    raise SystemExit(str(failures))
