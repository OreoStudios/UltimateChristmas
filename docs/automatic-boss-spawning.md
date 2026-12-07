# Automatic boss spawning and respawn

This is an **opt-in** feature of the `bosses` module. Existing servers
continue to use `/christmas boss spawn grinch` unchanged.

In `plugins/UltimateChristmas/modules/bosses.yml`, under *each* boss
(`grinch`, `krampus`, `frost_monarch`, or a custom boss):

```yaml
auto-spawn:
  enabled: true
  interval-minutes: 60
  respawn-after-death-minutes: 30
  max-alive: 1
  announce: true
  locations:
    - { world: world, x: 100, y: 65, z: -50 }
    - "world,200,65,100"
```

- The initial encounter happens after the configured interval while the season
  is active and at least one player is online.
- The location is chosen randomly from the list; only loaded worlds are valid.
- A killed boss gets its own respawn countdown, starting at death.
- `max-alive` caps **automatic** spawns for the same boss type; manual commands
  are intentionally unchanged.
- `announce: false` suppresses the automatic spawn broadcast/taunts.
- A legacy `spawn: { world, x, y, z }` location is used if `locations`
  is empty.
- Disable or update a policy without restarting the entire plugin:
  `/christmas module reload bosses`.

The timer is module-owned; stopping the module cancels future spawning.
World creation runs on Paper's location-region scheduler.

WorldGuard entry triggers and calendar scheduling are available separately:
see [region encounters](boss-worldguard-regions.md) and the [event scheduler](christmas-event-scheduler.md).


## Encounter lifetime (4.1.9)

All boss spawn paths have a 15-minute default lifetime, even when automatic
spawning is disabled. Configure each boss independently:

```yaml
despawn:
  enabled: true
  stay-minutes: 15
  announce: true
minions:
  max-alive: 8
  despawn-after-seconds: 120
```

Use `stay-seconds` for shorter tests, or set `enabled: false` / lifetime 0
for unlimited encounters. Legacy `stay-minutes` and `stayMinutes` under the
boss or its auto-spawn section are accepted when the new setting is absent.
Minion limits count all tracked summons for the individual boss, not just
nearby entities. Summons are temporary; expiry or manual despawn removes the
boss, its summons, display models and bar without kill rewards. Automatic
spawns wait the normal interval after a despawn; kills retain their separate
respawn-after-death cooldown. Changes to lifetimes apply to new encounters.


## Location editing and migration (4.1.10)

Use `/christmas boss addlocation grinch` in-game to append your current position as one YAML map. The command does not enable automatic spawning by itself. Existing malformed flat coordinate lists and nested four-value tuples are normalized on startup; valid CSV strings and map entries are preserved. Invalid entries are retained for diagnosis. Restart the bosses module to apply entity/model changes to already spawned encounters.
