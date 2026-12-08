# AncientPlace

AncientPlace is a real-time card battler for GDX Jam 39. The [game design document](GDD/index.html) records the design and open questions.

## Play the vertical slice

Run `./gradlew lwjgl3:run` or `.\gradlew.bat lwjgl3:run` on Windows. You control South in blue.

1. Redraw up to twice. Click Keep or press Enter to start the shared clock.
2. Drag from your hand or the central shop. Pickup spends gold immediately. Releasing outside the walls snaps the drop back to your base. Holding a paid card across a reset keeps it.
3. Click a road out of South to dispatch units. Hold keeps future departures home to defend. Birds beat fish, fish beat frogs and frogs beat birds.
4. Send troops past a chest to claim it. Opposing colors inside its dotted circle freeze the bar.
5. Pan with WASD, arrows or right drag. Zoom with Q/E or the wheel. Space returns to the overview. Click Play Again or press Enter after the match.

## Playtest settings

These are reversible slice choices. Redraws replace the whole hand, marching units keep their road, and surviving troops return home when their target falls. A base has four building sites and starts with four creature slots. Houses add three slots. Blocked trees skip that batch. An old chest claim must decay to zero before a rival starts claiming.

Run `./gradlew core:check` for the simulation checks and a 100-seed timing sample with South idle. Tune prices and unit stats in [Card.java](core/src/main/java/com/epicness/ancientplace/Card.java) and the other parameters in [Rules.java](core/src/main/java/com/epicness/ancientplace/Rules.java).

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
