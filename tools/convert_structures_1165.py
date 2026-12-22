#!/usr/bin/env python3
"""
Converts Ancient City NBT structures, template pools, processor lists, and chest loot tables
from vanilla_reference/1.19.2/ to 1.16.5 format (DataVersion 2586), remapping 1.17/1.18 blocks
to cavesandcliffs:* (when present) and 1.19 blocks to wildupdate:*.
"""
import gzip
import json
import re
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REF = ROOT / "vanilla_reference" / "1.19.2"
OUT_DATA = ROOT / "1.16.5-forge" / "src" / "main" / "resources" / "data"
CAC_BLOCKS_JAVA = ROOT.parent / "CavesAndCliffsBackport" / "1.16.5-forge" / "src" / "main" / "java" / "fr" / "frostbreker" / "cavesandcliffs" / "init" / "ModBlocks.java"
CAC_ITEMS_JAVA = ROOT.parent / "CavesAndCliffsBackport" / "1.16.5-forge" / "src" / "main" / "java" / "fr" / "frostbreker" / "cavesandcliffs" / "init" / "ModItems.java"

DATA_VERSION_1165 = 2586

WILD_IDS = {
    "reinforced_deepslate", "sculk", "sculk_vein", "sculk_catalyst", "sculk_shrieker", "sculk_sensor",
    "echo_shard", "disc_fragment_5", "music_disc_5", "recovery_compass", "swift_sneak", "allay",
}

FALLBACK_BLOCKS = {
    "minecraft:candle": "minecraft:torch",
    "minecraft:white_candle": "minecraft:torch",
    "minecraft:gray_candle": "minecraft:torch",
    "minecraft:light_gray_candle": "minecraft:torch",
    "minecraft:black_candle": "minecraft:torch",
    "minecraft:deepslate": "minecraft:stone",
    "minecraft:cobbled_deepslate": "minecraft:cobblestone",
    "minecraft:cobbled_deepslate_stairs": "minecraft:cobblestone_stairs",
    "minecraft:cobbled_deepslate_slab": "minecraft:cobblestone_slab",
    "minecraft:cobbled_deepslate_wall": "minecraft:cobblestone_wall",
    "minecraft:polished_deepslate": "minecraft:polished_andesite",
    "minecraft:polished_deepslate_stairs": "minecraft:polished_andesite_stairs",
    "minecraft:polished_deepslate_slab": "minecraft:polished_andesite_slab",
    "minecraft:polished_deepslate_wall": "minecraft:andesite_wall",
    "minecraft:deepslate_bricks": "minecraft:stone_bricks",
    "minecraft:cracked_deepslate_bricks": "minecraft:cracked_stone_bricks",
    "minecraft:deepslate_brick_stairs": "minecraft:stone_brick_stairs",
    "minecraft:deepslate_brick_slab": "minecraft:stone_brick_slab",
    "minecraft:deepslate_brick_wall": "minecraft:stone_brick_wall",
    "minecraft:deepslate_tiles": "minecraft:polished_blackstone_bricks",
    "minecraft:cracked_deepslate_tiles": "minecraft:cracked_polished_blackstone_bricks",
    "minecraft:deepslate_tile_stairs": "minecraft:polished_blackstone_brick_stairs",
    "minecraft:deepslate_tile_slab": "minecraft:polished_blackstone_brick_slab",
    "minecraft:deepslate_tile_wall": "minecraft:polished_blackstone_brick_wall",
    "minecraft:chiseled_deepslate": "minecraft:chiseled_stone_bricks",
    "minecraft:smooth_basalt": "minecraft:basalt",
    "minecraft:tuff": "minecraft:andesite",
    "minecraft:calcite": "minecraft:diorite",
    "minecraft:glow_lichen": "minecraft:air",
    "minecraft:tinted_glass": "minecraft:black_stained_glass",
    "minecraft:moss_carpet": "minecraft:green_carpet",
    "minecraft:powder_snow": "minecraft:snow_block",
}

FALLBACK_ITEMS = {
    "minecraft:music_disc_otherside": "minecraft:music_disc_pigstep",
    "minecraft:glow_berries": "minecraft:sweet_berries",
    "minecraft:amethyst_shard": "cavesandcliffs:amethyst_shard",
    "minecraft:candle": "minecraft:torch",
    "minecraft:sculk": "wildupdate:sculk",
    "minecraft:sculk_catalyst": "wildupdate:sculk_catalyst",
    "minecraft:sculk_sensor": "wildupdate:sculk_sensor",
}


