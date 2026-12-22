#!/usr/bin/env python3
"""
Converts Ancient City NBT structures, template pools, processor lists, chest loot tables,
and worldgen biome/structure JSONs from vanilla_reference/1.19.2/ to 1.18.2 format.
"""
import gzip
import json
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REF = ROOT / "vanilla_reference" / "1.19.2"
OUT_DATA = ROOT / "1.18.2-forge" / "src" / "main" / "resources" / "data"

DATA_VERSION_1182 = 2975

MOD_IDS = {
    "reinforced_deepslate", "sculk", "sculk_vein", "sculk_catalyst", "sculk_shrieker",
    "echo_shard", "disc_fragment_5", "music_disc_5", "recovery_compass", "swift_sneak",
    "allay",
}

NBT_STRING_REMAP = {
    "minecraft:reinforced_deepslate": "wildupdate:reinforced_deepslate",
    "minecraft:chests/ancient_city": "wildupdate:chests/ancient_city",
    "minecraft:chests/ancient_city_ice_box": "wildupdate:chests/ancient_city_ice_box",
    "minecraft:allay": "wildupdate:allay",
}


# Minimal NBT reader/writer for DataVersion + string remapping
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
        return DATA_VERSION_1182
    if tag_type == 8:
        if val in NBT_STRING_REMAP:
            return NBT_STRING_REMAP[val]
        if val.startswith("minecraft:ancient_city/"):
            return "wildupdate:" + val[len("minecraft:"):]
        return val
    if tag_type == 9:
        et, items = val
        return (et, [transform_nbt(et, "", it) for it in items])
    if tag_type == 10:
        return [(t, k, transform_nbt(t, k, v)) for (t, k, v) in val]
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


def rewrite_json_ids(obj):
    if isinstance(obj, str):
        if obj.startswith("minecraft:ancient_city"):
            return "wildupdate:" + obj[len("minecraft:"):]
        if obj.startswith("minecraft:"):
            path = obj[len("minecraft:"):]
            if path in MOD_IDS or path == "sculk_patch_ancient_city":
                return f"wildupdate:{path}"
        return obj
    if isinstance(obj, dict):
        return {k: rewrite_json_ids(v) for k, v in obj.items()}
    if isinstance(obj, list):
        return [rewrite_json_ids(v) for v in obj]
    return obj


def write_json(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def main():
    # 1. Convert all 58 Ancient City NBT files
    ac_src = REF / "data" / "minecraft" / "structures" / "ancient_city"
    ac_dst = OUT_DATA / "wildupdate" / "structures" / "ancient_city"
    nbt_count = 0
    for p in ac_src.rglob("*.nbt"):
        rel = p.relative_to(ac_src)
        convert_nbt_file(p, ac_dst / rel)
        nbt_count += 1
    print(f"Converted {nbt_count} Ancient City NBT structures to DataVersion {DATA_VERSION_1182}.")

    # 2. Convert Ancient City chest loot tables
    for name in ("ancient_city.json", "ancient_city_ice_box.json"):
        src = REF / "data" / "minecraft" / "loot_tables" / "chests" / name
        data = json.loads(src.read_text(encoding="utf-8"))
        write_json(OUT_DATA / "wildupdate" / "loot_tables" / "chests" / name, rewrite_json_ids(data))

    # 3. Convert Ancient City template pools & processor lists
    wg_ref = REF / "worldgen_reports" / "minecraft" / "worldgen"
    pool_src = wg_ref / "template_pool" / "ancient_city"
    pool_count = 0
    if pool_src.exists():
        for p in pool_src.rglob("*.json"):
            rel = p.relative_to(pool_src)
            data = json.loads(p.read_text(encoding="utf-8"))
            write_json(OUT_DATA / "wildupdate" / "worldgen" / "template_pool" / "ancient_city" / rel, rewrite_json_ids(data))
            pool_count += 1
    print(f"Converted {pool_count} Ancient City template pools.")

    proc_src = wg_ref / "processor_list"
    proc_count = 0
    if proc_src.exists():
        for p in proc_src.glob("ancient_city*.json"):
            data = json.loads(p.read_text(encoding="utf-8"))
            write_json(OUT_DATA / "wildupdate" / "worldgen" / "processor_list" / p.name, rewrite_json_ids(data))
            proc_count += 1
    print(f"Converted {proc_count} Ancient City processor lists.")

    # 4. Configured structure feature & structure set for 1.18.2
    write_json(OUT_DATA / "wildupdate" / "worldgen" / "configured_structure_feature" / "ancient_city.json", {
        "type": "wildupdate:ancient_city",
        "config": {
            "start_pool": "wildupdate:ancient_city/city_center",
            "size": 7,
        },
        "biomes": "#wildupdate:has_structure/ancient_city",
        "adapt_noise": True,
        "spawn_overrides": {},
    })
    write_json(OUT_DATA / "wildupdate" / "worldgen" / "structure_set" / "ancient_cities.json", {
        "structures": [
            {
                "structure": "wildupdate:ancient_city",
                "weight": 1,
            }
        ],
        "placement": {
            "type": "minecraft:random_spread",
            "spacing": 24,
            "separation": 8,
            "salt": 20083232,
        },
    })

    # 5. Biome tags
    write_json(OUT_DATA / "wildupdate" / "tags" / "worldgen" / "biome" / "has_structure" / "ancient_city.json", {
        "replace": False,
        "values": ["wildupdate:deep_dark"],
    })
    write_json(OUT_DATA / "minecraft" / "tags" / "worldgen" / "biome" / "has_structure" / "mineshaft.json", {
        "replace": False,
        "values": ["wildupdate:mangrove_swamp"],
    })
    write_json(OUT_DATA / "minecraft" / "tags" / "worldgen" / "biome" / "has_structure" / "ruined_portal_swamp.json", {
        "replace": False,
        "values": ["wildupdate:mangrove_swamp"],
    })
    # Also copy ancient_city_replaceable block tag
    ac_rep = REF / "data" / "minecraft" / "tags" / "blocks" / "ancient_city_replaceable.json"
    if ac_rep.exists():
        data = json.loads(ac_rep.read_text(encoding="utf-8"))
        data["replace"] = False
        write_json(OUT_DATA / "minecraft" / "tags" / "blocks" / "ancient_city_replaceable.json", data)
    print("Ancient City & worldgen data generation complete.")


if __name__ == "__main__":
    main()
