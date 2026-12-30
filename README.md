# Onxon's DonutSMP Giveaways

A Fabric client-side mod for Minecraft Java 1.21.11. It runs one feature: a raffle wheel that picks a winner from everyone who has paid to enter.

## Status

**Not compiled or run.** The project was written without access to the Fabric or Gradle servers, so the first real build happens in GitHub Actions. Expect a few compile errors on the first run, most likely in the rendering and screen code (see "Likely problem spots" below).

## Versions

| Component | Version | Source |
|---|---|---|
| Minecraft | 1.21.11 (obfuscated, Yarn mappings) | Fabric docs |
| Fabric Loom | 1.14 (`net.fabricmc.fabric-loom-remap`) | Fabric blog, Dec 2025 |
| Fabric Loader | 0.18.1 | Fabric blog, Dec 2025 (check for a newer stable) |
| Fabric API | 0.141.5+1.21.11 | Modrinth listing |
| Yarn | 1.21.11+build.3 | Fabric migration docs (verify it resolves) |
| Java | 21 | Required by Minecraft 1.21.x |
| Gradle | 8.14.3 | Set in the workflow and wrapper properties (verify) |

## Features

- **Dashboard** (Right Shift): statistics (giveaways hosted, participants, money collected, last winner, successful raffles, prizes awarded), the current giveaway, and navigation.
- **Create giveaway**: title, prize, entry price, duration (seconds, minutes or hours, up to 24 hours), maximum participants (0 = unlimited), and wheel spin duration (10, 20, 30 or 45 seconds).
- **Payments**: a configurable chat parser registers a player only when an incoming payment line matches. Typing `/pay` never counts. Each username can enter once. Wrong amounts and duplicates are recorded as rejections. A manual add is available.
- **HUD** (top-left, F7 to toggle): entry price, timer, participant count, prize, the `/pay` instruction, and a queued "NEW ENTRY!" notice that lasts 3 seconds.
- **Raffle wheel** (F8 once entries are closed): equal-sized sections, one per participant. The winner is drawn with `SecureRandom` before the animation starts. The wheel spins for several revolutions and slows with an ease-out curve. It lands exactly on the predetermined winner, which is checked before the screen opens.
- **Winner reveal**: large winner name, prize, and buttons to copy the username or the `/pay <name> <prize>` command. The command is copied, never sent. The result is saved to history automatically when the reveal appears.
- **Participants**: search, remove, manual add, rejected payments, and CSV export. The list is frozen once the raffle starts.
- **History**: saved to `config/onxon-giveaways/history.json` and kept across restarts.
- **Settings**: sound and notifications toggles, automatic payment detection, HUD visibility, width, and position (arrow buttons), and wheel duration.

## Keybinds (all rebindable in Options > Controls)

| Action | Default |
|---|---|
| Open dashboard | Right Shift |
| Start accepting entries (uses saved settings) | F6 |
| Toggle HUD | F7 |
| Start raffle (only after entries close) | F8 |
| Close the mod's menus (never the raffle) | F9 |

## Payment detection: check this before going live

DonutSMP's exact chat text for incoming payments is not known to this project. The default pattern in `config/onxon-giveaways/settings.json` is a **guess**:

```
^(?:\[[^\]]*\]\s*)?([A-Za-z0-9_]{3,16}) (?:paid you|sent you) \$?([0-9][0-9,]*)
```

Group 1 is the payer's name and group 2 is the amount. Before a giveaway:

1. Get a real incoming payment message from DonutSMP.
2. Adjust the pattern in `settings.json` until it matches that line.
3. Test with a small payment. If detection fails, use the manual add on the Participants screen.

Invalid patterns are shown as an error on the Settings screen and the parser then does nothing.

## Not included compared with the full spec

These were cut or simplified. They are listed so nothing is assumed to be done:

- **Wheel labels**: names are drawn horizontally, not rotated or curved. Labels are shown only for up to 24 entries. With more entries, the current name under the pointer is shown in large text, but the wheel itself shows no labels.
- **HUD dragging**: replaced by arrow buttons on the Settings screen.
- **Appearance customisation**: no colour pickers, transparency, UI scale or font-size sliders. The palette is fixed.
- **Dashboard**: basic layout, no animated cards.
- **Sounds**: master on/off plus separate sounds for the wheel ticks, landing, reveal and entries. No separate music, countdown or per-sound volume.
- **Entry persistence**: the current giveaway's entries live in memory. Disconnecting or closing the game discards them. Only completed giveaways are saved.
- **Rounded corners and gradient borders**: panels use square corners.
- **Responsiveness**: layouts are sized for typical GUI scales. Very small windows may clip the winner screen.
- **Gamemodes**: one (the raffle wheel), as in the current spec.

## Build and upload

1. Unzip the project. Upload the folder contents to a new GitHub repository (keep the `.github` folder).
2. Open the **Actions** tab. The "Build mod" workflow runs on push.
3. Download the `onxons-donutsmp-giveaways` artifact from the finished run. It contains the JAR.
4. Put the JAR (the one without `-sources` in its name) into the `mods` folder with Fabric Loader 0.18.1+, Fabric API 0.141.5+1.21.11, and Java 21.

The workflow generates `gradlew`, `gradlew.bat` and `gradle-wrapper.jar` if they are missing, so the ZIP does not need to include them. To build locally with a wrapper, run `gradle wrapper --gradle-version 8.14.3` once, then `./gradlew build`.

## Likely problem spots on the first build

These are the calls most likely to need adjusting against the 1.21.11 Yarn sources:

1. `KeyBinding.Category.create(Identifier)`, the 1.21.9+ keybind category API.
2. `DrawContext.getMatrices().pushMatrix()`, `scale()` and `popMatrix()`, used for large text. This assumes the 2D `Matrix3x2fStack` form.
3. `Screen.renderBackground(DrawContext, int, int, float)` as the override point for backgrounds.
4. `PositionedSoundInstance.master(RegistryEntry<SoundEvent>, float)`.
5. `ClientReceiveMessageEvents.GAME`, `HudRenderCallback` and `ClientPlayConnectionEvents.DISCONNECT`, which are Fabric API event names that may have changed in 0.141.x.
6. `Screen.clearAndInit()`, `setInitialFocus()`, `TextFieldWidget.setChangedListener()` and `ButtonWidget.setMessage()`.

Fix any errors shown in the Actions log against the Yarn sources for 1.21.11.

## Configuration file

`config/onxon-giveaways/settings.json` holds all settings, including the payment pattern and payee name (`payeeName`, default `Onxon`). Settings are saved whenever they change.
