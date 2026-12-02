# My Adventure Game

**Course:** CS 3354 Java OOP Project  
**Team / author(s):** Christian Gilbert

My Adventure Game is a turn-based adventure game written in Java. Choose a Warrior, Rogue, or Wizard, travel through three stages, fight enemies, and collect equipment and card enchantments. Phase 2 builds a Java Swing interface on top of the Phase 1 combat, character, inventory, and progression systems.

**The game runs without downloaded graphics or audio.** A text-based Swing presentation is included in the source code. An optional illustrated presentation adds animated sprites, backgrounds, item and card artwork, music, and sound effects when the prepared media files are present.

## GUI preview

![Combat in asset-free text mode](screenshots/gui-preview.png)

*Asset-free Swing combat: health and resources, visible enemy intent, character panels, and clickable ability cards. The optional illustrated mode uses the same rules and game state.*

## Requirements

- **Java Development Kit (JDK) 21 or newer**, with `javac` and `java` available in the terminal.
- A desktop operating system capable of running Java Swing (Windows, macOS, or Linux with a graphical desktop).
- **No external Java libraries, asset downloads, or database are required** to run the standard game.
- Visual Studio Code is optional. The commands below use Windows PowerShell.

## Compile and run

1. Clone or download this repository and open the `MyAdventureGame` folder.
2. Open a terminal **in the project root** (the folder containing `src` and `run_tests.ps1`).
3. On Windows PowerShell, run:

   ```powershell
   New-Item -ItemType Directory -Force bin | Out-Null
   javac -d bin (Get-ChildItem -Path .\src -Recurse -Filter *.java).FullName
   java -cp bin adventure.gui.SwingApp
   ```

The first command creates the compiled-output folder. The second compiles the Java application, and the third launches the Swing GUI. If `assets/` is absent or incomplete, the game **automatically starts in text mode**; no special flag or configuration is needed.

On macOS or Linux with a shell, an equivalent command sequence is:

```sh
mkdir -p bin
find src -name '*.java' -print0 | xargs -0 javac -d bin
java -cp bin adventure.gui.SwingApp
```

The original console entry point is still available as `adventure.console.AdventureApp`, but **`adventure.gui.SwingApp` is the Phase 2 application**.

## Presentation modes and optional media

The **Options** menu includes **Enable illustrated mode (requires assets)**.

- **No prepared assets:** The checkbox is disabled. The Swing interface remains playable using drawn character panels, text-based ability cards, and item/enchantment descriptions. Sound is off.
- **All prepared assets present:** The game starts in illustrated mode. Uncheck the option to demonstrate text mode, or check it again to return to illustrated mode. Music and sound-effect options are available in illustrated mode.
- Change modes from the main menu's Options screen. The menu updates immediately; start a **new run** to see the selected mode throughout gameplay. The game checks media availability when it starts, so restart after installing assets.

The illustrated version requires the **prepared `assets/` directory from the working project**, in the same relative folder layout and with the same filenames. This includes **131 required files** (113 PNGs and 18 WAVs). The source packs do **not** reconstruct that folder automatically: files were selected, reorganized, sometimes renamed, and audio was converted or trimmed. In particular, the original individual filenames of some sound effects were not retained.

The prepared third-party media is **not included in this public repository**. A person who only wants to evaluate the game's functionality should use the standard text mode. The sources used by the optional illustrated version are credited in [ASSET_CREDITS.txt](ASSET_CREDITS.txt). An authorized media-complete setup must be obtained separately; simply downloading every linked source pack will not create the required folder structure.

## Gameplay

