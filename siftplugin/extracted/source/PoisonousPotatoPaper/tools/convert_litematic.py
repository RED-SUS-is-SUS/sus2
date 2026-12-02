#!/usr/bin/env python3
"""Convert a single-region Litematica .litematic file to PoisonousPotato's compact structure format.

The converter intentionally uses only the Python standard library. It supports the Litematica
NBT tags used by this uploaded file, continuous bit-packed BlockStates, sign front text,
item frames, and paintings. It does not need to run on the Minecraft server.
"""
from __future__ import annotations
import argparse
import gzip
import json
import math
import struct
from pathlib import Path

class NBTReader:
    def __init__(self, data: bytes):
        self.data = data
        self.pos = 0
    def read(self, count: int) -> bytes:
        value = self.data[self.pos:self.pos + count]
        self.pos += count
        if len(value) != count:
            raise EOFError("Unexpected end of NBT data")
        return value
    def u8(self): return self.read(1)[0]
    def i8(self): return struct.unpack(">b", self.read(1))[0]
    def i16(self): return struct.unpack(">h", self.read(2))[0]
    def u16(self): return struct.unpack(">H", self.read(2))[0]
    def i32(self): return struct.unpack(">i", self.read(4))[0]
    def i64(self): return struct.unpack(">q", self.read(8))[0]
    def string(self): return self.read(self.u16()).decode("utf-8")
    def payload(self, tag: int):
        if tag == 1: return self.i8()
        if tag == 2: return self.i16()
        if tag == 3: return self.i32()
        if tag == 4: return self.i64()
        if tag == 5: return struct.unpack(">f", self.read(4))[0]
        if tag == 6: return struct.unpack(">d", self.read(8))[0]
        if tag == 7: return self.read(self.i32())
        if tag == 8: return self.string()
        if tag == 9:
            element_type, length = self.u8(), self.i32()
            return [self.payload(element_type) for _ in range(length)]
        if tag == 10:
            compound = {}
            while True:
                element_type = self.u8()
                if element_type == 0: return compound
                name = self.string()
                compound[name] = self.payload(element_type)
        if tag == 11: return [self.i32() for _ in range(self.i32())]
        if tag == 12: return [self.i64() for _ in range(self.i32())]
        raise ValueError(f"Unsupported NBT tag {tag}")
    def root(self):
        tag = self.u8()
        if tag != 10:
            raise ValueError("Litematic root must be an NBT compound")
        _root_name = self.string()
        return self.payload(tag)

def block_state_string(state: dict) -> str:
    name = state["Name"]
    props = state.get("Properties", {})
    if not props:
        return name
    return name + "[" + ",".join(f"{k}={props[k]}" for k in sorted(props)) + "]"

def unpack_palette_indices(longs: list[int], palette_size: int, volume: int) -> list[int]:
    bits = max(2, (palette_size - 1).bit_length())
    mask = (1 << bits) - 1
    unsigned = [value & 0xFFFFFFFFFFFFFFFF for value in longs]
    result = []
    for index in range(volume):
        bit_offset = index * bits
        long_index, offset = divmod(bit_offset, 64)
        value = unsigned[long_index] >> offset
        if offset + bits > 64:
            value |= unsigned[long_index + 1] << (64 - offset)
        result.append(value & mask)
    return result

