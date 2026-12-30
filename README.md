# Void Client (Fabric, Minecraft 1.21.11)

Client-side mod. Right Shift opens the ClickGUI.

## Status

- **Not built with Gradle and not run in Minecraft yet.** The machine it was written on could not reach the Fabric or Mojang servers.
- `javac` type-check passed against stand-in classes generated from the yarn `1.21.11` mappings. Class hierarchy, some static flags, enum constants and record accessors were declared by hand, and access modifiers were not checked.
- `mathcheck/run.sh <gson.jar>`: 31 checks passed (rotation math, ray/box, settings, keybind rules, config save/load/corrupt file).

## Build with GitHub Actions (from Termux)

Create an empty repo named `voidclient` on GitHub first.

    pkg install git unzip
    termux-setup-storage
    unzip ~/storage/downloads/voidclient-1.21.11-src.zip -d ~/
    cd ~/voidclient
    git init && git add -A && git commit -m "Void Client 1.0.0"
    git branch -M main
    git remote add origin https://github.com/zion846/voidclient.git
    git push -u origin main

Open the repo's **Actions** tab, wait for `build`, download the `voidclient-jar` artifact.
Use the jar **without** `-sources` in its name.

On a PC with JDK 25: `./gradlew build`, output in `build/libs/`.

## Install

Put these in `mods/`: the built jar and Fabric API `0.141.7+1.21.11`. Fabric Loader 0.18.1 or newer.
On an Android launcher, add a Right Shift button to the on-screen controls.

## Using the menu

- Tap a module to toggle it, `+` (or right click) to open its settings.
- Drag the list, or use the wheel, to scroll. Right click a setting to reset it.
- Keybind row: press a key to bind, Del to clear, Esc to cancel. A key moves to the newest module.
- `Edit HUD` lets you drag HUD elements.

## Modules

| Module | Notes |
| --- | --- |
| Aura | Players only by default. Filters, ranges, FOV, priority, Off/Smooth/Snap rotation. |
| Entity ESP | Filled and outlined boxes through walls. Only entities the server sends you can be drawn. |
| Bed ESP | Beds in loaded chunks, with distance labels. |
| Bed Breaker | `Looking At` (default) only breaks what you aim at. `Auto` picks the target, and can pick your own bed or its cover. |
| Scaffold | Movement/facing/fixed direction, extend, tower, keep Y, safe walk, preview. |
| HUD | ArrayList, Watermark, Target HUD, FPS, Ping. |

`Visual` scaffold rotation turns only the player model. `Full` turns the camera, so WASD follows it.

Config file: `config/voidclient.json`. An unreadable file is renamed to `*.corrupt-<time>` and defaults are used.

There is no anti-cheat bypass or evasion code.

## Test list (in this order)

1. Game reaches the title screen (mixins applied).
2. Join a flat test world, press Right Shift, open every category.
3. Bind a key to Entity ESP, close the menu, press it.
4. Entity ESP and Bed ESP show through a wall.
5. Aura with Hostiles on, against one mob.
6. Scaffold: walk off a ledge, then tower with jump.
7. Bed Breaker on a covered bed in survival.
8. Change settings, restart the game, confirm they stayed.
