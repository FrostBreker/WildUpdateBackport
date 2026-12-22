#!/usr/bin/env python3
"""
Syncs assets (textures, models, blockstates, particles, sounds, lang) from
vanilla_reference/1.19.2/ into common-resources/assets/wildupdate/ with exact
namespace rewriting (minecraft: -> wildupdate: only for mod-provided assets).
"""
import json
import os
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REF = ROOT / "vanilla_reference" / "1.19.2"
REF_ASSETS = REF / "assets" / "minecraft"
OUT_ASSETS = ROOT / "common-resources" / "assets" / "wildupdate"
OUT_MC_ASSETS = ROOT / "common-resources" / "assets" / "minecraft"


def collect_mod_assets():
    mod_textures = set()
    tex_root = REF_ASSETS / "textures"
    for subdir in ("block", "item", "entity", "particle", "mob_effect"):
        d = tex_root / subdir
        if not d.exists():
            continue
        for p in d.rglob("*.png"):
            rel = p.relative_to(tex_root).with_suffix("").as_posix()
            mod_textures.add(rel)

    mod_models = set()
    mod_root = REF_ASSETS / "models"
    if mod_root.exists():
        for p in mod_root.rglob("*.json"):
            rel = p.relative_to(mod_root).with_suffix("").as_posix()
            mod_models.add(rel)

    mod_sounds = set()
    snd_root = REF_ASSETS / "sounds"
    if snd_root.exists():
        for p in snd_root.rglob("*.ogg"):
            rel = p.relative_to(snd_root).with_suffix("").as_posix()
            mod_sounds.add(rel)

    return mod_textures, mod_models, mod_sounds


def rewrite_ref(val: str, known_set: set) -> str:
    if not isinstance(val, str):
        return val
    bare = val[len("minecraft:"):] if val.startswith("minecraft:") else val
    if bare in known_set:
        return f"wildupdate:{bare}"
    return val


def rewrite_model_json(obj, mod_textures: set, mod_models: set):
    if isinstance(obj, dict):
        out = {}
        for k, v in obj.items():
            if k == "parent" and isinstance(v, str):
                out[k] = rewrite_ref(v, mod_models)
            elif k == "textures" and isinstance(v, dict):
                out[k] = {tk: rewrite_ref(tv, mod_textures) for tk, tv in v.items()}
            elif k == "model" and isinstance(v, str):
                out[k] = rewrite_ref(v, mod_models)
            else:
                out[k] = rewrite_model_json(v, mod_textures, mod_models)
        return out
    if isinstance(obj, list):
        return [rewrite_model_json(x, mod_textures, mod_models) for x in obj]
    return obj


def rewrite_blockstate_json(obj, mod_models: set):
    if isinstance(obj, dict):
        out = {}
        for k, v in obj.items():
            if k == "model" and isinstance(v, str):
                out[k] = rewrite_ref(v, mod_models)
            else:
                out[k] = rewrite_blockstate_json(v, mod_models)
        return out
    if isinstance(obj, list):
        return [rewrite_blockstate_json(x, mod_models) for x in obj]
    return obj


def copy_textures():
    tex_root = REF_ASSETS / "textures"
    for subdir in ("block", "item", "entity", "particle", "mob_effect"):
        src_dir = tex_root / subdir
        if not src_dir.exists():
            continue
        for p in src_dir.rglob("*"):
            if p.is_file():
                rel = p.relative_to(tex_root)
                dst = OUT_ASSETS / "textures" / rel
                dst.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(p, dst)

    # 6 updated boat item textures (PLAN 08 §7)
    boat_src = REF_ASSETS / "textures_modified_since_1.18.2" / "item"
    if boat_src.exists():
        for p in boat_src.glob("*.png"):
            dst = OUT_MC_ASSETS / "textures" / "item" / p.name
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(p, dst)


def copy_models_and_blockstates(mod_textures: set, mod_models: set):
    for p in (REF_ASSETS / "models").rglob("*.json"):
        rel = p.relative_to(REF_ASSETS / "models")
        data = json.loads(p.read_text(encoding="utf-8"))
        rewritten = rewrite_model_json(data, mod_textures, mod_models)
        dst = OUT_ASSETS / "models" / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        dst.write_text(json.dumps(rewritten, indent=2) + "\n", encoding="utf-8")

    for p in (REF_ASSETS / "blockstates").rglob("*.json"):
        rel = p.relative_to(REF_ASSETS / "blockstates")
        data = json.loads(p.read_text(encoding="utf-8"))
        rewritten = rewrite_blockstate_json(data, mod_models)
        dst = OUT_ASSETS / "blockstates" / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        dst.write_text(json.dumps(rewritten, indent=2) + "\n", encoding="utf-8")


