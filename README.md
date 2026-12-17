# Souls Combat: Phases 1 and 2

Minecraft 1.21.1, NeoForge 21.1.268, Player Animator 2.0.4+1.21.1, Java 21.

## Status: read this first

**This has not been compiled against Minecraft or NeoForge, and has never run in game.** The machine it was
written on could not reach the NeoForge, Mojang or KosmX Maven servers. Neither phase is complete until it has.

| Part | State |
|---|---|
| Combat rules (`core/`) | Compiled and tested |
| Animation controller, stance rules (`client/animation/`) | Tested on Player Animator's real layer stack |
| 7 sword animations | Loaded by the real parser. Never viewed on a player model |
| Minecraft-facing code (`server/`, `network/`, rest of `client/`) | Parses as valid Java only. **Not type-checked** |
| Gradle build, GitHub workflow | Never run |

Names not confirmed from available source: `EnchantmentHelper.modifyDamage` and `doPostAttackEffects`,
`Entity.hurtMarked`, `LivingEntity.hasLineOfSight`, `OwnableEntity.getOwnerUUID`, `MinecraftServer.isPvpAllowed`,
`Input.forwardImpulse`, and the player state checks in `AnimationManager`. Others may be wrong too.

## Build

    ./gradlew build        # jar in build/libs/
    ./gradlew runClient

Or push the folder to a GitHub repository; `.github/workflows/build.yml` builds it and uploads the jar.
To play, install NeoForge, this jar, and the NeoForge ("forge" file name) build of Player Animator.

## Player Animator: a decision for you

Its author has stopped maintaining it (major bugfixes only) and recommends the successor,
Player Animation Library (PAL), which has NeoForge 1.21.1 builds. I used Player Animator as you asked.
Only `client/AnimationManager.java` and the animation JSON depend on it, so switching is cheapest now.

APIs used, read from its source: `PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory`,
`PlayerAnimationAccess.getPlayerAssociatedData`, `PlayerAnimationRegistry.getAnimation`,
`ModifierLayer.replaceAnimationWithFade`, `AbstractFadeModifier.standardFadeIn`, `MirrorModifier`,
`KeyframeAnimationPlayer`, `FirstPersonMode.THIRD_PERSON_MODEL`.

## Architecture

    click -> CombatInputHandler -> Input packet -> CombatManager (server)
                                                    CombatStateMachine   (core, pure Java)
                                                    HitDetectionManager  -> damage
             AnimationManager <- Attack/Stop packet <- NetworkManager

- **Server authoritative.** The client sends only "light" or "heavy". The server picks the attack, times it,
  finds targets and applies damage.
- **Pure core.** Rules have no Minecraft imports, so they are testable and reusable for mobs later.
- **One source of timing.** `tools/generate_animations.py` writes both animation and moveset.
  Edit the table there, not the JSON. A test fails if their lengths differ.
- **Managers from your list** appear only when they have real work. Stamina, Dodge, Parry and Poise are Phase 3;
  LockOn and CriticalAttack Phase 5; the HUD Phase 6. There are no empty placeholders.

### Overriding vanilla attacks
1. Client: `InputEvent.InteractionKeyMappingTriggered` is cancelled for items tagged `combat_weapons`.
2. Server: `AttackEntityEvent` is cancelled too, so a modified client cannot use vanilla melee.
3. Sneak + click on a block still mines. Other items behave as vanilla.

### Combat state
IDLE -> WINDUP -> ACTIVE -> RECOVERY -> IDLE, driven by tick numbers from the moveset.
One input can be buffered, only late in the swing; earlier presses are dropped. It fires at `chainTick`.
The same button continues its chain; the other button starts the other chain. The combo is remembered
for 6 ticks after a swing ends. Death, weapon swap, dimension change and logout reset it.

### Implementation decisions
- **Facing locks when a swing starts.** That is the commitment, and hits cannot be spun around.
- **The blade arc is swept across active ticks**, so a target on the left is hit later than one on the right.
  It is a horizontal arc plus a height band, not a mesh of the blade. Phase 5 refines it.
- **Vanilla hit invulnerability is cleared** before each hit, or fast combos would lose hits.
- **No client prediction yet.** Animations start when the server replies, so you will feel your ping.
- **Lunges are applied by the client**, because Minecraft movement is client-authoritative.

## Animation framework (Phase 2)

Two layers per player, both mirrored for left-handers:

| Layer | Priority | Content |
|---|---|---|
| action | 1500 | attacks; shown in first person |
| stance | 1000 | looping idle / walk / run; third person only |

| Transition | Blend (ticks) |
|---|---|
| stance to stance | 5 |
| into an attack or next combo step | 2 |
| recovery back to stance (starts 4 ticks before the end) | 4 |
| interrupt | 2 |

- Stances are worked out on each client from what it already sees, so they use no network traffic.
- Stance is off while crouching, swimming, gliding, riding, climbing, sleeping, using an item or swinging.
- Walk and run do not key the legs, so vanilla leg movement continues. Their playback rate follows real speed.
- Attacks start and end on the idle pose. Playback speed control applies to walk and run only for now;
  attacks play at their authored length, which a test keeps equal to the combat timing.
