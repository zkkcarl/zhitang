#!/usr/bin/env python3
"""Subset the Noto Sans SC Medium font to the same app-glyph set as Regular,
plus a list of common Chinese characters (e.g. 3500一级汉字)."""
from __future__ import annotations

import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC_FONT = ROOT / "scripts/font-temp/NotoSansCJKsc-Medium.otf"
OUT_FONT = ROOT / "Common/src/main/res/font/noto_sans_sc_medium.ttf"

APP_GLYPHS_FILE = ROOT / "scripts/dist/noto_sc_glyphs.txt"
COMMON_CHARS_FILE = ROOT / "scripts/font-temp/common3500.txt"
TEXT_OUT = ROOT / "scripts/dist/noto_sc_medium_text.txt"

STRING_DIRS = [
    ROOT / "Common/src/main/res/values",
    ROOT / "Common/src/main/res/values-zh",
]


def collect_chars() -> str:
    chars = set(chr(c) for c in range(0x20, 0x7F))  # printable ASCII
    chars.update("·•→←↑↓↔℃‰—–…“”‘’「」『』【】（）")

    # App strings
    tag_re = re.compile(r"<[^>]+>")
    for directory in STRING_DIRS:
        if not directory.is_dir():
            continue
        for xml_path in directory.glob("*.xml"):
            try:
                tree = ET.parse(xml_path)
            except ET.ParseError:
                text = xml_path.read_text(encoding="utf-8", errors="ignore")
                chars.update(tag_re.sub("", text))
                continue
            for elem in tree.iter():
                if elem.text:
                    chars.update(elem.text)
                if elem.tail:
                    chars.update(elem.tail)
                for value in elem.attrib.values():
                    chars.update(value)

    # Existing regular glyph list (covers whatever the previous subset kept)
    if APP_GLYPHS_FILE.is_file():
        chars.update(APP_GLYPHS_FILE.read_text(encoding="utf-8"))

    # Common Chinese characters
    if COMMON_CHARS_FILE.is_file():
        chars.update(COMMON_CHARS_FILE.read_text(encoding="utf-8"))

    return "".join(sorted(c for c in chars if ord(c) >= 0x20))


def main() -> int:
    if not SRC_FONT.is_file():
        print(f"missing source font: {SRC_FONT}", file=sys.stderr)
        return 1

    glyphs = collect_chars()
    TEXT_OUT.parent.mkdir(parents=True, exist_ok=True)
    TEXT_OUT.write_text(glyphs, encoding="utf-8")
    print(f"collected {len(glyphs)} codepoints")

    tmp = OUT_FONT.with_suffix(".subset.ttf")
    cmd = [
        sys.executable,
        "-m",
        "fontTools.subset",
        str(SRC_FONT),
        f"--text-file={TEXT_OUT}",
        "--layout-features=*",
        "--glyph-names",
        "--symbol-cmap",
        "--legacy-cmap",
        "--notdef-glyph",
        "--notdef-outline",
        "--recommended-glyphs",
        "--name-IDs=*",
        "--name-legacy",
        "--name-languages=*",
        f"--output-file={tmp}",
    ]
    print("running:", " ".join(cmd))
    subprocess.check_call(cmd)

    before = SRC_FONT.stat().st_size
    after = tmp.stat().st_size
    tmp.replace(OUT_FONT)
    print(f"subset {OUT_FONT.name}: {before:,} -> {after:,} bytes ({after / before:.0%})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
