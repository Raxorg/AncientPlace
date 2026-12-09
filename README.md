# Ancient War

Ancient War is a real-time card battler for GDX Jam 39. The [game design document](GDD/index.html) records the rules through Milestone 8. The [Listening Room](GDD/listening-room/index.html) lets you audition the music and cues separately.

## Play the vertical slice

Run `./gradlew lwjgl3:run` or `.\gradlew.bat lwjgl3:run` on Windows. The desktop game opens borderless on the primary display. Use `lwjgl3:run --args="--monitor=1"` to pick another display by its zero-based monitor index.

1. Press a key, click or tap on the welcome screen. Pick North, East, South or West. Use the balanced preset or add any mix of the 14 cards with `+` and `-`. Start becomes available when the bag holds 25 cards. The AI controls the other three factions.
2. The camera moves from the opening wide view to your base and the match UI fades in. Click up to two cards to mark them for replacement. Click again to unmark. Confirm with the button or Enter. Replacements come from the 21 entries outside your opening hand. Both clocks wait for confirmation.
3. Drag a creature or building from the four-card hand to pay and place it. Creature drops outside the walls snap back into your base. A valid drag stays committed across a reset, even if housing fills. Tools highlight eligible targets and spend gold only on a valid drop. A failed drop returns the tool to its source slot.
4. Click one of the four shared offers behind and to the right of your castle to pay and claim it. The card flies to your separate purchase slot and waits there across resets. Drag it out for free when a placement is available. Once placed, it adds one entry to the bag at its regular play cost for future draws. An occupied slot blocks further purchases.
5. Click a road out of your base to dispatch creatures played from cards. Hold keeps this group home to defend. Changing orders affects future departures only. Birds beat fish, fish beat frogs and frogs beat birds.
6. Watch the disc for a chest icon. When that cycle ends, empty outer corners refill together. The first wave arrives at 72 seconds. Troops at or past a corner on its route can capture it. Opposing marchers inside the dotted circle freeze progress, including marchers on other routes. A rival must drain the previous claim before taking over.
7. Open **?** in the bottom-right corner or press Esc for controls and audio settings. The match waits at the same tick until you Resume. Pan with WASD, arrows or right drag. Zoom with Q/E or the wheel. Space returns to the overview. Click Play Again or press Enter after the match to return to setup.

The balanced preset holds 3 birds, 3 fish, 3 frogs, 4 houses, 2 trees, 2 stickmen and 1 each of sword, pickaxe, horse, cannon, golem, dragon, tower and windmill.

## Build and deploy

The four bases sit at the edge midpoints of a 2×2 road grid. Perimeter roads turn at the four corners, and two middle lanes meet at an open crossing. Bends in the approaches keep all six centerlines about 1,794 world units from gate to gate. Drag a tree to preview its permanent road in gold. A 2-gold house adds three housing slots in any sector.

On opening confirmation and at every reset, each surviving castle recruits four creatures for free. Each is independently a bird, fish or frog with equal odds. One goes left, two go down the middle and one goes right. Hold and direct road orders never affect trees or castles.

Road troops detect enemies at 112 world units, pursue off-road at their normal speed, and strike within 32 units. After a fight they walk to the nearest eligible point on any road, with ties favoring their old road. They can contest a chest while pursuing inside its circle. Chest coverage requires being on the chest’s road at or past the corner, and siege requires reaching the actual gate. Held defenders close locally and return to their posts. Troops reaching a fallen castle keep moving through the ruins toward a surviving rival.

## Rival tactics

Clockwise from the human, the AI seats are Raider, Builder and Opportunist. AI Green keeps its all-frog starting bag and prefers frogs among troop options under any style. Rivals rank legal plays and purchases, and can wait when none fit.

- **Raider** sends cheap attackers toward the least-defended approach, using lower wall HP and its existing road to break ties. Housing or a sword can unblock the attack. It waits if it has no legal way to apply pressure.
- **Builder** favors houses at one spare slot or less, then trees toward living rivals and productive investments. It Holds until three attackers are ready, housing is full with at least one ready, or a reset arrives with attackers held. The released group marches at normal cadence, then the Builder returns to Hold.
- **Opportunist** favors uncovered corners it can contest, then approaches with at most one local defender. It keeps a living road when neither is available. It waits six seconds between road changes unless the destination falls, and changes an active road only for a better objective or when its objective disappears. It favors affordable troops for openings and legal support otherwise.

### Additional cards

| Card | Gold | Role |
| --- | ---: | --- |
| Stickman | 1 | Occupies one housing slot and idles at home until armed. |
| Sword | 1 | Permanently equips a friendly unarmed stickman. The armed unit follows Hold and road orders without using extra housing. |
| Pickaxe | 2 | Sends an unarmed stickman to its crystal outcrop. Dragons and golems can also equip it and gain frustration. |
| Horse | 3 | Fast cavalry for intersections and chests. |
| Cannon | 4 | Slow, fragile siege unit with heavy wall damage. |
| Golem | 4 | Slow frontline unit with 54 HP. |
| Dragon | 6 | Heavy damage to creatures and walls. |
| Tower | 3 | Hits the nearest enemy by the wall or gate in its building sector. The visual shot travels for 0.30 seconds after damage resolves. |
| Windmill | 2 | Adds one gold at each subsequent reset and occupies a building site. |

