# AncientPlace

AncientPlace is a real-time card battler for GDX Jam 39. The [game design document](GDD/index.html) records the rules and playtest values for draft 0.9.

## Play the vertical slice

Run `./gradlew lwjgl3:run` or `.\gradlew.bat lwjgl3:run` on Windows.

1. Pick North, East, South or West. Use the balanced preset or add any mix of birds, fish, frogs, houses and trees with the `+` and `-` buttons. Start becomes available when the bag holds 25 cards. The AI controls the other three factions.
2. The camera moves from the opening wide view to your base and the match UI fades in. Click up to two cards to mark them for replacement. Click again to unmark. Confirm with the button or Enter. Replacements come from the 21 entries outside your opening hand. Both clocks wait for confirmation.
3. Drag from the four-card hand to pay for and place a card. Creature drops outside the walls snap back into your base. A valid drag stays committed across a reset, even if housing fills while you hold it.
4. Click one of the four market offers to pay and claim it. The card flies to your separate purchase slot and waits there across resets. Drag it out for free when a placement is available. Once placed, it adds one entry to the bag at its regular play cost for future draws. An occupied slot blocks further purchases.
5. Click a road out of your base to dispatch creatures played from cards. Hold keeps this group home to defend. Changing orders affects future departures only. Birds beat fish, fish beat frogs and frogs beat birds.
6. Watch the disc for a chest icon. When that cycle ends, empty midpoints on the four adjacent routes refill together. The first wave arrives at 72 seconds. Send troops at least halfway down the road to advance the bar. Opposing colors inside the dotted circle freeze it. A rival must drain the previous claim before taking over.
7. Pan with WASD, arrows or right drag. Zoom with Q/E or the wheel. Space returns to the overview. Click Play Again or press Enter after the match to edit your setup and start another match.

## Build and deploy

The four bases form a square around the market. Each semicircle faces inward and opens onto two shorter roads to adjacent bases and a middle road to the opposite base. Drag a tree to preview its permanent road in gold. South’s left sector supplies West, the middle supplies North and the right supplies East. Occupied drops snap within the chosen sector first. If it fills, the preview shows the nearest alternative before release. A house adds three housing slots to the whole faction in any sector.

On opening confirmation and at every new cycle, each surviving castle rolls a bird, fish or frog with equal chances and sends it down the middle road for free. Hold and direct road orders never affect trees or castles.

Creatures have 24 HP and walls have 100 HP. When a wall falls, its owner's troops disappear. Other troops finish their approach, then cross the ruins toward a randomly chosen surviving rival. New troops keep using their original lanes through fallen bases. Nobody returns home.

## Population and timing

Every 24 seconds the market restocks, hands change and surviving factions collect four gold. Market offers are houses and trees, with repeats allowed. Each AI waits a fresh four to seven seconds after restock before shopping. The first delay starts when the player confirms the opening hand. AI Green starts with frogs and can shop for buildings. Troops keep fighting during the reset.

All living creatures count toward the starting five housing slots, including troops away from home. A tree grows one bird in two cycles (48 seconds). When housing is full, it holds one bird until space opens. All ready trees release together, even if that puts you over capacity. Their next timer starts on release. Castle recruits arrive after ready birds, count toward population and always enter even at full housing. Castles and trees show production progress above the building. A waiting tree keeps its bar full.

## Scoring and playtest values

The last surviving faction wins. At ten minutes, surviving factions score one point per remaining wall HP, one per kill and five per captured chest. Results show the chest contribution as `5 × chests captured = chest points`. Ties for the top score and simultaneous elimination of all surviving bases end in a draw.

Each sector currently holds five buildings, for 15 per base. Chest capture takes seven seconds and pays two gold. The existing market clunk is a placeholder.

Run `./gradlew core:check` for focused simulation checks. Tune prices and unit stats in [Card.java](core/src/main/java/com/epicness/ancientplace/Card.java) and the other parameters in [Rules.java](core/src/main/java/com/epicness/ancientplace/Rules.java).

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