def load_cac_ids(path: Path):
    if not path.exists():
        return set()
    return set(re.findall(r'register\("([a-z0-9_]+)"', path.read_text(encoding="utf-8")))


CAC_BLOCKS = load_cac_ids(CAC_BLOCKS_JAVA)
CAC_ITEMS = load_cac_ids(CAC_ITEMS_JAVA) | CAC_BLOCKS


def remap_id(val: str, is_item=False) -> str:
    if val == "minecraft:chests/ancient_city":
        return "wildupdate:chests/ancient_city"
    if val == "minecraft:chests/ancient_city_ice_box":
        return "wildupdate:chests/ancient_city_ice_box"
    if val.startswith("minecraft:ancient_city/"):
        return "wildupdate:" + val[len("minecraft:"):]
    if not val.startswith("minecraft:"):
        return val
    path = val[len("minecraft:"):]
    if path in WILD_IDS:
        return "wildupdate:" + path
    if is_item:
        if path in CAC_ITEMS:
            return "cavesandcliffs:" + path
        if val in FALLBACK_ITEMS:
            return FALLBACK_ITEMS[val]
    else:
        if path in CAC_BLOCKS:
            return "cavesandcliffs:" + path
        if val in FALLBACK_BLOCKS:
            return FALLBACK_BLOCKS[val]
    return val


def read_nbt_tag(buf, pos, tag_type):
    if tag_type == 1:
        return struct.unpack_from(">b", buf, pos)[0], pos + 1
    if tag_type == 2:
        return struct.unpack_from(">h", buf, pos)[0], pos + 2
    if tag_type == 3:
        return struct.unpack_from(">i", buf, pos)[0], pos + 4
    if tag_type == 4:
        return struct.unpack_from(">q", buf, pos)[0], pos + 8
    if tag_type == 5:
        return struct.unpack_from(">f", buf, pos)[0], pos + 4
    if tag_type == 6:
        return struct.unpack_from(">d", buf, pos)[0], pos + 8
    if tag_type == 7:
        n = struct.unpack_from(">i", buf, pos)[0]
        return bytes(buf[pos + 4:pos + 4 + n]), pos + 4 + n
    if tag_type == 8:
        n = struct.unpack_from(">H", buf, pos)[0]
        return buf[pos + 2:pos + 2 + n].decode("utf-8"), pos + 2 + n
    if tag_type == 9:
        elem_type = buf[pos]
        n = struct.unpack_from(">i", buf, pos + 1)[0]
        pos += 5
        items = []
        for _ in range(n):
            val, pos = read_nbt_tag(buf, pos, elem_type)
            items.append(val)
        return (elem_type, items), pos
    if tag_type == 10:
        d = []
        while True:
            t = buf[pos]
            pos += 1
            if t == 0:
                break
            nlen = struct.unpack_from(">H", buf, pos)[0]
            name = buf[pos + 2:pos + 2 + nlen].decode("utf-8")
            pos += 2 + nlen
            val, pos = read_nbt_tag(buf, pos, t)
            d.append((t, name, val))
        return d, pos
    if tag_type == 11:
        n = struct.unpack_from(">i", buf, pos)[0]
        return list(struct.unpack_from(f">{n}i", buf, pos + 4)), pos + 4 + 4 * n
    if tag_type == 12:
        n = struct.unpack_from(">i", buf, pos)[0]
        return list(struct.unpack_from(f">{n}q", buf, pos + 4)), pos + 4 + 8 * n
    raise ValueError(f"Unknown NBT tag {tag_type}")


def write_nbt_tag(out, tag_type, val):
    if tag_type == 1:
        out.extend(struct.pack(">b", val))
    elif tag_type == 2:
        out.extend(struct.pack(">h", val))
    elif tag_type == 3:
        out.extend(struct.pack(">i", val))
    elif tag_type == 4:
        out.extend(struct.pack(">q", val))
    elif tag_type == 5:
        out.extend(struct.pack(">f", val))
    elif tag_type == 6:
        out.extend(struct.pack(">d", val))
    elif tag_type == 7:
        out.extend(struct.pack(">i", len(val)))
        out.extend(val)
    elif tag_type == 8:
        b = val.encode("utf-8")
        out.extend(struct.pack(">H", len(b)))
        out.extend(b)
    elif tag_type == 9:
        elem_type, items = val
        out.append(elem_type)
        out.extend(struct.pack(">i", len(items)))
        for item in items:
            write_nbt_tag(out, elem_type, item)
    elif tag_type == 10:
        for t, name, v in val:
            out.append(t)
            nb = name.encode("utf-8")
            out.extend(struct.pack(">H", len(nb)))
            out.extend(nb)
            write_nbt_tag(out, t, v)
        out.append(0)
    elif tag_type == 11:
        out.extend(struct.pack(">i", len(val)))
        out.extend(struct.pack(f">{len(val)}i", *val))
    elif tag_type == 12:
        out.extend(struct.pack(">i", len(val)))
        out.extend(struct.pack(f">{len(val)}q", *val))


