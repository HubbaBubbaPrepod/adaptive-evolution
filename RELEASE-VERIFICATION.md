# Adaptive Evolution 1.0 release verification

Target: Minecraft Java 1.21.1 and Java 21. Three JARs serve four loaders. The Fabric and Quilt servers used the same JAR.

| Check | Evidence |
| --- | --- |
| Fabric 0.16.14, Quilt 0.30.2, Forge 52.1.0, NeoForge 21.1.267 | Dedicated servers started with the corresponding built JAR; ran the evolution command and exercised old-save XP, equipped and unequipped zombie spawns, ground pickup, and shield wear. |
| Alpha 0.2 save migration | Started a copied world under the original Alpha 0.2 JAR, saved and stopped, then loaded the same world in 1.0 without Fabric API. The zombie progress was level 2 and 60 XP before and after migration. |
| Singleplayer on Fabric | Loom development client launched a copied world on the integrated server; the chat returned level 2 and 62 XP from the legacy world. |
| Species progression and global memory | On Forge, sheep earned 20 XP while still level 0 on day one; on day two they reached level 1 and fled a sword. Other representative species remained at 0 XP. The result was retained after restart and returned from the Nether. |
| Smith and miner | On NeoForge, the miner harvested iron ore and wore its pickaxe. The smith consumed ore, fuel, iron and a stick, producing an iron sword. On Fabric, a smith consumed one iron ingot at an anvil and restored 62 durability to an iron sword. |
| Construction and settlements | On Fabric, a zombie paid for a bridge with carried cobblestone, broke a wooden obstacle after seeing the player, and left obsidian intact. The settlement built workstations and stored resources in its own barrel; the camp, stock and world settings survived restart. A player barrel remained untouched. |
| Chest upgrades | On Fabric, a zombie upgraded its sword by removing one item. The wall, lid obstruction, lock, mobGriefing and the looting command toggle prevented access. |
| Advanced mobs | On Fabric, a skeleton switched to a sword and back to a bow by distance. A marksman spent its two arrows and stopped firing. Advanced piglins spawned with gold armor and shields; a frontal block absorbed the hit and consumed five shield durability. A spider held under a dark ceiling for 30 ticks in a controlled setup. |
| Settlement raid | On Fabric, two zombies from behind a wall reached the position a scout had reported after the player left; the raiders started beyond the scout's direct reinforcement range. |
| Autonomous assault on Fabric | A scout reported the player. After the player withdrew, a miner and guard approached without being moved by commands. The guard blocked a ranged hit from the reported direction while the miner broke stone, then the miner crossed the breach. The pickaxe wore and adjacent obsidian remained intact. |
| Raid role continuity on Fabric | The same miner and guard followed the settlement report before being repositioned at the test wall. The guard then blocked while that miner breached stone. This setup verifies continuity of roles; the autonomous test separately verifies both roles at a wall. |
| Equipment observations on Fabric | No diamond or netherite swords spawned in 96 trials with level 4 and zero observations. After five diamond-sword and six netherite-sword encounters, both sword tiers spawned. |
| Coordinated breach | On all four dedicated loaders, a guard at more than five blocks from the player blocked a ranged hit and lost shield durability while a miner broke a stone block. The miner wore its pickaxe and the guard stopped shielding at range after the breach. |

Local logs are under the ignored .local directory. These checks cover controlled scenarios; they do not measure long-term balance.
