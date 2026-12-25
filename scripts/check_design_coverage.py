"""Check the prototype's incremental IDs. Route and layout audit remains separate."""
import json
import re
import sys
from pathlib import Path

root = Path("app/src/main")
states = json.loads(Path("docs/design/states/states.json").read_text(encoding="utf8"))
assert [s["number"] for s in states] == list(range(1, 46))
doc = Path("docs/DESIGN_COVERAGE.md")
markdown = doc.read_text(encoding="utf8")
tags = set()
dynamic = r"\$(?:\{[^}]+\}|\w+)"
def normalize(value):
    return re.sub(r"(?<=_)\d+(?=_|$)", "*", re.sub(dynamic, "*", value))

for path in root.rglob("*.kt"):
    code = re.sub(r"(?m)^\s*//.*$", "", path.read_text(encoding="utf8"))
    for line in code.splitlines():
        if path.name == "TestTags.kt" or re.search(
                r"\b(testTag|LifeCta|LifeChip|RoundIconButton|RoundCheckbox|EmptyState|Segment|SearchPill|NumberInput|FormInput|StreakBadge|MenuItem|Choice|QuickFoodRow)\b", line):
            tags.update(normalize(s) for s in re.findall(r'"([a-zA-Z_][^"\n]*)"', line))
    if 'testTag = { tab ->' in code:
        tags.update(re.findall(r'Tab\.\w+ -> "(preview_tab_\w+)"', code))
    tags.update("task_" + key for key in re.findall(r'\btask\("(\w+)"', code))
    tags.update(normalize(src+"_0") for src in re.findall(r'"((?:favorite|yesterday)_menu)"', code)
                if "TestTags.quickFood" in code)
    tags.update(normalize("fitness_"+s) for s in re.findall(r'TestTags.section\("(\w+)"', code))

ids = set()
rows = []
ok = 0
for state in states:
    i = state["number"]
    required = {normalize(s) for s in state["new_testids"]}
    missing = sorted(required - tags)
    status = "todo" if missing else "ada"
    if not missing:
        ids.add(30 if i == 32 else i)
        ok += 1
    rows.append(f"{i:02d} {state['name']} | {status} | {', '.join(missing) or '-'}")
    if "--update" in sys.argv:
        markdown, count = re.subn(rf"(?m)^(\| {i} \|.*\| )(todo|ada|cocok)( \|)$",
                                  lambda m: m[1]+status+m[3], markdown)
        assert count == 1
if "--update" in sys.argv:
    doc.write_text(markdown, encoding="utf8", newline="\n")
summary = f"{ok}/45 state lengkap, {len(ids)}/44 layar unik lengkap (ID)"
out = Path("build/coverage.txt")
out.parent.mkdir(exist_ok=True)
out.write_text("\n".join(rows+[summary])+"\n", encoding="utf8")
print(summary)
sys.exit(int(ok != 45))
