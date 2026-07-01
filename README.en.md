# EasyNPC: SoundPlayer

[Русский](README.md) · **English**

A [EasyNPC](https://www.curseforge.com/minecraft/mc-mods/easy-npc) add-on (Forge 1.20.1) that plays a sound when an NPC shows a specific dialog line, or when one of its triggers fires.

Everything is configured right inside EasyNPC — a **"♪ Sounds"** button appears on the NPC's config screen.

## Features

- **Sound on a specific dialog line** — bound to an NPC's dialog by its label. Plays when that line is shown to a player.
- **Sound on triggers** — `ON_INTERACTION`, `ON_HURT`, `ON_DEATH`, `ON_OPEN_DIALOG`, `ON_CLOSE_DIALOG` and the distance bands `ON_DISTANCE_NEAR/CLOSE/VERY_CLOSE/TOUCH` (radii 16/8/4/1.25, matching EasyNPC itself).
- **Any sound** — given by id (just like `/playsound`), so vanilla sounds and anything from resource packs work.
- **Volume and pitch** — set per binding.
- **Test button** — preview a sound right on the NPC without leaving the menu.
- **All in the GUI** — list, add, remove and clear bindings inside EasyNPC's menu. No commands, no items.
- **Persistence** — bindings survive a world restart.
- **Languages** — RU, EN.

## Requirements

- Minecraft **1.20.1**
- Minecraft Forge **47.x**
- **EasyNPC** (Bd-EasyNPC) **6.x** — required dependency
- **EasyNPC Config UI** **6.x** — needed for the **"♪ Sounds"** button to appear (playback itself works without it)

## Installation

1. Install Forge 1.20.1, EasyNPC and EasyNPC Config UI.
2. Drop `easynpc_soundplayer-x.x.jar` into your `mods` folder.
3. Done.

## How to use

1. Open the NPC's config screen in EasyNPC.
2. Click the **"♪ Sounds"** button (grouped with the other buttons).
3. In the editor:
   - the **"On: Dialog / On: Trigger"** toggle;
   - the next button cycles the **dialog line** (by label) or the **trigger**;
   - type a **sound id** (e.g. `minecraft:entity.villager.yes`), optionally volume and pitch;
   - **Add** to bind, **Test** to preview.
4. Below is the list of bindings, each with a remove button, plus **Clear all**.

> Dialog lines are created in EasyNPC itself (the **Dialog** tab) and must have a label — that label is what shows up in the list.

## Building from source

```bash
./gradlew build
```

The jar lands in `build/libs/`.

You need the EasyNPC (Core) and EasyNPC Config UI jars to compile — put them in `libs/` (named like `easy_npc-forge-1.20.1-6.24.0.jar` and `easy_npc_config_ui-forge-1.20.1-6.24.0.jar`). They're not in the repo: they're someone else's mods, download them separately. They're used at compile time only (`compileOnly`) and are never bundled.

## Credits

- [MarkusBordihn](https://github.com/MarkusBordihn) — for EasyNPC, which this is built on.

## License

[MIT](LICENSE) © RS Studio
