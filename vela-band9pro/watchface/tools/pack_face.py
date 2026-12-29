#!/usr/bin/env python3
"""Pack Lua sources into a HyperOS .face for Band 9 Pro (n67 / 336×480).

Binary layout follows ChrisB85/band10-cgm watchface/tools/build_face.py
(Band 10 Lua container + type-5 resources; same family as 8 Pro / 9 / 9 Pro).
Id is content-derived so reinstalls are not rejected as duplicates.

AstroBox: 资源类型选「表盘」→ 选 dist/zhitang-cgm.face
EasyFace 备选：见 ../easyface/（.fprj 工程）
"""
from __future__ import annotations

import argparse
import hashlib
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LUA_DIR = ROOT / "lua"
SUPER_DIR = ROOT / "lua_super"
DIST = ROOT / "dist"
LUA_FILES = ["main.lua", "cgm_data.lua"]
ENTRY = "lua/main.lua"
FACE_ID_PREFIX = "59"  # 9 Pro builds; band10-cgm uses 57
FACE_NAME = "知糖CGM"
SUPER_NAME = "超级表盘"
W, H = 336, 480


def align4(n: int) -> int:
    return (n + 3) & ~3


def face_id(files: list[tuple[str, bytes]]) -> str:
    digest = hashlib.sha256(
        b"".join(name.encode() + b"\0" + data for name, data in files)
    ).digest()
    digits = 9 - len(FACE_ID_PREFIX)
    return FACE_ID_PREFIX + str(int.from_bytes(digest[:8], "big") % 10**digits).zfill(digits)


def lua_resource(name: str, data: bytes) -> bytes:
    name_bytes = name.encode()
    assert len(name_bytes) < 256 and len(data) < 0x1000000
    head = bytearray(20)
    head[0:3] = len(data).to_bytes(3, "little")
    head[3] = len(name_bytes)
    return bytes(head) + name_bytes + data


def image_block_png(png_bytes: bytes, width: int, height: int) -> bytes:
    """Fallback: store preview as a tiny indexed black frame if Pillow missing."""
    try:
        from PIL import Image
        import io

        img = Image.open(io.BytesIO(png_bytes)).convert("RGBA")
        indexed = img.quantize(colors=256, method=Image.Quantize.FASTOCTREE)
        palette = indexed.getpalette("RGBA")[: 256 * 4]
        palette += [0] * (256 * 4 - len(palette))
        bgra = bytearray()
        for i in range(0, len(palette), 4):
            r, g, b, a = palette[i : i + 4]
            bgra += bytes((b, g, r, a))
        payload = bytes(bgra) + indexed.tobytes()
        return struct.pack("<BBBBHHI", 0x10, 0, 0, 0, img.width, img.height, len(payload)) + payload
    except Exception:
        # 1×1 black indexed preview
        payload = bytes([0, 0, 0, 255]) + bytes(255 * 4) + bytes([0])
        return struct.pack("<BBBBHHI", 0x10, 0, 0, 0, 1, 1, len(payload)) + payload


