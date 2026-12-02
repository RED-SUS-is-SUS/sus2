# ItemsAdder custom entity model checklist

ItemsAdder models must be authored in Blockbench using the ItemsAdder Entity Model project/export format. The Java plugin currently keeps the Bukkit AI stand-ins; its reflective `CustomEntity.convert` probe is experimental and is not treated as a working conversion path. Published Java API examples document custom entity spawning and lookup, not a guaranteed conversion method for an already-running mob. Export each `.iaentitymodel` into `contents/poisonouspotato/` and put its PNG atlas in `textures/entity/`. Only after models, atlases and animation files exist should `entities.yml.template` be copied to `configs/entities.yml`; then implement/test an entity spawn strategy against the exact ItemsAdder API build.

| Entity ID | Base Bukkit entity | Content family | Required animation set |
|---|---|---|---|
| `batato` | `BAT` | Poisonous Potato Isles | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `poisonous_potato_zombie` | `HUSK` | Poisonous Potato Isles | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `toxifin_slab` | `GUARDIAN` | Poisonous Potato Isles | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `plaguewhale_slab` | `ELDER_GUARDIAN` | Poisonous Potato Isles | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `mega_spud` | `RAVAGER` | Poisonous Potato Isles | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `monarch` | `PHANTOM` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `blub` | `RABBIT` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `nuzzle` | `SHEEP` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `slabber` | `SLIME` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `singer` | `VILLAGER` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `echo_golem` | `IRON_GOLEM` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `sifter_seedling` | `HUSK` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `sifter_nester` | `CAVE_SPIDER` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `sifter_pollinator` | `BEE` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `stalker` | `HUSK` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `scavenger` | `CAVE_SPIDER` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `dark_sniffer` | `SNIFFER` | The Sift | idle, locomotion, attack, hurt, death; add special ability animation where relevant |
| `lukes_mom` | `RAVAGER` | Ancient City boss | idle, locomotion, attack, hurt, death; add special ability animation where relevant |

**Current limitation:** no original model geometry or texture sheets were supplied, so these are work-order entries, not finished models. Do not activate the entity config until exported model folders exist.
