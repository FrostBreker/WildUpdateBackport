#!/usr/bin/env python3
"""
Generates 1.18.2 datapack files (loot tables, recipes, tags) from
vanilla_reference/1.19.2/data/minecraft/ for WildUpdateBackport.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REF_DATA = ROOT / "vanilla_reference" / "1.19.2" / "data" / "minecraft"
OUT_DATA = ROOT / "1.18.2-forge" / "src" / "main" / "resources" / "data"

# IDs registered under wildupdate: in Phase A
PHASE_A_IDS = {
    "mud", "packed_mud", "mud_bricks", "mud_brick_slab", "mud_brick_stairs",
    "mud_brick_wall", "muddy_mangrove_roots",
    "mangrove_planks", "mangrove_log", "stripped_mangrove_log",
    "mangrove_wood", "stripped_mangrove_wood", "mangrove_slab",
    "mangrove_stairs", "mangrove_fence", "mangrove_fence_gate",
    "mangrove_door", "mangrove_trapdoor", "mangrove_button",
    "mangrove_pressure_plate", "mangrove_sign", "mangrove_wall_sign",
    "mangrove_leaves", "mangrove_propagule", "potted_mangrove_propagule",
    "mangrove_roots",
    "ochre_froglight", "verdant_froglight", "pearlescent_froglight",
    "reinforced_deepslate",
    "sculk", "sculk_vein", "sculk_catalyst", "sculk_shrieker",
}

PHASE_B_IDS = {
    "echo_shard", "disc_fragment_5", "music_disc_5", "recovery_compass", "goat_horn",
    "mangrove_boat",
    "oak_chest_boat", "spruce_chest_boat", "birch_chest_boat", "jungle_chest_boat",
    "acacia_chest_boat", "dark_oak_chest_boat", "mangrove_chest_boat",
}

ALL_MOD_IDS = PHASE_A_IDS | PHASE_B_IDS

PHASE_B_RECIPES = {
    "acacia_chest_boat.json": None,
    "birch_chest_boat.json": None,
    "dark_oak_chest_boat.json": None,
    "jungle_chest_boat.json": None,
    "oak_chest_boat.json": None,
    "spruce_chest_boat.json": None,
    "mangrove_boat.json": "wildupdate:mangrove_swamp",
    "mangrove_chest_boat.json": "wildupdate:mangrove_swamp",
    "music_disc_5.json": "wildupdate:ancient_city",
    "recovery_compass.json": "wildupdate:ancient_city",
}

PHASE_A_RECIPES = {
    "mangrove_button.json",
    "mangrove_door.json",
    "mangrove_fence.json",
    "mangrove_fence_gate.json",
    "mangrove_planks.json",
    "mangrove_pressure_plate.json",
    "mangrove_sign.json",
    "mangrove_slab.json",
    "mangrove_stairs.json",
    "mangrove_trapdoor.json",
    "mangrove_wood.json",
    "stripped_mangrove_wood.json",
    "mud_brick_slab.json",
    "mud_brick_slab_from_mud_bricks_stonecutting.json",
    "mud_brick_stairs.json",
    "mud_brick_stairs_from_mud_bricks_stonecutting.json",
    "mud_brick_wall.json",
    "mud_brick_wall_from_mud_bricks_stonecutting.json",
    "mud_bricks.json",
    "muddy_mangrove_roots.json",
    "packed_mud.json",
}


def rewrite_ids(obj, mod_ids: set):
    if isinstance(obj, str):
        if obj.startswith("minecraft:"):
            path = obj[len("minecraft:"):]
            if path in mod_ids:
                return f"wildupdate:{path}"
        return obj
    if isinstance(obj, dict):
        return {k: rewrite_ids(v, mod_ids) for k, v in obj.items()}
    if isinstance(obj, list):
        return [rewrite_ids(v, mod_ids) for v in obj]
    return obj


def write_json(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def sync_phase_a_loot():
    src_dir = REF_DATA / "loot_tables" / "blocks"
    out_dir = OUT_DATA / "wildupdate" / "loot_tables" / "blocks"
    count = 0
    for p in src_dir.glob("*.json"):
        block_id = p.stem
        if block_id not in PHASE_A_IDS:
            continue
        if block_id == "reinforced_deepslate":
            continue  # drops nothing
        data = json.loads(p.read_text(encoding="utf-8"))
        rewritten = rewrite_ids(data, PHASE_A_IDS)
        write_json(out_dir / p.name, rewritten)
        count += 1
    # Override vanilla 1.18.2 sculk_sensor loot table to 1.19 Silk Touch requirement
    sensor_loot = src_dir / "sculk_sensor.json"
    if sensor_loot.exists():
        write_json(OUT_DATA / "minecraft" / "loot_tables" / "blocks" / "sculk_sensor.json",
                   json.loads(sensor_loot.read_text(encoding="utf-8")))
    print(f"Wrote {count} block loot tables (+ sculk_sensor override).")


def sync_phase_a_recipes():
    src_dir = REF_DATA / "recipes"
    out_dir = OUT_DATA / "wildupdate" / "recipes"
    count = 0
    for name in sorted(PHASE_A_RECIPES):
        p = src_dir / name
        if not p.exists():
            print(f"WARNING: missing recipe {name}")
            continue
        data = json.loads(p.read_text(encoding="utf-8"))
        rewritten = rewrite_ids(data, PHASE_A_IDS)
        rewritten["conditions"] = [
            {
                "type": "frostbackport:feature_enabled",
                "feature": "wildupdate:mangrove_swamp",
            }
        ]
        write_json(out_dir / name, rewritten)
        count += 1
    for name, feature in sorted(PHASE_B_RECIPES.items()):
        p = src_dir / name
        if not p.exists():
            print(f"WARNING: missing recipe {name}")
            continue
        data = json.loads(p.read_text(encoding="utf-8"))
        rewritten = rewrite_ids(data, ALL_MOD_IDS)
        if feature is not None:
            rewritten["conditions"] = [
                {
                    "type": "frostbackport:feature_enabled",
                    "feature": feature,
                }
            ]
        write_json(out_dir / name, rewritten)
        count += 1
    print(f"Wrote {count} Phase A+B recipes.")


def sync_phase_a_tags():
    # New minecraft: block tags used in Phase A
    new_mc_block_tags = [
        "convertable_to_mud.json",
        "mangrove_logs.json",
        "mangrove_logs_can_grow_through.json",
        "mangrove_roots_can_grow_through.json",
        "overworld_natural_logs.json",
        "snaps_goat_horn.json",
        "frogs_spawnable_on.json",
        "frog_prefer_jump_to.json",
        "sculk_replaceable.json",
        "sculk_replaceable_world_gen.json",
        "dampens_vibrations.json",
    ]
    for name in new_mc_block_tags:
        p = REF_DATA / "tags" / "blocks" / name
        data = json.loads(p.read_text(encoding="utf-8"))
        rewritten = rewrite_ids(data, ALL_MOD_IDS)
        rewritten["replace"] = False
        write_json(OUT_DATA / "minecraft" / "tags" / "blocks" / name, rewritten)

    # New minecraft: item tags used in Phase A+B
    for name in ["mangrove_logs.json", "chest_boats.json", "compasses.json", "overworld_natural_logs.json"]:
        p = REF_DATA / "tags" / "items" / name
        data = json.loads(p.read_text(encoding="utf-8"))
        rewritten = rewrite_ids(data, ALL_MOD_IDS)
        rewritten["replace"] = False
        write_json(OUT_DATA / "minecraft" / "tags" / "items" / name, rewritten)

    # Additions to existing minecraft: block tags (from _tag_changes_1.18.2_to_1.19.2.txt)
    mc_block_additions = {
        "dirt.json": ["wildupdate:mud", "wildupdate:muddy_mangrove_roots"],
        "dragon_immune.json": ["wildupdate:reinforced_deepslate"],
        "features_cannot_replace.json": ["wildupdate:reinforced_deepslate"],
        "fence_gates.json": ["wildupdate:mangrove_fence_gate"],
        "flower_pots.json": ["wildupdate:potted_mangrove_propagule"],
        "flowers.json": ["wildupdate:mangrove_propagule"],
        "leaves.json": ["wildupdate:mangrove_leaves"],
        "logs_that_burn.json": ["#minecraft:mangrove_logs"],
        "mineable/axe.json": ["wildupdate:mangrove_roots"],
        "mineable/hoe.json": [
            "wildupdate:mangrove_leaves",
            "wildupdate:sculk",
            "wildupdate:sculk_catalyst",
            "wildupdate:sculk_shrieker",
            "wildupdate:sculk_vein",
        ],
        "inside_step_sound_blocks.json": ["wildupdate:sculk_vein"],
        "mineable/pickaxe.json": [
            "wildupdate:mud_brick_slab",
            "wildupdate:mud_brick_stairs",
            "wildupdate:mud_brick_wall",
            "wildupdate:mud_bricks",
            "wildupdate:packed_mud",
        ],
        "mineable/shovel.json": ["wildupdate:mud", "wildupdate:muddy_mangrove_roots"],
        "planks.json": ["wildupdate:mangrove_planks"],
        "saplings.json": ["wildupdate:mangrove_propagule"],
        "slabs.json": ["wildupdate:mud_brick_slab"],
        "stairs.json": ["wildupdate:mud_brick_stairs"],
        "standing_signs.json": ["wildupdate:mangrove_sign"],
        "wall_signs.json": ["wildupdate:mangrove_wall_sign"],
        "walls.json": ["wildupdate:mud_brick_wall"],
        "wither_immune.json": ["wildupdate:reinforced_deepslate"],
        "wooden_buttons.json": ["wildupdate:mangrove_button"],
        "wooden_doors.json": ["wildupdate:mangrove_door"],
        "wooden_fences.json": ["wildupdate:mangrove_fence"],
        "wooden_pressure_plates.json": ["wildupdate:mangrove_pressure_plate"],
        "wooden_slabs.json": ["wildupdate:mangrove_slab"],
        "wooden_stairs.json": ["wildupdate:mangrove_stairs"],
        "wooden_trapdoors.json": ["wildupdate:mangrove_trapdoor"],
    }
    for rel, values in mc_block_additions.items():
        write_json(OUT_DATA / "minecraft" / "tags" / "blocks" / rel, {"replace": False, "values": values})

    # Additions to existing minecraft: item tags
    mc_item_additions = {
        "boats.json": ["#minecraft:chest_boats", "wildupdate:mangrove_boat"],
        "dirt.json": ["wildupdate:mud", "wildupdate:muddy_mangrove_roots"],
        "flowers.json": ["wildupdate:mangrove_propagule"],
        "leaves.json": ["wildupdate:mangrove_leaves"],
        "logs_that_burn.json": ["#minecraft:mangrove_logs"],
        "music_discs.json": ["wildupdate:music_disc_5"],
        "planks.json": ["wildupdate:mangrove_planks"],
        "saplings.json": ["wildupdate:mangrove_propagule"],
        "signs.json": ["wildupdate:mangrove_sign"],
        "slabs.json": ["wildupdate:mud_brick_slab"],
        "stairs.json": ["wildupdate:mud_brick_stairs"],
        "walls.json": ["wildupdate:mud_brick_wall"],
        "wooden_buttons.json": ["wildupdate:mangrove_button"],
        "wooden_doors.json": ["wildupdate:mangrove_door"],
        "wooden_fences.json": ["wildupdate:mangrove_fence"],
        "wooden_pressure_plates.json": ["wildupdate:mangrove_pressure_plate"],
        "wooden_slabs.json": ["wildupdate:mangrove_slab"],
        "wooden_stairs.json": ["wildupdate:mangrove_stairs"],
        "wooden_trapdoors.json": ["wildupdate:mangrove_trapdoor"],
    }
    for rel, values in mc_item_additions.items():
        write_json(OUT_DATA / "minecraft" / "tags" / "items" / rel, {"replace": False, "values": values})

    # Canonical FrostBackportLib tags (PLAN 00 §3, 09 §1)
    write_json(OUT_DATA / "backport" / "tags" / "items" / "mangrove_logs.json", {
        "replace": False,
        "values": [
            "wildupdate:mangrove_log",
            "wildupdate:stripped_mangrove_log",
            "wildupdate:mangrove_wood",
            "wildupdate:stripped_mangrove_wood",
        ],
    })
    write_json(OUT_DATA / "backport" / "tags" / "items" / "sculk_sensor.json", {
        "replace": False,
        "values": ["minecraft:sculk_sensor"],
    })
    write_json(OUT_DATA / "minecraft" / "tags" / "entity_types" / "axolotl_hunt_targets.json", {
        "replace": False,
        "values": ["wildupdate:tadpole"],
    })
    print("Wrote Phase A tags.")


def main():
    sync_phase_a_loot()
    sync_phase_a_recipes()
    sync_phase_a_tags()


if __name__ == "__main__":
    main()