- **Classes:** Warrior (Rage, 3 starting AP), Rogue (Finesse, 4 starting AP), and Wizard (Mana, 3 starting AP), each with four clickable abilities.
- **Stages:** The Underground (Golem King), The Underground Forest (Baby Dragon), and The Tomb (Undead King).
- **Exploration:** Each stage offers branching choices among fights, treasure, resting, an elite fight or shop, and a mandatory boss.
- **Combat:** Spend AP and class resources, watch the enemy's displayed attack/defend intent, and use **END TURN** when ready. Damage reduction and persistent block are accounted for in combat. Enemy HP and intents scale by zone, and attack/block strength increases every two enemy turns.
- **Equipment:** Shops offer randomized Common, Rare, Epic, and Legendary helmets, armor, leggings, and rings. Equipment can modify damage dealt/taken, block, maximum health, resource gain, gold gain, and AP. Equip or remove items through **Inventory / Equipment** on the exploration screen.
- **Card enchantments:** Combat victories offer a choice of enchantments to attach to a card. Each card supports up to two enchants, with rarity-dependent bonuses such as additional resource gain, bonus damage/block, extra casts, and special AP costs.
- **Options:** Toggle intelligent enemy AI (applies to new runs), optional **KILL / DIE** testing cards, illustrated mode (when available), music, and sound effects.

Controls are primarily mouse clicks: select a hero, choose a path or shop item, click ability cards, and use **END TURN** to advance combat. Invalid actions, such as unaffordable abilities or purchases, are rejected without spending resources.

## Extra credit claimed

### 1. Logging and automated unit tests (one combined feature)

The application uses Java's built-in `java.util.logging` system. Runtime events, invalid operations, AI decisions, purchases, combat, and errors are recorded in `logs/game.log`. This folder is ignored by Git; submission examples are kept in `evidence/`.

To compile and run the automated tests on Windows, **close the game** and run from the project root:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run_tests.ps1
```

This runs `test/GameTests.java` without JUnit or third-party test libraries. It writes `evidence/test-results.txt` and copies a sample log to `evidence/sample-game.log`. The current suite contains **41 automated tests** covering normal combat, invalid operations, boundary cases, equipment, enchantments, progression, block, AI choices, and enemy scaling. A successful run ends with:

```text
RESULT: 41 passed, 0 failed
```

 The command applies to the launched PowerShell process rather than changing your permanent system policy.

### 2. Intelligent enemy AI

From the main menu, select **Options → Enable intelligent enemy AI (new games)** before starting a run. Enemies then use a **utility-based decision algorithm** to score Attack and Defend using the hero's health, remaining block, and the enemy's situation. The chosen action is locked for the player's turn so the displayed intent matches the eventual action. Decisions and scores are written to `logs/game.log`.

To demonstrate the feature, start a run with AI enabled, enter combat, use defensive cards to accumulate block, then inspect the logged Attack/Defend scores. Starting a **new** run with AI disabled restores the predictable attack/attack/defend pattern. The toggle would not modify an already-started run.

## Project layout

```text
MyAdventureGame/
├── src/adventure/             # Java packages: characters, combat, console, enchants,
│                              # game, gui, items, util, world
├── test/GameTests.java        # Standalone automated tests
├── run_tests.ps1              # Windows test runner
├── evidence/                  # Committed sample log and test output
├── screenshots/gui-preview.png # GUI preview for this README
├── docs/                      # Generated HTML Javadoc (after regeneration)
├── assets/                    # Optional third-party art and audio; Git-ignored
├── bin/                       # Compiled .class files; Git-ignored
├── logs/                      # Runtime logs; Git-ignored
├── ASSET_CREDITS.txt          # Source attribution and media modification notes
└── README.md
```

## Javadoc

The source contains Javadoc comments. To regenerate the full HTML documentation from the project root, run:

```powershell
javadoc -d docs -sourcepath src -subpackages adventure -private -encoding UTF-8
```

Open `docs/index.html` to browse the generated API documentation. The final submission will also include a separate report and UML class diagram.

## Known limitations

- Each fight has one hero against one enemy; area-style skills target the single active opponent.
- Path choices follow a fixed four-row progression rather than a procedurally generated map.
- Game progress and audio/display preferences are not saved between launches.
- The game is a local single-player application; online multiplayer and SQL persistence are not implemented.
- Illustrated media requires the specifically prepared asset folder and is not reproducible from the source download links alone.