- Sword files: `assets/soulscombat/player_animations/straight_sword/`; the set that names them is in
  `weapon_animations/straight_sword.json`.

To give another weapon stances, add `weapon_animations/<name>.json` (`itemTag`, `idle`, `walk`, `run`)
and the three looping animations. No Java changes.

Without Minecraft, `tools/test_without_minecraft.sh` runs the tests (requirements are in the script).

## Controls
Left click: light (3-hit chain). R: heavy. Both rebindable in Controls. Server config: `friendlyFire`.

## In-game test checklist (needed to finish Phase 1)
1. Game starts, log says "Loaded 1 weapon movesets" and "Loaded 1 weapon animation sets".
2. Sword: left click swings once; three timed clicks give three different swings; R does the overhead.
3. Fast mashing does not speed attacks up. Movement is locked during a swing.
4. A mob takes damage as the blade arrives, once per swing, and not from behind.
5. First person and third person both look right; try left-handed in Skin Customization.
6. On a dedicated server with two players: both see each other's swings; friendlyFire and teams behave.
7. Die, switch hotbar slot and change dimension mid-swing: no stuck pose.

8. Sword in hand: idle pose, then walk and sprint, with no snapping between them. Other players show it too.
9. Put the sword away, crouch, or eat: the stance ends cleanly.

## Adding a weapon category
1. Item tag: `data/soulscombat/tags/item/<name>s.json`, then add it to `combat_weapons.json`.
2. Moveset: `data/soulscombat/movesets/<name>.json` with `itemTag`, `light[]`, `heavy[]`.
3. Animations: add rows to the generator (it currently writes only the sword; give it one table per weapon),
   or export Emotecraft/GeckoLib JSON from Blockbench into `assets/soulscombat/player_animations/<weapon>/`.
   The file's `name` must match the moveset's `animation` path, and its length the `duration`.

No Java changes are needed for steps 1 and 2.

## Files
```
.github/workflows/build.yml
.gitignore
README.md
build.gradle
gradle.properties
gradlew
gradlew.bat
settings.gradle
src/main/java/com/soulscombat/CombatConfig.java
src/main/java/com/soulscombat/SoulsCombat.java
src/main/java/com/soulscombat/client/AnimationManager.java
src/main/java/com/soulscombat/client/ClientCombatState.java
src/main/java/com/soulscombat/client/ClientSetup.java
src/main/java/com/soulscombat/client/CombatInputHandler.java
src/main/java/com/soulscombat/client/WeaponAnimationRegistry.java
src/main/java/com/soulscombat/client/animation/CombatAnimationController.java
src/main/java/com/soulscombat/client/animation/Stance.java
src/main/java/com/soulscombat/client/animation/StanceSelector.java
src/main/java/com/soulscombat/client/animation/WeaponAnimationSet.java
src/main/java/com/soulscombat/core/AttackDefinition.java
src/main/java/com/soulscombat/core/AttackType.java
src/main/java/com/soulscombat/core/CombatStateMachine.java
src/main/java/com/soulscombat/core/Moveset.java
src/main/java/com/soulscombat/core/SweepHitTest.java
src/main/java/com/soulscombat/network/NetworkManager.java
src/main/java/com/soulscombat/network/Payloads.java
src/main/java/com/soulscombat/server/CombatManager.java
src/main/java/com/soulscombat/server/CombatSession.java
src/main/java/com/soulscombat/server/HitDetectionManager.java
src/main/java/com/soulscombat/server/WeaponMovesetManager.java
src/main/resources/assets/soulscombat/lang/en_us.json
src/main/resources/assets/soulscombat/player_animations/straight_sword/sword_heavy.json
src/main/resources/assets/soulscombat/player_animations/straight_sword/sword_idle.json
src/main/resources/assets/soulscombat/player_animations/straight_sword/sword_light_1.json
src/main/resources/assets/soulscombat/player_animations/straight_sword/sword_light_2.json
src/main/resources/assets/soulscombat/player_animations/straight_sword/sword_light_3.json
src/main/resources/assets/soulscombat/player_animations/straight_sword/sword_run.json
src/main/resources/assets/soulscombat/player_animations/straight_sword/sword_walk.json
src/main/resources/assets/soulscombat/weapon_animations/straight_sword.json
src/main/resources/data/soulscombat/movesets/straight_sword.json
src/main/resources/data/soulscombat/tags/item/combat_weapons.json
src/main/resources/data/soulscombat/tags/item/straight_swords.json
src/main/templates/META-INF/neoforge.mods.toml
src/test/java/com/soulscombat/AnimationDataTest.java
src/test/java/com/soulscombat/AnimationTransitionTest.java
src/test/java/com/soulscombat/CombatStateMachineTest.java
tools/check.sh
tools/generate_animations.py
tools/test_without_minecraft.sh
```
(plus the Gradle wrapper in `gradle/`)