## Population and timing

Factions start with 5 gold. Birds, fish and frogs cost 1 gold each, and both tools come from bag building. Every 24 seconds the market restocks, hands change and surviving factions collect 4 base gold plus any windmill or mining income. A chest payout updates the current market offers immediately. Each AI waits four to seven seconds after restock before shopping, with the first delay starting on opening confirmation.

All living creatures count toward the starting five housing slots, including troops away from home. A tree grows one bird in two cycles (48 seconds). When housing is full, it holds one bird until space opens. All ready trees release together, even if that puts you over capacity. Their next timer starts on release. All four castle recruits arrive after ready birds, count toward population and enter even at full housing. Castles and trees show production progress above the building. A waiting tree keeps its bar full.

## Mining and the codex

Each faction has one outcrop and one worker slot. A stickman reserves it as soon as it equips a pickaxe. Once it arrives and starts mining, it earns 2 gold per reset and still occupies one housing slot. The HUD shows base, windmill and mining income separately.

Drag a tool within 36 world units of a living, eligible friendly creature. A sword equips an unarmed stickman for combat. Dragons and golems keep their orders when equipped with a pickaxe. Their incident chances rise at each subsequent reset through 10%, 20%, 30%, 40% and 50%, then stay at 50%.

A first player-owned incident pauses after the current tick and reveals the entry. Dismiss any queued reveals to resume with the previous camera position and zoom. Entries save across matches and restarts. Open the **Codex** from setup or the pause menu. Every third dragon spawned across all factions keeps its goofy sitting and jumping poses for life.

## Audio

The Ancient Engine loops on the welcome screen, Frog Tax loops in setup, and Clockwork Kingdom plays through the match, including resets and the controls modal. Select **Enable audio** on the web welcome screen to hear its loop before moving on. Music and effects have separate volume and mute settings under **?**, saved between sessions. Defaults are 45% music and 75% effects.

The market plays one global cue per reset, using the combined wave cue when a reset spawns chests. A purchase sounds when it succeeds and again when the card reaches the player’s slot. Rival purchases and marching sounds fade with distance from the camera. Cannon sounds follow actual hits, and capture feedback plays when the chest pays out.

Lanterns Below loops in the codex. Each discovery plays a short edit of it once, followed by silence until dismissal. The previous track resumes after browsing or the last reveal.

## Scoring and playtest values

The last surviving faction wins. At ten minutes, surviving factions score one point per remaining wall HP, one per kill and five per captured chest. Results show the chest contribution as `5 × chests captured = chest points`. Ties for the top score and simultaneous elimination of all surviving bases end in a draw.

Each sector holds five buildings, for 15 per base. Chest capture takes 12 seconds of accumulated progress with a 92-world-unit contest radius and pays 2 gold.

Barlow Regular and Bold are bundled as bitmap fonts for all platforms. [Google Fonts source](https://github.com/google/fonts/tree/main/ofl/barlow) · [SIL Open Font License](assets/fonts/OFL.txt)

Run `./gradlew core:milestone8Checks` for focused tactics and geometry checks. Card stats live in [Card.java](core/src/main/java/com/epicness/ancientplace/Card.java) and shared rules in [Rules.java](core/src/main/java/com/epicness/ancientplace/Rules.java).

## Platforms

- `core`: Main module with the application logic shared by all platforms.
- `lwjgl3`: Primary desktop platform using LWJGL3; was called 'desktop' in older docs.
- `android`: Android mobile platform. Needs Android SDK.
- `html`: Web platform using GWT and WebGL. Supports only Java projects.

## Gradle

This project uses [Gradle](https://gradle.org/) to manage dependencies.
The Gradle wrapper was included, so you can run Gradle tasks using `gradlew.bat` or `./gradlew` commands.
Useful Gradle tasks and flags:

- `--continue`: when using this flag, errors will not stop the tasks from running.
- `--daemon`: thanks to this flag, Gradle daemon will be used to run chosen tasks.
- `--offline`: when using this flag, cached dependency archives will be used.
- `--refresh-dependencies`: this flag forces validation of all dependencies. Useful for snapshot versions.
- `android:lint`: performs Android project validation.
- `build`: builds sources and archives of every project.
- `cleanEclipse`: removes Eclipse project data.
- `cleanIdea`: removes IntelliJ project data.
- `clean`: removes `build` folders, which store compiled classes and built archives.
- `eclipse`: generates Eclipse project data.
- `html:dist`: compiles GWT sources. The compiled application can be found at `html/build/dist`: you can use any HTTP server to deploy it.
- `html:superDev`: compiles GWT sources and runs the application in SuperDev mode. It will be available at [localhost:8080/html](http://localhost:8080/html). Use only during development.
- `idea`: generates IntelliJ project data.
- `lwjgl3:jar`: builds application's runnable jar, which can be found at `lwjgl3/build/libs`.
- `lwjgl3:run`: starts the application.
- `test`: runs unit tests (if any).

Note that most tasks that are not specific to a single project can be run with `name:` prefix, where the `name` should be replaced with the ID of a specific project.
For example, `core:clean` removes `build` folder only from the `core` project.
