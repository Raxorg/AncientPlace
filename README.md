# AncientPlace

AncientPlace is a real-time card battler for GDX Jam 39. The [game design document](GDD/index.html) records the rules and playtest values for draft 0.7.

## Play the vertical slice

Run `./gradlew lwjgl3:run` or `.\gradlew.bat lwjgl3:run` on Windows. You control South in blue.

1. Click up to two cards to mark them for replacement. Click again to unmark. Confirm once with the button or Enter. Replacements come from the 21 entries outside your opening hand. Both clocks wait for confirmation.
2. Drag from your hand or the four offers around the central machine. Pickup spends gold immediately. A market purchase also adds one copy to your bag. Releasing outside the walls snaps the drop back to your base. A paid card stays yours across a reset, even if housing fills.
3. Click a road out of South to dispatch units. Hold keeps troops at home to defend. Changing orders affects future departures only. Birds beat fish, fish beat frogs and frogs beat birds.
4. Watch the disc for a chest icon. When that cycle ends, empty diagonal midpoints refill together. The first wave arrives at 72 seconds. Send troops at least halfway down the road to advance the bar. Opposing colors inside the dotted circle freeze it. A rival must drain the previous claim before taking over.
5. Pan with WASD, arrows or right drag. Zoom with Q/E or the wheel. Space returns to the overview. Click Play Again or press Enter after the match.

## Population and timing

Every 24 seconds the market restocks, hands change and surviving factions collect four gold. Each AI waits a fresh two to five seconds before shopping. Troops keep fighting during the reset.

All living creatures count toward the starting five housing slots, including troops away from home. Each house adds three slots. A tree grows one bird in two cycles (48 seconds). When full, it holds one bird until space opens. All ready trees release together, even if that puts you over capacity. Their next timer starts on release.

## Slice choices and checks

The player uses a preset 25-card bag. Bases have four building sites, and surviving troops return home when their target falls. Chest capture currently takes seven seconds and pays two gold. The market clunk is a placeholder.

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