def write_utf(out, value: str):
    data = value.encode("utf-8")
    if len(data) > 65535:
        raise ValueError("String too large for resource format")
    out.write(struct.pack(">H", len(data)))
    out.write(data)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("input", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    with gzip.open(args.input, "rb") as stream:
        root = NBTReader(stream.read()).root()
    regions = root.get("Regions", {})
    if len(regions) != 1:
        raise ValueError(f"Expected exactly one Litematic region, found {len(regions)}")
    region_name, region = next(iter(regions.items()))
    sx, sy, sz = (int(region["Size"][axis]) for axis in ("x", "y", "z"))
    if min(sx, sy, sz) <= 0:
        raise ValueError("Invalid or negative structure dimensions")
    volume = sx * sy * sz
    palette = [block_state_string(state) for state in region["BlockStatePalette"]]
    indices = unpack_palette_indices(region["BlockStates"], len(palette), volume)
    if any(index >= len(palette) for index in indices):
        raise ValueError("Block state palette index is out of range")

    tile_records = []
    for tile in region.get("TileEntities", []):
        if tile.get("id") != "minecraft:sign":
            continue
        front = tile.get("front_text", {})
        messages = list(front.get("messages", ["", "", "", ""]))[:4]
        messages += [""] * (4 - len(messages))
        lines = []
        for message in messages:
            # New sign NBT commonly stores JSON text components; plain text is also valid.
            try:
                parsed = json.loads(message)
                if isinstance(parsed, str):
                    message = parsed
                elif isinstance(parsed, dict):
                    message = str(parsed.get("text", ""))
            except (TypeError, json.JSONDecodeError):
                pass
            lines.append(str(message))
        tile_records.append((int(tile["x"]), int(tile["y"]), int(tile["z"]), lines))

    entity_records = []
    for entity in region.get("Entities", []):
        kind = entity.get("id")
        pos = entity.get("Pos", [0.0, 0.0, 0.0])
        block_pos = entity.get("block_pos", [math.floor(pos[0]), math.floor(pos[1]), math.floor(pos[2])])
        if kind == "minecraft:item_frame":
            item = entity.get("Item", {})
            entity_records.append({
                "kind": 0, "x": float(pos[0]), "y": float(pos[1]), "z": float(pos[2]),
                "blockX": int(block_pos[0]), "blockY": int(block_pos[1]), "blockZ": int(block_pos[2]),
                "facing": int(entity.get("Facing", 2)),
                "item": str(item.get("id", "minecraft:air")),
                "rotation": int(entity.get("ItemRotation", 0)),
                "invisible": bool(entity.get("Invisible", 0)),
                "fixed": bool(entity.get("Fixed", 0)),
            })
        elif kind == "minecraft:painting":
            entity_records.append({
                "kind": 1, "x": float(pos[0]), "y": float(pos[1]), "z": float(pos[2]),
                "blockX": int(block_pos[0]), "blockY": int(block_pos[1]), "blockZ": int(block_pos[2]),
                "facing": int(entity.get("facing", 0)),
                "variant": str(entity.get("variant", "minecraft:kebab")),
            })

    args.output.parent.mkdir(parents=True, exist_ok=True)
    # Fix gzip mtime so repeated conversions of the same Litematic produce identical bytes.
    with args.output.open("wb") as raw_output:
        with gzip.GzipFile(filename="", fileobj=raw_output, mode="wb", compresslevel=9, mtime=0) as gz:
            # Header + dimensions + palette. Format is versioned for future migrations.
            gz.write(b"PPST")
            gz.write(struct.pack(">Iiii", 1, sx, sy, sz))
            gz.write(struct.pack(">I", len(palette)))
            for state in palette:
                write_utf(gz, state)
            gz.write(struct.pack(">I", len(indices)))
            for index in indices:
                gz.write(struct.pack(">H", index))
            gz.write(struct.pack(">I", len(tile_records)))
            for x, y, z, lines in tile_records:
                gz.write(struct.pack(">iii", x, y, z))
                for line in lines:
                    write_utf(gz, line)
            gz.write(struct.pack(">I", len(entity_records)))
            for entity in entity_records:
                gz.write(struct.pack(">BdddiiiB", entity["kind"], entity["x"], entity["y"], entity["z"],
                                     entity["blockX"], entity["blockY"], entity["blockZ"], entity["facing"] & 0xFF))
                if entity["kind"] == 0:
                    write_utf(gz, entity["item"])
                    gz.write(struct.pack(">B??", entity["rotation"] & 0xFF, entity["invisible"], entity["fixed"]))
                else:
                    write_utf(gz, entity["variant"])
    non_air = sum(1 for index in indices if palette[index] != "minecraft:air")
    print(f"Converted region {region_name!r}: {sx}x{sy}x{sz}, palette={len(palette)}, "
          f"non-air={non_air}, signs={len(tile_records)}, decorations={len(entity_records)}")
    print(f"Wrote {args.output} ({args.output.stat().st_size} bytes compressed)")

if __name__ == "__main__":
    main()
