"""Mean absolute RGB error in percent. Exclude system status/gesture areas and the mock device rim."""
from pathlib import Path
from statistics import mean
from PIL import Image, ImageChops, ImageStat
import sys

root = Path("build/shots")
scores = {}
for mode in sys.argv[1:]:
    refs = sorted((root / ("ref-" + mode)).glob("*.png"))
    if not refs:
        raise SystemExit("Missing reference " + mode)
    for ref in refs:
        actual = root / mode / ref.name
        with Image.open(ref) as source, Image.open(actual) as screen:
            box = (4, 40, source.width - 4, source.height - 34)
            a = source.convert("RGB").crop(box)
            b = screen.convert("RGB").resize(source.size, Image.Resampling.LANCZOS).crop(box)
            error = mean(ImageStat.Stat(ImageChops.difference(a, b)).mean) / 2.55
            scores.setdefault(ref.stem, []).append(error)
rows = sorted(scores, key=lambda k: mean(scores[k]), reverse=True)
report = ["screen mean " + " ".join(sys.argv[1:])]
for name in rows:
    values = scores[name]
    report.append(name + " " + " ".join(f"{v:.2f}" for v in [mean(values), *values]))
report.append("Worst 3: " + ", ".join(rows[:3]))
(root / "ranking.txt").write_text("\n".join(report) + "\n", encoding="utf-8")
print("\n".join(report))
