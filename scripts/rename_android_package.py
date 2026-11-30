#!/usr/bin/env python3
"""Rename the Android namespace and Kotlin package for Nexus Life."""
from pathlib import Path
import os

ROOT = Path(__file__).resolve().parents[1]
OLD = "com.shub39.grit"
NEW = "com.nexuslife"
SKIP_DIRS = {".git", ".gradle", ".idea", "build", ".kotlin"}

changed_files = 0
for current, dirs, files in os.walk(ROOT):
    dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
    for filename in files:
        path = Path(current) / filename
        try:
            raw = path.read_bytes()
            text = raw.decode("utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        updated = text.replace(OLD, NEW)
        if updated != text:
            path.write_text(updated, encoding="utf-8", newline="")
            changed_files += 1

# Move Kotlin/resource source folders from com/shub39/grit to com/nexuslife.
for current, dirs, files in os.walk(ROOT, topdown=False):
    directory = Path(current)
    if directory.name != "grit":
        continue
    parent = directory.parent
    if parent.name != "shub39" or parent.parent.name != "com":
        continue
    destination = parent.parent / "nexuslife"
    destination.mkdir(parents=True, exist_ok=True)
    for child in directory.iterdir():
        target = destination / child.name
        if target.exists():
            raise RuntimeError(f"Refusing to overwrite existing path: {target}")
        child.rename(target)
    directory.rmdir()
    parent.rmdir()

# Confirm no old namespace remains in tracked source/configuration files.
remaining = []
for current, dirs, files in os.walk(ROOT):
    dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
    for filename in files:
        path = Path(current) / filename
        try:
            if OLD in path.read_text(encoding="utf-8"):
                remaining.append(str(path.relative_to(ROOT)))
        except (UnicodeDecodeError, OSError):
            pass
if remaining:
    raise SystemExit("Old namespace remains in: " + ", ".join(remaining))

print(f"Package migration complete. Updated {changed_files} text files.")
print("Android namespace and Kotlin package: com.nexuslife")
