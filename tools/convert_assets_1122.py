#!/usr/bin/env python3
"""Convert 1.19 common-resources models and blockstates into 1.12.2-compatible JSONs."""
import json
import os
import shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_ASSETS = os.path.join(ROOT, "common-resources", "assets", "wildupdate")
DST_ASSETS = os.path.join(ROOT, "1.12.2-forge", "src", "main", "resources", "assets", "wildupdate")

PARENT_MAP = {
    "minecraft:block/slab": "block/half_slab",
    "minecraft:block/slab_top": "block/upper_slab",
    "minecraft:block/template_fence_gate": "block/fence_gate_closed",
    "minecraft:block/template_fence_gate_open": "block/fence_gate_open",
    "minecraft:block/template_fence_gate_wall": "block/wall_gate_closed",
    "minecraft:block/template_fence_gate_wall_open": "block/wall_gate_open",
    "minecraft:block/template_orientable_trapdoor_bottom": "block/trapdoor_bottom",
    "minecraft:block/template_orientable_trapdoor_open": "block/trapdoor_open",
    "minecraft:block/template_orientable_trapdoor_top": "block/trapdoor_top",
    "minecraft:block/template_wall_post": "block/wall_post",
    "minecraft:block/template_wall_side": "block/wall_side",
    "minecraft:block/template_wall_side_tall": "block/wall_side",
    "minecraft:block/cube_column_horizontal": "block/cube_column",
    "minecraft:item/template_spawn_egg": "item/generated",
}

def strip_block_prefix(val):
    if isinstance(val, str):
        if val.startswith("wildupdate:block/"):
            return "wildupdate:" + val[len("wildupdate:block/"):]
        if val.startswith("minecraft:block/"):
            return "minecraft:" + val[len("minecraft:block/"):]
    return val

def convert_blockstate_obj(obj):
    if isinstance(obj, dict):
        out = {}
        for k, v in obj.items():
            new_k = "normal" if k == "" else k
            if new_k == "model" and isinstance(v, str):
                out[new_k] = strip_block_prefix(v)
            else:
                out[new_k] = convert_blockstate_obj(v)
        return out
    if isinstance(obj, list):
        return [convert_blockstate_obj(x) for x in obj]
    return obj

def convert_models():
    src_models = os.path.join(SRC_ASSETS, "models")
    dst_models = os.path.join(DST_ASSETS, "models")
    if os.path.exists(dst_models):
        shutil.rmtree(dst_models)
    for dirpath, _, filenames in os.walk(src_models):
        rel_dir = os.path.relpath(dirpath, src_models)
        os.makedirs(os.path.join(dst_models, rel_dir), exist_ok=True)
        for fn in filenames:
            if not fn.endswith(".json"):
                continue
            src_path = os.path.join(dirpath, fn)
            dst_path = os.path.join(dst_models, rel_dir, fn)
            data = json.load(open(src_path))
            parent = data.get("parent")
            if parent in PARENT_MAP:
                data["parent"] = PARENT_MAP[parent]
                # 1.12.2 wall_n / wall_post / wall_inventory use "wall" texture key (already "wall")
                # 1.12.2 fence_gate_* use "texture" key (already "texture")
                # 1.12.2 trapdoor_* use "texture" key (already "texture")
                # 1.12.2 half_slab / upper_slab use "bottom", "top", "side" (already match)
            # Fix mangrove_roots upward texture reference
            if rel_dir == "block" and fn == "mangrove_roots.json":
                data = {
                    "parent": "block/cube_column",
                    "textures": {
                        "end": "wildupdate:block/mangrove_roots_top",
                        "side": "wildupdate:block/mangrove_roots_side",
                    },
                }
            # Fix door_* models in 1.12.2 (use vanilla block/door_* parents)
            if rel_dir == "block" and fn.startswith("mangrove_door_"):
                suffix = fn[len("mangrove_door_"):-len(".json")]
                door_parent_map = {
                    "bottom_left": "block/door_bottom",
                    "bottom_left_open": "block/door_bottom_rh",
                    "bottom_right": "block/door_bottom_rh",
                    "bottom_right_open": "block/door_bottom",
                    "top_left": "block/door_top",
                    "top_left_open": "block/door_top_rh",
                    "top_right": "block/door_top_rh",
                    "top_right_open": "block/door_top",
                }
                if suffix in door_parent_map:
                    data["parent"] = door_parent_map[suffix]
            json.dump(data, open(dst_path, "w"), indent=2)

