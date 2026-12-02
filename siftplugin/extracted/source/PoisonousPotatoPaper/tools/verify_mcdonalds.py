#!/usr/bin/env python3
"""Verify that the bundled runtime restaurant resource matches the supplied Litematic.

Requires only Python 3.10+ and the standard library. This is a resource-integrity check,
not a Minecraft server integration test.
"""
from __future__ import annotations

import gzip
import hashlib
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LITEMATIC = ROOT / "src/main/resources/structures/McDonalds-from-abfielder.litematic"
RUNTIME = ROOT / "src/main/resources/structures/mcdonalds.ppstruct.gz"
CONVERTER = ROOT / "tools/convert_litematic.py"


def read_utf(data: memoryview, offset: int) -> tuple[str, int]:
    if offset + 2 > len(data):
        raise ValueError("Unexpected end while reading string length")
    size = struct.unpack_from(">H", data, offset)[0]
    offset += 2
    if offset + size > len(data):
        raise ValueError("Unexpected end while reading string")
    return bytes(data[offset:offset + size]).decode("utf-8"), offset + size


def inspect_resource(raw: bytes) -> dict[str, int]:
    data = memoryview(raw)
    if len(data) < 20 or bytes(data[:4]) != b"PPST":
        raise ValueError("Invalid PPST header")
    version, width, height, length = struct.unpack_from(">Iiii", data, 4)
    if version != 1 or min(width, height, length) <= 0:
        raise ValueError("Unsupported version or invalid dimensions")
    offset = 20
    palette_count = struct.unpack_from(">I", data, offset)[0]
    offset += 4
    if not 1 <= palette_count <= 4096:
        raise ValueError("Invalid palette length")
    palette = []
    for _ in range(palette_count):
        value, offset = read_utf(data, offset)
        palette.append(value)
    state_count = struct.unpack_from(">I", data, offset)[0]
    offset += 4
    if state_count != width * height * length:
        raise ValueError("Block state count does not match volume")
    if offset + state_count * 2 > len(data):
        raise ValueError("Truncated state array")
    states = struct.unpack_from(f">{state_count}H", data, offset)
    offset += state_count * 2
    if any(index >= palette_count for index in states):
        raise ValueError("Block palette index out of range")
    non_air = sum(palette[index] != "minecraft:air" for index in states)

    sign_count = struct.unpack_from(">I", data, offset)[0]
    offset += 4
    for _ in range(sign_count):
        x, y, z = struct.unpack_from(">iii", data, offset)
        offset += 12
        if not (0 <= x < width and 0 <= y < height and 0 <= z < length):
            raise ValueError("Sign coordinate outside structure")
        for _ in range(4):
            _, offset = read_utf(data, offset)

    entity_count = struct.unpack_from(">I", data, offset)[0]
    offset += 4
    for _ in range(entity_count):
        kind, x, y, z, bx, by, bz, facing = struct.unpack_from(">BdddiiiB", data, offset)
        offset += struct.calcsize(">BdddiiiB")
        if kind not in (0, 1):
            raise ValueError(f"Unsupported decoration kind {kind}")
        if not (0 <= x <= width and 0 <= y <= height and 0 <= z <= length):
            raise ValueError("Decoration coordinate outside structure")
        _, offset = read_utf(data, offset)
        if kind == 0:
            offset += struct.calcsize(">B??")
    if offset != len(data):
        raise ValueError(f"Unexpected trailing data ({len(data) - offset} bytes)")
    return {
        "width": width,
        "height": height,
        "length": length,
        "palette": palette_count,
        "non_air": non_air,
        "signs": sign_count,
        "decorations": entity_count,
    }


def main() -> int:
    for path in (LITEMATIC, RUNTIME, CONVERTER):
        if not path.is_file():
            print(f"Missing required file: {path.relative_to(ROOT)}", file=sys.stderr)
            return 1
    with tempfile.TemporaryDirectory(prefix="pp-structure-check-") as temporary:
        rebuilt = Path(temporary) / "mcdonalds.ppstruct.gz"
        subprocess.run([sys.executable, str(CONVERTER), str(LITEMATIC), str(rebuilt)], check=True)
        if rebuilt.read_bytes() != RUNTIME.read_bytes():
            print("Runtime resource does not match a fresh conversion of the bundled Litematic.", file=sys.stderr)
            return 1
    info = inspect_resource(gzip.decompress(RUNTIME.read_bytes()))
    expected = {"width": 32, "height": 12, "length": 38, "palette": 54,
                "non_air": 2606, "signs": 8, "decorations": 29}
    if info != expected:
        print(f"Unexpected structure statistics: {info}; expected {expected}", file=sys.stderr)
        return 1
    digest = hashlib.sha256(RUNTIME.read_bytes()).hexdigest()
    print("McDonald's structure resource: OK")
    print(f"Dimensions: {info['width']} x {info['height']} x {info['length']}")
    print(f"Palette: {info['palette']} | non-air blocks: {info['non_air']}")
    print(f"Signs: {info['signs']} | decorations: {info['decorations']}")
    print(f"Runtime resource SHA-256: {digest}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