def copy_particles(mod_textures: set):
    part_dir = REF_ASSETS / "particles"
    if not part_dir.exists():
        return
    for p in part_dir.glob("*.json"):
        data = json.loads(p.read_text(encoding="utf-8"))
        if "textures" in data and isinstance(data["textures"], list):
            new_tex = []
            for t in data["textures"]:
                bare = t[len("minecraft:"):] if t.startswith("minecraft:") else t
                if f"particle/{bare}" in mod_textures:
                    new_tex.append(f"wildupdate:{bare}")
                else:
                    new_tex.append(t)
            data["textures"] = new_tex
        dst = OUT_ASSETS / "particles" / p.name
        dst.parent.mkdir(parents=True, exist_ok=True)
        dst.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def copy_sounds(mod_sounds: set):
    snd_root = REF_ASSETS / "sounds"
    if snd_root.exists():
        for p in snd_root.rglob("*.ogg"):
            rel = p.relative_to(snd_root)
            # Exclude the 4 large ~64MB music OGGs by default (PLAN 06 §4)
            if rel.parts[0] == "music":
                continue
            dst = OUT_ASSETS / "sounds" / rel
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(p, dst)

    src_json = REF_ASSETS / "sounds_1.19_new_or_changed.json"
    if not src_json.exists():
        return
    raw = json.loads(src_json.read_text(encoding="utf-8"))
    out = {}
    skip_keys = {
        "music.menu",
        "music.overworld.lush_caves",
        "music.overworld.deep_dark",
        "music.overworld.jungle_and_forest",
        "music.overworld.old_growth_taiga",
        "music.overworld.swamp",
    }
    for key, entry in raw.items():
        if key in skip_keys:
            continue
        new_entry = dict(entry)
        if "sounds" in entry:
            new_sounds = []
            for s in entry["sounds"]:
                if isinstance(s, str):
                    bare = s[len("minecraft:"):] if s.startswith("minecraft:") else s
                    if bare in mod_sounds and not bare.startswith("music/"):
                        new_sounds.append(f"wildupdate:{bare}")
                    elif bare in mod_sounds and bare.startswith("music/"):
                        new_sounds.append(f"wildupdate:{bare}")
                    else:
                        new_sounds.append(s)
                elif isinstance(s, dict):
                    s2 = dict(s)
                    name = s2.get("name", "")
                    bare = name[len("minecraft:"):] if name.startswith("minecraft:") else name
                    if bare in mod_sounds:
                        s2["name"] = f"wildupdate:{bare}"
                    new_sounds.append(s2)
            new_entry["sounds"] = new_sounds
        out[key] = new_entry

    dst = OUT_ASSETS / "sounds.json"
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(json.dumps(out, indent=2) + "\n", encoding="utf-8")


def generate_lang():
    src = REF / "lang_new_keys_1.19.json"
    data = json.loads(src.read_text(encoding="utf-8"))

    keep_prefixes = (
        "block.",
        "item.",
        "entity.",
        "effect.",
        "enchantment.",
        "instrument.",
        "subtitles.",
        "death.attack.sonic_boom",
        "biome.",
        "advancements.",
        "gamerule.doWardenSpawning",
        "options.darknessEffectScale",
    )
    rename_prefixes = (
        "block.minecraft.",
        "item.minecraft.",
        "entity.minecraft.",
        "effect.minecraft.",
        "enchantment.minecraft.",
        "instrument.minecraft.",
        "biome.minecraft.",
    )

    en_us = {}
    fr_fr = {}
    for key, vals in data.items():
        if not key.startswith(keep_prefixes):
            continue
        new_key = key
        for rp in rename_prefixes:
            if key.startswith(rp):
                prefix = rp[:-len("minecraft.")]
                new_key = f"{prefix}wildupdate.{key[len(rp):]}"
                break
        en_us[new_key] = vals["en_us"]
        fr_fr[new_key] = vals["fr_fr"]

    # The mod's own boat entity (mangrove boat) needs a name; 1.19 uses entity.minecraft.boat.
    en_us["entity.wildupdate.boat"] = "Boat"
    fr_fr["entity.wildupdate.boat"] = "Bateau"

    lang_dir = OUT_ASSETS / "lang"
    lang_dir.mkdir(parents=True, exist_ok=True)
    (lang_dir / "en_us.json").write_text(json.dumps(en_us, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    (lang_dir / "fr_fr.json").write_text(json.dumps(fr_fr, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Generated lang files with {len(en_us)} keys.")


def main():
    mod_textures, mod_models, mod_sounds = collect_mod_assets()
    print(f"Found {len(mod_textures)} mod textures, {len(mod_models)} mod models, {len(mod_sounds)} mod sounds.")
    copy_textures()
    copy_models_and_blockstates(mod_textures, mod_models)
    copy_particles(mod_textures)
    copy_sounds(mod_sounds)
    generate_lang()
    print("Asset sync complete.")


if __name__ == "__main__":
    main()
