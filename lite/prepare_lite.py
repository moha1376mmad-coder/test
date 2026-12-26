"""Build a minimal launcher + regular mirror variant without optional media add-on feature modules."""
from pathlib import Path
import sys
root = Path(sys.argv[1]).resolve()
settings = root / "settings.gradle"
text = settings.read_text(encoding="utf-8")
marker = "file('modules').eachDir {"
assert text.count(marker) == 1, "Pinned upstream module block changed"
settings.write_text(text[:text.index(marker)] + "\n// AutoLink Mirror Lite: optional dynamic media features intentionally omitted.\n", encoding="utf-8")
print("Keeping base app and utils; omitting optional media features.")
