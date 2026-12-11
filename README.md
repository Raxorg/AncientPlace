# Ancient War

Ancient War is a real-time card battler for GDX Jam 39. The [Version 1.5 game design document](GDD/index.html) covers Milestone 12 and inventories all 48 atlas regions, including the in-game `skull` and `settingsGear`. The [Listening Room](GDD/listening-room/index.html) lets you audition the music and cues separately.

## Play the vertical slice

Run `./gradlew lwjgl3:run` or `.\gradlew.bat lwjgl3:run` on Windows. The desktop game opens borderless on the primary display. Use `lwjgl3:run --args="--monitor=1"` to pick another display by its zero-based monitor index.

1. Press a key, click or tap on the welcome screen. Pick North, East, South or West. Setup shows 14 shared cards and that faction’s two exclusives. Fill all 25 slots with legal cards, including duplicates, or load the shared Balanced Preset. Start and Enter both check the bag. Switching factions keeps shared cards and reports how many slots opened. Hover or tap the locked card to see its unlock condition.
2. The camera moves from the opening wide view to your base and the match UI fades in. Click up to two cards to mark them for replacement. Click again to unmark. Confirm with the button or Enter. Replacements come from the 21 entries outside your opening hand. Both clocks wait for confirmation.
3. Drag a card from the four-card fan. The hovered card rises above its neighbors. You pay on valid release using live gold, housing, sites, tool targets and campfire clearances. Drop creatures and plot buildings inside your front semicircle. Camp can go on clear battlefield ground beyond the base. A valid crowded creature drop reserves one housing slot and can queue for space. An invalid drop returns the card to its slot while that deal is active. After a reset it discards the old card and leaves the four newly dealt cards intact.
4. Click one of the four offers under the shared market awning to pay and claim it. The card flies to your purchase slot, which stays occupied until a valid free placement or equip. An invalid drop returns it to that slot, even across resets. A successful play adds one copy to the bag at its normal cost for future draws.
5. Click a road out of your base to dispatch creatures played from cards. Hold keeps this group home to defend. Changing orders affects future departures only. Birds beat fish, fish beat frogs and frogs beat birds.
6. Watch the disc for a chest icon. When that cycle ends, empty outer corners refill together. The first wave arrives at 72 seconds. Troops at or past a corner on its route can capture it. Opposing marchers inside the dotted circle freeze progress, including marchers on other routes. A rival must drain the previous claim before taking over.
7. Use the bottom-right cog to open **Settings** for saved audio controls, or **?** to open **Controls** for input help. Esc opens the pause panel or resumes play. Both panels and the Codex keep the match paused until you Resume. Pan with WASD, arrows or right drag. Zoom with Q/E or the wheel. Space returns to the overview. Click Play Again or press Enter once results appear to return to setup.

The shared Balanced Preset holds 3 birds, 3 fish, 3 frogs, 4 houses, 2 trees, 2 stickmen and 1 each of sword, pickaxe, horse, cannon, golem, dragon, tower and windmill.

A completed win, defeat or draw unlocks the second card for each faction and the hue picker. Existing unlocks carry over. Click or drag on the hue bar to preview and release to save. **Reset** restores the default. The chosen hue saves across matches and restarts, with the faction’s default saturation and value.

## Faction cards

| Faction | Available immediately | Complete a match |
| --- | --- | --- |
| North / Red | **Lodge** · 3 gold, +5 housing | **Sentinel** · 4 gold, defensive projectile for 4 damage and a 1-second cooldown |
| East / Yellow | **Granary** · 4 gold, +2 gold per reset | **Airship** · 5 gold, mobile ranged siege with 28 HP and 7 wall damage |
| South / Blue | **Camp** · 3 gold, temporary healing campfire | **Stag** · 2 gold, fast scout with 14 HP |
| West / Green | **Mushroom Hut** · 1 gold, +1 housing | **Spider** · 2 gold, light melee with 16 HP and 3 damage |