def transform_nbt(tag_type, name, val):
    if name == "DataVersion" and tag_type == 3:
        return DATA_VERSION_1165
    if tag_type == 8:
        return remap_id(val, is_item=False)
    if tag_type == 9:
        et, items = val
        return (et, [transform_nbt(et, "", it) for it in items])
    if tag_type == 10:
        out = []
        # If this is a palette entry whose block was remapped to torch/air, strip incompatible Properties
        block_name = None
        for t, k, v in val:
            if k == "Name" and t == 8:
                block_name = remap_id(v, is_item=False)
        for t, k, v in val:
            if k == "Properties" and block_name in ("minecraft:torch", "minecraft:air", "minecraft:green_carpet", "minecraft:snow_block"):
                continue
            out.append((t, k, transform_nbt(t, k, v)))
        return out
    return val


def convert_nbt_file(src: Path, dst: Path):
    raw = gzip.decompress(src.read_bytes())
    root_type = raw[0]
    nlen = struct.unpack_from(">H", raw, 1)[0]
    root_name = raw[3:3 + nlen].decode("utf-8")
    root_val, _ = read_nbt_tag(raw, 3 + nlen, root_type)
    new_val = transform_nbt(root_type, root_name, root_val)

    out = bytearray()
    out.append(root_type)
    nb = root_name.encode("utf-8")
    out.extend(struct.pack(">H", len(nb)))
    out.extend(nb)
    write_nbt_tag(out, root_type, new_val)

    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_bytes(gzip.compress(bytes(out)))


def rewrite_json(obj, is_loot=False):
    if isinstance(obj, str):
        if obj.startswith("minecraft:ancient_city"):
            return "wildupdate:" + obj[len("minecraft:"):]
        return remap_id(obj, is_item=is_loot)
    if isinstance(obj, dict):
        return {k: rewrite_json(v, is_loot) for k, v in obj.items()}
    if isinstance(obj, list):
        return [rewrite_json(v, is_loot) for v in obj]
    return obj


def write_json(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def main():
    print(f"Loaded {len(CAC_BLOCKS)} CaC 1.16.5 blocks.")
    ac_src = REF / "data" / "minecraft" / "structures" / "ancient_city"
    ac_dst = OUT_DATA / "wildupdate" / "structures" / "ancient_city"
    nbt_count = 0
    for p in ac_src.rglob("*.nbt"):
        rel = p.relative_to(ac_src)
        convert_nbt_file(p, ac_dst / rel)
        nbt_count += 1
    print(f"Converted {nbt_count} Ancient City NBT structures to DataVersion {DATA_VERSION_1165}.")

    for name in ("ancient_city.json", "ancient_city_ice_box.json"):
        src = REF / "data" / "minecraft" / "loot_tables" / "chests" / name
        data = json.loads(src.read_text(encoding="utf-8"))
        # Convert 1.19 loot functions/providers if needed
        write_json(OUT_DATA / "wildupdate" / "loot_tables" / "chests" / name, rewrite_json(data, is_loot=True))

    wg_ref = REF / "worldgen_reports" / "minecraft" / "worldgen"
    pool_src = wg_ref / "template_pool" / "ancient_city"
    pool_count = 0
    if pool_src.exists():
        for p in pool_src.rglob("*.json"):
            rel = p.relative_to(pool_src)
            data = json.loads(p.read_text(encoding="utf-8"))
            # 1.16.5 uses empty processor list or wildupdate processor lists
            write_json(OUT_DATA / "wildupdate" / "worldgen" / "template_pool" / "ancient_city" / rel, rewrite_json(data, is_loot=False))
            pool_count += 1
    print(f"Converted {pool_count} Ancient City template pools.")

    proc_src = wg_ref / "processor_list"
    proc_count = 0
    if proc_src.exists():
        for p in proc_src.glob("ancient_city*.json"):
            data = json.loads(p.read_text(encoding="utf-8"))
            write_json(OUT_DATA / "wildupdate" / "worldgen" / "processor_list" / p.name, rewrite_json(data, is_loot=False))
            proc_count += 1
    print(f"Converted {proc_count} Ancient City processor lists.")


if __name__ == "__main__":
    main()
