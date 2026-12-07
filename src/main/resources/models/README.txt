UltimateChristmas 4.1 - remastered boss models
=============================================

The built-in display provider renders all seven models without a model plugin.
The client must load the generated resource pack. ModelEngine and BetterModel
remain optional providers, configured separately.

Bundled cube projects with embedded pixel atlases:
  grinch.bbmodel: idle, walk, run, attack, laugh, summon, steal, hurt, rage,
                  death, celebrate
  grinch_minion_sneaky.bbmodel
  grinch_minion_strong.bbmodel
  grinch_minion_crazy.bbmodel
    Each minion: idle, walk, run, attack, laugh, carry_present, hurt, death.
  santa_claus.bbmodel: idle, walk, wave, laugh, drop_gift, give_gift,
                       interact, celebrate

KRAMPUS AND FROST MONARCH (4.1.11)
  krampus.bbmodel: horned demon with sack, chains, fangs and articulated jaw.
  frost_monarch.bbmodel: armoured ice king with crown, sword and articulated cape.
  Both: idle, walk, run, attack, spawn, hurt, death, rage, victory,
        summon, roar, frost, leap.
  Krampus specials: claw_swipe (cone), chain_pull (pull), ground_slam (radius),
    horn_charge (line and forward lunge).
  Frost Monarch specials: ice_slash (cone), ice_lance (line), glacial_burst
    (radius and slow), frozen_prison (marked ground zone and strong slow).
  All eight specials have matching one-shot clips and fixed warning footprints.
  Damage scales with attack-damage; remove names from abilities to disable them.
  Existing non-stock ability lists are retained; exact stock lists gain specials.
  Vanilla provider: none still uses the particle warnings and timed impacts.
  /christmas boss spawn krampus
  /christmas boss spawn frost_monarch
  /christmas boss animate krampus roar
  /christmas boss animate frost_monarch frost
  Krampus keeps its configured PIGLIN_BRUTE entity in the Overworld:
  boss piglins and hoglins are immune to zombification, and vanilla entity
  transformations are cancelled for live bosses and encounter-owned summons.
  Test by keeping Krampus loaded in an Overworld for at least 60 seconds;
  its model, boss bar and encounter must remain intact. Repeat with provider:
  none to verify the vanilla base remains a piglin brute.
  Both use the built-in display renderer; set model.provider: none to use
  vanilla entities. Existing stats and ability behavior remain configurable.

SANTA (modules/santa.yml, model section)
  idle/walk: while resting / strolling around his spawn point
  wave: when he appears, and at each player who walks up to him
  drop_gift: at random intervals while he is spawned (gifts.drops); the real
             present item lands where the clip sets its "gift" bone down
  interact: a player right-clicks him (he gives nothing on click)
  give_gift: not used by default; assign it to any slot under animations
  celebrate: a player opens one of his presents nearby
  laugh: farewell, played before he leaves
  /christmas santa spawn   (at your feet if no spawn-locations are set)
  /christmas santa drop    (play the drop now)

The Grinch uses movement speed 0.18 (previously 0.30), a 0.32 blocks/tick run
animation threshold and 0.85 locomotion playback rate. Rage does not increase
his movement speed. Change these deliberately in modules/bosses.yml if desired.

ANIMATION EVENTS
  idle/walk/run: chosen from actual horizontal movement
  attack: melee hit; hurt: nonfatal incoming damage
  spawn: laugh; summon ability: summon; roar: laugh; frost: steal gesture
  rage: once below 35% health; victory: celebrate after killing a player
  death: the display finishes its authored defeat after the base mob dies
  minions: carry_present while resting without a combat target

Summon cycles through Sneaky, Strong and Crazy, using their model settings and
stats. Summoned health is 35% of the corresponding standalone mini-boss health.
By default at most eight summoned minions per encounter are allowed. Death/despawn cleanup is
restricted to minions belonging to that particular boss encounter.

TRYING THE MODELS
  /christmas boss spawn grinch
  /christmas boss spawn grinch_sneaky
  /christmas boss spawn grinch_strong
  /christmas boss spawn grinch_crazy
  /christmas boss animate grinch summon
  /christmas boss animate grinch celebrate

The animate command plays any authored clip once; tab completion lists clips.
A held death preview stays down until the boss is despawned. It does not kill
the entity or grant rewards. Normally death is driven by the actual kill.

RESOURCE PACK
Maven generates src/main/resources/pack/UltimateChristmas-Models.zip and embeds
it in the jar. It is unpacked to plugins/UltimateChristmas/pack/ on startup.
Host the new zip at your existing resource-pack.url, or merge its assets into
your server's pack. Players must download the updated pack. No hosting URL is
invented or changed automatically.

Two independently generated ZIPs are installed in pack/:
  UltimateChristmas-Models.zip        original modern pack (1.21.8, format 64)
  UltimateChristmas-Models-Legacy.zip legacy pack (1.21–1.21.4, formats 34–46)

The legacy ZIP includes 1.21.4 item definitions, 1.21.2/3 model aliases,
explicit texture atlas sources, and 1.21/1.21.1 paper CustomModelData
overrides. Merge paper overrides with any other pack using that material.
The plugin chooses the local ZIP/hash by server version. Set
resource-pack.legacy-url for older servers, or point resource-pack.url at
the correct ZIP for a single-version server. Mixed-version proxy networks
need client-version-aware pack distribution. Pack format compatibility does
not certify server API compatibility; test the actual Paper/client combination.
To use vanilla entities instead, set model.provider: none on the relevant
bosses/minions and Santa. Clearing the URL alone does not disable rendering.

UPGRADING
Bundled assets are versioned by their content, including animation rigs.
Changed bundles automatically replace matching shipped models, rigs and pack;
previous copies are kept in plugins/UltimateChristmas/model-backups/.
Files installed by a previous manifest but no longer shipped are backed up
and removed. Additional server-owned models/rigs are left alone. With an
unchanged bundle, local edits survive a restart; missing files are restored.

The safe bosses.yml migration adds only missing model defaults and repairs
flattened coordinate lists. It backs up the original file beside it as
bosses.yml.before-boss-expansion-combat-4.1.11. Explicit provider, entity type,
speed, hitbox, minion, reward and other settings are never replaced. Older
backups can be used to recover settings lost by the previous migration.

BUILDING / EDITING
Requires JDK 21+ and Python 3.10+ (standard library for model compilation).
  python tools/generate_resourcepack.py
  python -m unittest discover -s tools -p "test_*.py"
  mvn -B -ntp clean verify

Maven regenerates models at generate-resources. Set -Dpython.executable=python3
if that is the Python command on your machine. The .bbmodel files remain the
source of truth; do not edit generated rigs or item models in the repository.

The compiler supports cube geometry, per-face UVs, arbitrary ZYX cube/bone
rest rotations, numeric rotation/position/scale tracks and loop/once/hold.
It rejects unbaked expressions and unsupported interpolation instead of
silently dropping them. Keep cube geometry, embedded texture and bone hierarchy when editing.

The built-in runtime is tested against poses captured from Blockbench, including
blink scaling and rotated cube leaves. Those tests do not replace a client
check of resource-pack loading, hitboxes and combat on the deployment server.
Fabled is not a dependency of UltimateChristmas's built-in renderer. External
Fabled/ModelEngine/BetterModel workflows need their own integration check.