Faction cards come from the human player’s starting bag. The shared market and automatic castle recruit pools stay the same. See the [card values](GDD/index.html#faction-cards) for full stats.

## Build and deploy

The four bases sit at the edge midpoints of a 2×2 road grid. All six routes measure about 1,794 world units from gate to gate. The orange clockwork stall sits behind and to the right of the human castle, clear of roads and the backyard mine. Drag a Tree to preview its site and permanent road. A 2-gold House adds three housing slots in any sector and uses `houseAlternate` art. The Lodge uses `house`.

Camp previews a 16-world-unit solid footprint and 96-world-unit healing radius. Its provisional lifetime is 12 seconds. A living ally in range gains 1 HP per second up to normal maximum HP. Overlapping fires heal at the same rate as one. Camp uses no plot and its footprint clears creatures, other fires, walls, buildings, plots, gates and spawn positions. Swept movement lets troops go around the footprint. Expiration removes the healing area and the obstacle.

Select one of your buildings and click **Demolish** to free the plot. Demolition gives no refund and immediately removes the building’s housing or income. Existing creatures and recruits already in the entry queue remain. A recruit still waiting inside the building and any partial production are lost.

On opening confirmation and at every reset, each surviving castle recruits four creatures for free. Each is independently a bird, fish or frog with equal odds. One goes left, two go down the middle and one goes right. Hold and direct road orders apply only to directly played creatures.

Every creature draws individually with a 13-world-unit footprint radius. Dragons and golems use 39-world-unit battlefield art, up from 26. Swept collision and short sidesteps let faster troops pass when there is room. Recruits and direct deployments queue behind blocked entrances. Troops use their actual positions and projected route progress. Lateral movement within a lane still counts toward chest coverage once the troop passes the corner.

Road troops detect enemies at 112 world units, pursue at their normal average speed, and strike within 32 units in melee. After leaving the road in a fight, they walk to the nearest eligible point on any road, with ties favoring their old road. They can contest a chest while pursuing inside its circle. Siege requires reaching the destination gate and deals wall damage after four siege swings. Held defenders close locally and return to their posts. Troops reaching a fallen castle keep moving through the ruins toward a surviving rival.

Cannon and Airship are the only ranged creatures. They stop and fire within provisional ranges of 104 and 88 world units, respectively. Their shots travel at 300 and 360 world units per second. Tower and Sentinel shoot the nearest living enemy in their existing 72-unit wall-sector band or within a provisional 120-world-unit radius of the building. Earlier creature spawn breaks exact ties. Both defenses fire at 420 world units per second with a 1-second cooldown. These speeds are provisional.

Ranged shots follow their target as faction-colored circles. Cooldown and the defensive scale pulse start at launch. Damage, recoil and any kill credit resolve once on arrival. A shot whose target dies in flight disappears at the target’s last position. Shots, healing and campfire lifetime follow match ticks, including pauses for discovery reveals.

Melee attackers lunge visually while frogs keep their tongue strike. Frogs hop for 14 ticks and pause for 10, covering 40.8 world units in 0.80 seconds at an average of 51 units per second. Fish roll and flick their tails. Hits recoil the sprite and its equipment. Each battlefield death leaves a skull that rises and fades, including on the closing tick.

## Rival tactics

Each new match shuffles Raider, Builder and Opportunist across the three AI factions. A rival keeps its assigned style for the match. AI Green starts with 20 frogs, 3 houses and 2 windmills, and prefers frogs among troop options under any style. Human Green uses the regular bag builder. Rivals rank legal plays and purchases, and can wait when none fit.

- **Raider** sends cheap attackers toward the least-defended approach, using lower wall HP and its existing road to break ties. Housing or a sword can unblock the attack. It considers its first windmill only after pressure plays and other support, with a payout still ahead.
- **Builder** favors houses at one spare slot or less, then trees toward living rivals and productive investments. It Holds until three attackers are ready, housing is full with at least one ready, or a reset arrives with attackers held. Gate congestion delays the released group. The Builder returns to Hold once its last member departs.
- **Opportunist** favors uncovered corners it can contest, then approaches with at most one local defender. It keeps a living road when neither is available. It waits six seconds between road changes unless the destination falls, and changes an active road only for a better objective or when its objective disappears. It favors affordable troops for openings and legal support otherwise.

### Additional cards

| Card | Gold | Role |
| --- | ---: | --- |
| Stickman | 1 | Occupies one housing slot and idles at home until armed. |
| Sword | 1 | Permanently equips a friendly unarmed stickman. The armed unit follows Hold and road orders without using extra housing. |
| Pickaxe | 2 | Sends an unarmed stickman to its crystal outcrop. Dragons and golems can also equip it and gain frustration. |
| Horse | 3 | Fast cavalry for intersections and chests. |
| Cannon | 4 | Slow ranged siege unit with heavy wall damage. |
| Golem | 4 | Slow frontline unit with 54 HP. |
| Dragon | 6 | Heavy damage to creatures and walls. |
| Tower | 3 | Deals 3 damage on projectile arrival. Covers its wall sector and nearby ground. |
| Windmill | 2 | Adds one gold at each subsequent reset and occupies a building site. |

## Population and timing

Factions start with 5 gold and 8 housing. Birds, fish and frogs cost 1 gold each, and both tools come from bag building. Every 24 seconds the market restocks, hands change and surviving factions collect 4 base gold plus any windmill, Granary or mining income. A chest payout updates the current market offers immediately. Each AI waits four to seven seconds after restock before shopping, with the first delay starting on opening confirmation.

All living creatures count toward housing, including troops away from home. A Tree grows one bird every 31.2 seconds (936 ticks) and holds a ready recruit at full housing. All ready Trees release together when space opens, even if the batch puts you over capacity. Their next timers start on release. The four castle recruits arrive afterward and enter even at full housing. Production bars track each Tree’s timer and the castle cycle.

## Mining and the codex

Each faction has one backyard outcrop and one worker slot. A stickman reserves it as soon as it equips a pickaxe. Once it arrives and starts mining, it earns 2 gold per reset and still occupies one housing slot. The `+X` beside the current gold shows the next reset’s expected income from the base, economy buildings and active mining. Coin icons accompany numeric prices and the HUD gold total.

Drag a tool within 36 world units of a living, eligible friendly creature. A sword equips an unarmed stickman for combat. Dragons and golems keep their orders when equipped with a pickaxe. Their incident chances rise at each subsequent reset through 10%, 20%, 30%, 40% and 50%, then stay at 50%.

A first player-owned incident pauses after the current tick and reveals the entry. Dismiss any queued reveals to resume with the previous camera position and zoom. Entries save across matches and restarts. Open the **Codex** from setup or the pause menu. Every third dragon spawned across all factions keeps its goofy sitting and jumping poses for life.

## Audio

The Ancient Engine plays on the welcome screen. On the web, select **Enable audio** to hear it before entering setup. Frog Tax plays in setup and drops to half level during the camera move and opening hand. **Settings** saves separate volume and mute controls for music and effects. Defaults are 45% and 75%.

Confirming the opening hand starts Clockwork Kingdom and the match clock together. The three 120 BPM battle pieces change on 24-second cycle boundaries.

| Start | Track | Cycles |
| --- | --- | --- |
| 0:00 | Clockwork Kingdom | 1–2 |
| 0:48 | The Brass Battalion | 3–5 |
| 2:00 | Siege of the Clocktower | 6–9 |
| 3:36 | The Brass Battalion | 10–12 |
| 4:48 | Clockwork Kingdom | 13–14 |
| 5:36 | Siege of the Clocktower | 15–18 |
| 7:12 | The Brass Battalion | 19–21 |
| 8:24 | Siege of the Clocktower | 22–25 |

Settings and Controls pause the match score. Lanterns Below plays while browsing the Codex. Closing it during a match returns to the paused panel. A discovery plays one short musical edit, then waits in silence until dismissal. The battle score fades out at match end. Victory, Defeat or Draw plays once when the scoreboard appears, after any final skull animation. Play Again can interrupt it.

The market plays one global cue per reset, including the chest wave only if a new chest appears. Card lifts, returns, refusals, construction, tools and demolition have distinct feedback. Purchases sound at payment and slot arrival. Nearby workers strike crystal, camps signal effective healing and dragons can complain after the deal.

Up to four positional voices share the battlefield. Movement and secondary details leave one place for prominent events. Only one impact or combat death plays at once. Launch sounds belong to the shooter, hits to resolved damage, and a falling castle replaces the final wall hit. The player’s own collapse stays audible across the map.

Run `./gradlew core:audioChecks` for device-free music and cue checks. The [Listening Room](GDD/listening-room/index.html) includes the original recordings and three simulated field mixes.

## Scoring and playtest values

The last surviving faction wins. At ten minutes, surviving factions score one point per remaining wall HP, one per kill and five per captured chest. Results show the chest contribution as `5 × chests captured = chest points`. Ties for the top score and simultaneous elimination of all surviving bases end in a draw.

Each sector holds five buildings, for 15 per base. Chest capture takes 12 seconds of accumulated progress with a 92-world-unit contest radius and pays 2 gold.

Barlow Regular and Bold are bundled as bitmap fonts for all platforms. [Google Fonts source](https://github.com/google/fonts/tree/main/ofl/barlow) · [SIL Open Font License](assets/fonts/OFL.txt)

Run `./gradlew core:milestone12Checks` for headless combat, Camp, facing and input checks. The `core:test` task also runs the earlier milestone and atlas checks. Card stats live in [Card.java](core/src/main/java/com/epicness/ancientplace/Card.java) and shared rules in [Rules.java](core/src/main/java/com/epicness/ancientplace/Rules.java).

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
