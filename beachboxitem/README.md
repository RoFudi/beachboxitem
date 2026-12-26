# BeachBoxItem

Custom item **stats, enchantments, potion effects, actions and 30 animated skills** for
Bukkit / Spigot / Paper / Purpur / **Folia** — Minecraft **1.21.6 → 26.x** (Java 21+).

## Build (Maven)

```bash
cd beachboxitem
mvn clean package
# -> target/BeachBoxItem-1.0.0.jar  (drop it into your server's /plugins folder)
```

The plugin is compiled against the oldest supported API (1.21.6) and only uses stable Bukkit API
(registries, display entities and sounds/particles are looked up by key), so one jar runs on every supported version.
Folia is detected at runtime and region/entity schedulers are used automatically.

## Commands (`/bi`, `/bbi`, `/beachboxitem`) — permission `beachboxitem.admin`

| Command | Description |
| --- | --- |
| `/bi` | Opens the menu: every stat, effect, skill and enchantment (per weapon / armor type). Icons are clickable. |
| `/bi stat <stat> <value>` | Adds / sets a custom stat (`0` removes). Stats backed by a vanilla attribute (armor, max_health, movement_speed, attack_damage...) use the raw vanilla value: `armor 1` = +1 armor, `movement_speed 0.02` = +0.02 (vanilla base 0.1). `/bi stat remove <stat>`, `clear`, `list` |
| `/mana add <player> <amount>` | Permanently adds to the maximum mana of a player (negative removes). Also `/mana set <player> <amount>` and `/mana info [player]` |
| `/manarepair [player]` | Refills the mana pool |
| `/bi enchant <enchantment> <level>` | Applies any vanilla enchantment (tab-complete lists all). Level `0` removes. |
| `/bi effect add <effect> <level>` | Potion effect while the item is held. `remove`, `clear`, `list` |
| `/bi skill add <skill> <level> [cooldown]` | Adds one of the skills (right click to cast). The optional cooldown (seconds, `default` resets) is stored per item. Also `cooldown <skill> <seconds>`, `remove`, `clear`, `list` |
| `/bi action set <trigger> <command>` | Runs a command on `right_click`, `left_click`, `shift_right_click`, `shift_left_click`, `hit_entity`, `swap_hand`, `consume`. Also `add`, `remove`, `clear`, `list`, `cooldown`. Prefixes: `[console]` `[player]` `[op]` `[message]` `[sound]` (ItemTag style `commandasconsole`, `commandasop`, `command` also work). |
| `/bi lore add\|insert\|set\|remove\|clear\|list\|blank\|replace\|swap` | Description lines (ItemEdit style) |
| `/bi rename <name>` | Rename with `&` codes, `&#RRGGBB` and `<gradient:#a:#b>text</gradient>` |
| `/bi hide <flag>` / `hideall` / `showall` | Tooltip flags |
| `/bi armor set <head\|chest\|legs\|feet>` | Makes the held item wearable in that armor slot even if it is not armor (right-click or shift-click to equip). `/bi armor remove` undoes it |
| `/bi unbreakable` | Toggle unbreakable |
| `/bi info`, `/bi reload`, `/bi help` | Utility |

## Language

Every player facing message (chat, action bars, help) lives in `plugins/BeachBoxItem/language.yml`
(English by default). The file is generated on first start; edit it and run `/bi reload` — no restart needed.
`config.yml` only keeps gameplay settings.

## Lore layout

Generated automatically whenever something is added. Order: description → enchantments → effects → `addbefore` lines → stats → **elements** (fire / ice / thunder... damage and defense, shown as their own block) → `addafter` lines → skills.
One blank line between blocks, small caps text with RGB colors. Section titles are hidden by default; set `lore.headers: true` in `config.yml` to show them again.

## Stats

104 stats in 8 categories (offensive, defensive, elemental, movement & attributes, mining / pickaxe, utility, skills & mana, requirements),
modelled after MMOItems. Stats are summed from the held item, the off hand and worn armor.

## Skills (32)

Fireball, Frost Nova, Thunder Smite, Glacial Lance, Inferno Wave, Poison Cloud, Chain Lightning, Tornado, Meteor Strike,
Starfall, Blink, Dash, Shadow Step, Ground Slam, Levitation Pulse, Whirlwind, Spectral Blades, Sonic Boom, Soul Drain,
Arcane Missiles, Chain Bind, Dragon Breath, Wind Slash, Healing Aura, Berserk, Stone Shield, Holy Nova, Phoenix Rise,
Chrono Freeze, Void Rift, **Chaos Magic** and the ultimate **Ten Rings** (75 mana, the strongest skill). Cast: a golden seal spreads under you and ten pillars of light rise, ten rings spiral around you like a gyroscope, fly out one after another, hunt every enemy and clamp a spinning shackle on it, then line up in front of you like a cannon barrel that keeps following your crosshair while a sun charges at the muzzle and finally fire a huge energy beam with a ring tunnel and a double helix. Items that carry the skill also animate on every left-click swing (rings thrown along your look direction) and on every melee hit (rings sweep through the victim, cage rings contract, shockwave on the ground). Both can be switched off in `config.yml` (`skills.ten-rings`).
**Chaos Magic** (60 mana): a blood-red pentagram is drawn, the blocks around you rip out of the ground, orbit you in a scarlet storm, flash blood red, charge with red lightning and are then hurled in four volleys at your enemies, followed by one huge burst. **It never changes the real world**: the flying blocks are display copies and the originals are only hidden on the clients while the skill runs; the ground under your feet (about 2.4 blocks around you) and any column with a creature on it is never touched, so it is safe on spawn. Tune it in `config.yml` (`skills.chaos-magic`).
Every skill uses block displays, item displays, particles and sounds.
The VFX engine pops displays in and fades them out, uses client-side interpolation for motion, and builds expanding shockwave rings, comet trails, beams, rays and orbs - so effects stay smooth at any frame rate and never leave entities behind.
Cooldown / mana can be overridden in `config.yml` (`skills.settings.<id>`).
