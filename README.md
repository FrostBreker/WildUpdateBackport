<p align="center">
  <img src="banner.png" alt="WildUpdateBackport Banner" width="100%"/>
</p>

# 🌿 WildUpdateBackport

**WildUpdateBackport** (`wildupdate`) is a **Minecraft Forge** mod that backports **Minecraft 1.19 _The Wild Update_** to **`1.18.2`**, **`1.16.5`** and **`1.12.2`**, powered by **[FrostBackportLib](https://github.com/FrostBreker/FrostBackportLib)**.

## 📦 Supported Versions

| Minecraft | Version | Forge | Java | Dependencies |
| :--- | :--- | :--- | :--- | :--- |
| **1.18.2** | `1.0.0` | `40.2.0` | 17 | `FrostBackportLib 1.0.2+` |
| **1.16.5** | `1.0.0` | `36.2.39` | 8 | `FrostBackportLib 1.0.2+`, `CavesAndCliffsBackport 1.0.0+` |
| **1.12.2** | `1.0.0` | `14.23.5.2860` | 8 | `FrostBackportLib 1.0.2+`, `CavesAndCliffsBackport 1.0.2+` |

---

## ✨ Highlights

- **Deep Dark**: sculk blocks, Sculk Sensor, Catalyst and Shrieker, the **Warden**, the Darkness effect and the **Ancient City**.
- **Mangrove Swamp**: mangrove trees and wood set, mud blocks, **Frogs** and **Tadpoles**, froglights.
- **Allay**, boats with chest, recovery compass, echo shards, music disc 5 and the **Swift Sneak** enchantment.

---

## 🔗 FrostBackport Ecosystem

| Mod | Backports | Repository |
| :--- | :--- | :--- |
| **FrostBackportLib** *(Required)* | Shared APIs, tags & config | [FrostBreker/FrostBackportLib](https://github.com/FrostBreker/FrostBackportLib) |
| **OneTwentyOneBackport** | Minecraft 1.21 *Tricky Trials* | [FrostBreker/OneTwentyOneBackport](https://github.com/FrostBreker/OneTwentyOneBackport) |
| **OneTwentyBackport** | Minecraft 1.20 *Trails & Tales* | [FrostBreker/OneTwentyBackport](https://github.com/FrostBreker/OneTwentyBackport) |
| **WildUpdateBackport** *(this repo)* | Minecraft 1.19 *The Wild Update* | — |
| **CavesAndCliffsBackport** | Minecraft 1.17 & 1.18 *Caves & Cliffs* | [FrostBreker/CavesAndCliffsBackport](https://github.com/FrostBreker/CavesAndCliffsBackport) |
| **NetherUpdate** | Minecraft 1.16 *Nether Update* | [FrostBreker/NetherUpdate-Backport-Mod](https://github.com/FrostBreker/NetherUpdate-Backport-Mod) |

---

## 🛠️ Building from Source

First build & install **FrostBackportLib** to your local Maven repository (`./gradlew publishToMavenLocal`), and build [CavesAndCliffsBackport](https://github.com/FrostBreker/CavesAndCliffsBackport) in a folder next to this one. Then:

```bash
# Multi-module build (1.18.2, 1.16.5) — requires JDK 17 (plus JDK 8 toolchain for 1.16.5)
./gradlew build

# Standalone 1.12.2 build — requires JDK 8 toolchain
cd 1.12.2-forge && ./gradlew build
```

`-Pautoworld` on a `runClient` task creates a new world and runs the in-game smoke checks of the `devtest` source set (never in the jar).

---

## 📄 License

All Rights Reserved — © 2026 **FrostBreker**. See [LICENSE](LICENSE) for details.