def convert_blockstates():
    src_bs = os.path.join(SRC_ASSETS, "blockstates")
    dst_bs = os.path.join(DST_ASSETS, "blockstates")
    if os.path.exists(dst_bs):
        shutil.rmtree(dst_bs)
    os.makedirs(dst_bs, exist_ok=True)
    for fn in os.listdir(src_bs):
        if not fn.endswith(".json"):
            continue
        data = json.load(open(os.path.join(src_bs, fn)))
        data = convert_blockstate_obj(data)
        json.dump(data, open(os.path.join(dst_bs, fn), "w"), indent=2)

    # 1.12.2-specific blockstate overrides where Block properties differ from 1.19
    # Slabs: 1.12.2 BlockSlab uses half=bottom / half=top (and double slab uses normal)
    for slab, full in [("mangrove_slab", "mangrove_planks"), ("mud_brick_slab", "mud_bricks")]:
        json.dump({
            "variants": {
                "half=bottom": {"model": f"wildupdate:{slab}"},
                "half=top": {"model": f"wildupdate:{slab}_top"},
            }
        }, open(os.path.join(dst_bs, f"{slab}.json"), "w"), indent=2)
        json.dump({
            "variants": {
                "normal": {"model": f"wildupdate:{full}"},
            }
        }, open(os.path.join(dst_bs, f"{slab.replace('_slab', '_double_slab')}.json"), "w"), indent=2)

    # Logs: 1.12.2 BlockLog uses axis=y,x,z,none
    for log in ["mangrove_log", "stripped_mangrove_log"]:
        json.dump({
            "variants": {
                "axis=y": {"model": f"wildupdate:{log}"},
                "axis=z": {"model": f"wildupdate:{log}", "x": 90},
                "axis=x": {"model": f"wildupdate:{log}", "x": 90, "y": 90},
                "axis=none": {"model": f"wildupdate:{log}"},
            }
        }, open(os.path.join(dst_bs, f"{log}.json"), "w"), indent=2)

    # Wood & Froglights & Muddy Mangrove Roots (BlockRotatedPillar / BlockLog)
    for pillar in ["mangrove_wood", "stripped_mangrove_wood", "muddy_mangrove_roots",
                   "ochre_froglight", "verdant_froglight", "pearlescent_froglight"]:
        json.dump({
            "variants": {
                "axis=y": {"model": f"wildupdate:{pillar}"},
                "axis=z": {"model": f"wildupdate:{pillar}", "x": 90},
                "axis=x": {"model": f"wildupdate:{pillar}", "x": 90, "y": 90},
                "normal": {"model": f"wildupdate:{pillar}"},
            }
        }, open(os.path.join(dst_bs, f"{pillar}.json"), "w"), indent=2)

    # Mangrove Leaves: StateMap ignores CHECK_DECAY & DECAYABLE -> normal
    json.dump({"variants": {"normal": {"model": "wildupdate:mangrove_leaves"}}},
              open(os.path.join(dst_bs, "mangrove_leaves.json"), "w"), indent=2)

    # Mangrove Propagule: 1.12.2 BlockMangrovePropagule has age=0..4, hanging=false/true
    prop_vars = {}
    for age in range(5):
        for hanging in ["false", "true"]:
            m = f"wildupdate:mangrove_propagule_hanging_{age}" if hanging == "true" else "wildupdate:mangrove_propagule"
            prop_vars[f"age={age},hanging={hanging}"] = {"model": m}
    json.dump({"variants": prop_vars},
              open(os.path.join(dst_bs, "mangrove_propagule.json"), "w"), indent=2)

    # Mangrove Button: 1.12.2 BlockButton uses facing=down,up,east,west,south,north, powered=false,true
    button_vars = {}
    rot_map = {
        "up": (0, 0), "down": (180, 0),
        "east": (90, 90), "west": (90, 270),
        "south": (90, 180), "north": (90, 0),
    }
    for facing, (rx, ry) in rot_map.items():
        for powered in ["false", "true"]:
            m = "wildupdate:mangrove_button_pressed" if powered == "true" else "wildupdate:mangrove_button"
            entry = {"model": m}
            if rx: entry["x"] = rx
            if ry: entry["y"] = ry
            button_vars[f"facing={facing},powered={powered}"] = entry
    json.dump({"variants": button_vars}, open(os.path.join(dst_bs, "mangrove_button.json"), "w"), indent=2)

    # Mangrove Door: 1.12.2 BlockDoor uses facing,half,hinge,open (powered ignored via StateMap)
    door_vars = {}
    for facing, y_base in [("east", 0), ("south", 90), ("west", 180), ("north", 270)]:
        for half in ["lower", "upper"]:
            for hinge in ["left", "right"]:
                for open_s in ["false", "true"]:
                    h_str = "bottom" if half == "lower" else "top"
                    if open_s == "false":
                        m = f"wildupdate:mangrove_door_{h_str}_{hinge}"
                        y = y_base
                    else:
                        m = f"wildupdate:mangrove_door_{h_str}_{hinge}_open"
                        y = (y_base + (90 if hinge == "left" else 270)) % 360
                    entry = {"model": m}
                    if y: entry["y"] = y
                    door_vars[f"facing={facing},half={half},hinge={hinge},open={open_s}"] = entry
    json.dump({"variants": door_vars}, open(os.path.join(dst_bs, "mangrove_door.json"), "w"), indent=2)

    # Mangrove Trapdoor: 1.12.2 BlockTrapDoor uses facing,half=bottom/top,open=false/true
    trap_vars = {}
    for facing, y in [("north", 0), ("south", 180), ("east", 90), ("west", 270)]:
        for half in ["bottom", "top"]:
            for open_s in ["false", "true"]:
                m = "wildupdate:mangrove_trapdoor_open" if open_s == "true" else f"wildupdate:mangrove_trapdoor_{half}"
                entry = {"model": m}
                if y: entry["y"] = y
                trap_vars[f"facing={facing},half={half},open={open_s}"] = entry
    json.dump({"variants": trap_vars}, open(os.path.join(dst_bs, "mangrove_trapdoor.json"), "w"), indent=2)

    # Mud Brick Wall: 1.12.2 BlockWall uses up,north,east,south,west (variant ignored via StateMap)
    json.dump({
        "multipart": [
            {"when": {"up": "true"}, "apply": {"model": "wildupdate:mud_brick_wall_post"}},
            {"when": {"north": "true"}, "apply": {"model": "wildupdate:mud_brick_wall_side", "uvlock": True}},
            {"when": {"east": "true"}, "apply": {"model": "wildupdate:mud_brick_wall_side", "y": 90, "uvlock": True}},
            {"when": {"south": "true"}, "apply": {"model": "wildupdate:mud_brick_wall_side", "y": 180, "uvlock": True}},
            {"when": {"west": "true"}, "apply": {"model": "wildupdate:mud_brick_wall_side", "y": 270, "uvlock": True}},
        ]
    }, open(os.path.join(dst_bs, "mud_brick_wall.json"), "w"), indent=2)

    # Simple single-variant blocks in 1.12.2
    simple_blocks = {
        "sculk_vein": "wildupdate:sculk_vein",
        "frogspawn": "wildupdate:frogspawn",
    }
    for b, m in simple_blocks.items():
        json.dump({"variants": {"normal": {"model": m}}},
                  open(os.path.join(dst_bs, f"{b}.json"), "w"), indent=2)
    # Sculk Catalyst: bloom=false/true
    json.dump({"variants": {
        "bloom=false": {"model": "wildupdate:sculk_catalyst"},
        "bloom=true": {"model": "wildupdate:sculk_catalyst_bloom"},
    }}, open(os.path.join(dst_bs, "sculk_catalyst.json"), "w"), indent=2)
    # Sculk Sensor: active=false/true
    json.dump({"variants": {
        "active=false": {"model": "wildupdate:sculk_sensor_inactive"},
        "active=true": {"model": "wildupdate:sculk_sensor_active"},
    }}, open(os.path.join(dst_bs, "sculk_sensor.json"), "w"), indent=2)
    # Sculk Shrieker: can_summon=false/true, shrieking=false/true
    shriek_vars = {}
    for cs in ["false", "true"]:
        for sh in ["false", "true"]:
            m = "wildupdate:sculk_shrieker_can_summon" if cs == "true" else "wildupdate:sculk_shrieker"
            shriek_vars[f"can_summon={cs},shrieking={sh}"] = {"model": m}
    json.dump({"variants": shriek_vars},
              open(os.path.join(dst_bs, "sculk_shrieker.json"), "w"), indent=2)

if __name__ == "__main__":
    convert_models()
    convert_blockstates()
    print("Converted 1.12.2 models and blockstates successfully.")