def make_preview_png() -> bytes:
    try:
        from PIL import Image, ImageDraw, ImageFont
        import io

        img = Image.new("RGBA", (W, H), (11, 28, 34, 255))
        d = ImageDraw.Draw(img)
        try:
            font_lg = ImageFont.truetype("arial.ttf", 64)
            font_sm = ImageFont.truetype("arial.ttf", 22)
        except OSError:
            font_lg = ImageFont.load_default()
            font_sm = font_lg
        d.text((W // 2, 24), "知糖", fill=(94, 234, 212, 255), anchor="mt", font=font_sm)
        d.text((W // 2, 56), "12:34", fill=(248, 250, 252, 255), anchor="mt", font=font_lg)
        d.rectangle([16, 168, 320, 278], outline=(30, 41, 59, 255))
        for i, y in enumerate([240, 220, 200, 210, 190, 185, 195]):
            x = 30 + i * 40
            d.ellipse([x, y, x + 6, y + 6], fill=(45, 212, 191, 255))
        d.text((W // 2, 330), "6.7 →", fill=(45, 212, 191, 255), anchor="mt", font=font_lg)
        d.text((W // 2, 410), "3 分钟前 · mmol/L", fill=(148, 163, 184, 255), anchor="mt", font=font_sm)
        buf = io.BytesIO()
        img.save(buf, format="PNG")
        return buf.getvalue()
    except Exception:
        # Minimal valid 1×1 PNG
        return (
            b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR\x00\x00\x00\x01\x00\x00\x00\x01"
            b"\x08\x02\x00\x00\x00\x90wS\xde\x00\x00\x00\x0cIDATx\x9cc\xf8\xcf"
            b"\xc0\x00\x00\x00\x03\x00\x01\x00\x05\xfe\xd4\xef\x00\x00\x00\x00IEND\xaeB`\x82"
        )


def pack(face_id_str: str, name: str, files: list[tuple[str, bytes]], preview: bytes) -> bytes:
    assert len(face_id_str) == 9 and face_id_str.isdigit()
    assert len(name.encode()) < 60
    names = [n for n, _ in files]
    assert ENTRY in names and len(set(names)) == len(names) and 0 < len(files) < 256
    table_end = 0x100 + 16 * (1 + len(files))
    cursor = table_end + 32
    resources = []
    for file_name, data in files:
        block = lua_resource(file_name, data)
        resources.append((cursor, block))
        cursor += align4(len(block))
    preview_offset = cursor
    out = bytearray(align4(preview_offset + len(preview)))
    out[0:4] = b"\x5a\xa5\x34\x12"
    struct.pack_into("<I", out, 0x10, 0x800)
    struct.pack_into("<H", out, 0x1C, 1)
    struct.pack_into("<I", out, 0x20, preview_offset)
    out[0x28 : 0x28 + 9] = face_id_str.encode()
    name_b = name.encode()
    out[0x68 : 0x68 + len(name_b)] = name_b
    struct.pack_into("<I", out, 0xAC, preview_offset)
    for t in range(10):
        count = 1 if t == 0 else len(files) if t == 5 else 0
        table = 0x100 if t == 0 else 0x110 if t <= 5 else table_end
        struct.pack_into("<II", out, 0xA8 + 8 + t * 8, count, table)

    def definition(pos: int, index: int, typ: int, offset: int, length: int) -> None:
        struct.pack_into("<H", out, pos, index)
        out[pos + 3] = typ
        struct.pack_into("<II", out, pos + 8, offset, length)

    definition(0x100, 0, 0, table_end, 16)
    out[table_end : table_end + 3] = names.index(ENTRY).to_bytes(3, "little")
    out[table_end + 3] = 5
    for i, (offset, block) in enumerate(resources):
        definition(0x110 + i * 16, i, 5, offset, len(block))
        out[offset : offset + len(block)] = block
    out[preview_offset : preview_offset + len(preview)] = preview
    return bytes(out)


def make_super_preview_png() -> bytes:
    try:
        from PIL import Image, ImageDraw, ImageFont
        import io

        img = Image.new("RGBA", (W, H), (0, 0, 0, 255))
        d = ImageDraw.Draw(img)
        try:
            font_lg = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 52)
            font_md = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 28)
            font_sm = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 18)
        except OSError:
            font_lg = ImageFont.load_default()
            font_md = font_lg
            font_sm = font_lg
        d.text((18, 16), "超级表盘", fill=(94, 234, 212, 255), font=font_sm)
        d.text((W // 2, 48), "12:34", fill=(248, 250, 252, 255), anchor="mt", font=font_lg)
        tiles = [
            (16, 122, "心率", "72"),
            (174, 122, "步数", "6280"),
            (16, 240, "电量", "86%"),
        ]
        for x, y, title, value in tiles:
            d.rounded_rectangle([x, y, x + 146, y + 108], radius=22, fill=(18, 24, 31, 255))
            d.text((x + 14, y + 12), title, fill=(139, 154, 171, 255), font=font_sm)
            d.text((x + 14, y + 44), value, fill=(248, 250, 252, 255), font=font_md)
        d.rounded_rectangle([174, 240, 320, 460], radius=22, fill=(16, 36, 42, 255))
        d.text((188, 252), "知糖", fill=(94, 234, 212, 255), font=font_sm)
        d.text((247, 310), "6.7", fill=(45, 212, 191, 255), anchor="mt", font=font_lg)
        d.text((247, 368), "→", fill=(248, 250, 252, 255), anchor="mt", font=font_md)
        d.text((247, 410), "3 分钟前", fill=(139, 154, 171, 255), anchor="mt", font=font_sm)
        buf = io.BytesIO()
        img.save(buf, format="PNG")
        return buf.getvalue()
    except Exception:
        return make_preview_png()


def write_face(out_dir: Path, filename: str, face_name: str, files: list[tuple[str, bytes]], png: bytes, preview_name: str) -> Path:
    preview = image_block_png(png, W, H)
    identifier = face_id(files)
    name = f"{face_name} {identifier[-4:]}"
    binary = pack(identifier, name, files, preview)
    out_dir.mkdir(parents=True, exist_ok=True)
    (out_dir / preview_name).write_bytes(png)
    path = out_dir / filename
    path.write_bytes(binary)
    return path


def build(out_dir: Path) -> Path:
    files = [("lua/" + n, (LUA_DIR / n).read_bytes()) for n in LUA_FILES]
    return write_face(out_dir, "zhitang-cgm.face", FACE_NAME, files, make_preview_png(), "preview.png")


def build_super(out_dir: Path) -> Path:
    files = [
        ("lua/main.lua", (SUPER_DIR / "main.lua").read_bytes()),
        ("lua/cgm_data.lua", (LUA_DIR / "cgm_data.lua").read_bytes()),
    ]
    return write_face(out_dir, "zhitang-super.face", SUPER_NAME, files, make_super_preview_png(), "preview-super.png")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", default=str(DIST))
    args = parser.parse_args()
    for n in LUA_FILES:
        if not (LUA_DIR / n).is_file():
            print(f"missing {LUA_DIR / n}", file=sys.stderr)
            return 1
    if not (SUPER_DIR / "main.lua").is_file():
        print(f"missing {SUPER_DIR / 'main.lua'}", file=sys.stderr)
        return 1
    out_dir = Path(args.out)
    path = build(out_dir)
    super_path = build_super(out_dir)
    print(f"{path} ({path.stat().st_size} bytes)")
    print(f"{super_path} ({super_path.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
