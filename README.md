# 🎣 FishingButBetter

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-Paper%201.21%2B-blue?style=for-the-badge&logo=minecraft" alt="Minecraft Version" />
  <img src="https://img.shields.io/badge/Java-25%2B-orange?style=for-the-badge&logo=openjdk" alt="Java Version" />
  <img src="https://img.shields.io/badge/Version-2.1.0-brightgreen?style=for-the-badge" alt="Plugin Version" />
  <img src="https://img.shields.io/badge/PlaceholderAPI-Supported-purple?style=for-the-badge" alt="PAPI Supported" />
</p>

An advanced, RPG-style fishing overhaul plugin for modern **Paper** Minecraft servers. **FishingButBetter** transforms mundane vanilla fishing into an addictive progression system packed with custom fishing rods, craftable baits, tiered sea creature battles, interactive GUIs, dynamic boss health bars, and milestone rewards.

---

## 🌟 Key Features

* 📈 **20-Level Progression System:** Earn Fishing XP with every cast. Unlock custom rods, deadlier creatures, combat scaling bonuses, and milestone console commands.
* 🎣 **6 Tiered Custom Fishing Rods:** Specialized fishing rods equipped with unique stats—Double Catch chance, Creature Encounter rate, and Hook Speed bite reductions.
* 🪱 **Custom Bait System:** Craft specialized baits and hold them in your off-hand for rapid bite times, encounter boosts, and massive XP multipliers.
* ⚔️ **Hostile Sea Creature Encounters:** Instead of standard fish, hook tiered monsters that surface right at your location. Defeat them for exclusive materials and rare bonus drops!
* 👾 **Dynamic Boss Bars:** High-tier sea creatures and mythical bosses feature live health tracking boss bars visible to you and nearby players.
* 🔨 **Pure Survival Crafting:** All rods and baits can be crafted using drops obtained from slaying sea creatures—no administrative intervention needed.
* 🖥️ **Interactive Menus & Guides:** Built-in multi-page chest GUIs (`/fishing`) featuring level progress trees, compendiums, and top fisher leaderboards.
* ⚡ **High-Performance Architecture:** Non-blocking asynchronous data saving, persistent entity tagging via Paper's `PersistentDataContainer`, and zero lag spikes.
* 🔌 **PlaceholderAPI Integration:** Seamlessly integrate level, XP, and leaderboard statistics into your scoreboards, chat, and tab lists.

---

## 🎮 How to Play (Beginner's Guide)

### 1. Cast Your Rod
Cast your rod into any body of water. Each successful catch grants **Fishing XP** and layers on top of standard vanilla fishing loot.

### 2. Level Up & Grow Stronger
As your fishing level increases:
- **Damage Dealt:** Deal **+2% bonus damage** against sea creatures per fishing level.
- **Damage Taken:** Incoming damage from sea creatures is reduced by **1% per level** (capped at 40%).
- **New Encounters:** Higher-tier sea creatures and bosses awaken as you level up.

### 3. Equip Baits
Hold custom bait in your **Off-Hand** while fishing. One bait is consumed per catch, providing significant speed, creature chance, and XP bonuses.

### 4. Battle Sea Creatures
When hooked, sea creatures surface and target the summoner:
- **Engage Quickly:** Creatures will escape into the depths after **60 seconds** if ignored!
- **Summoner Bonus:** Slaying a creature you hooked grants **+25% bonus XP**. If a friend helps you kill it, you still receive a 25% consolation XP reward.

---

## 🛠️ Custom Fishing Rods & Crafting

Every rod possesses three unique attributes:
* **Double Catch:** Probability to duplicate caught fish/loot or hook an extra sea creature.
* **Creature Chance:** Additional chance to hook a battle creature instead of plain fish.
* **Fishing Speed:** Percentage reduction in bite wait times.

| Rod | Min Level | Bonuses (Double / Creature / Speed) | Crafting Recipe (3x3 Crafting Table) |
|---|---|---|---|
| **Tide Rod** | Lv 1 | `+5%` Double Catch<br>`+5%` Creature Chance<br>`+5%` Speed | `[   ,   , Prismarine ]`<br>`[   , Fishing Rod, Prismarine ]`<br>`[ Blue Candle,   ,   ]` |
| **Coral Rod** | Lv 3 | `+10%` Double Catch<br>`+10%` Creature Chance<br>`+10%` Speed | `[   ,   , Brain Coral ]`<br>`[   , Fishing Rod, Brain Coral ]`<br>`[ Blue Candle,   ,   ]` |
| **Sea Hunter Rod** | Lv 6 | `+15%` Double Catch<br>`+15%` Creature Chance<br>`+15%` Speed | `[   ,   , Iron Ingot ]`<br>`[   , Fishing Rod, Iron Ingot ]`<br>`[ Yellow Candle,   ,   ]` |
| **Advanced Sea Hunter Rod** | Lv 10 | `+25%` Double Catch<br>`+20%` Creature Chance<br>`+20%` Speed | `[   ,   , Diamond ]`<br>`[   , Fishing Rod, Diamond ]`<br>`[ Yellow Candle,   ,   ]` |
| **Abyssal Rod** | Lv 12 | `+35%` Double Catch<br>`+30%` Creature Chance<br>`+25%` Speed | `[   ,   , Netherite Ingot ]`<br>`[   , Fishing Rod, Netherite Ingot ]`<br>`[ Orange Candle,   ,   ]` |
| **Legendary Acid Rod** | Lv 16 | `+50%` Double Catch<br>`+40%` Creature Chance<br>`+30%` Speed | `[   ,   , Nether Star ]`<br>`[   , Fishing Rod, Nether Star ]`<br>`[ Orange Candle,   ,   ]` |

---

## 🪱 Craftable Baits

Hold any bait in your **Off-Hand** while fishing to activate its bonuses:

| Bait | Material | Effect | Crafting Recipe (Yields 4x) |
|---|---|---|---|
| **Worm Bait** | `ROTTEN_FLESH` | `+15%` Speed, `+5%` Creature, `+10%` XP | Rotten Flesh + Dirt |
| **Squid Bait** | `INK_SAC` | `+25%` Speed, `+10%` Creature, `+25%` XP | Blue Candle + Ink Sac |
| **Leviathan Lure** | `GLOW_INK_SAC` | `+35%` Speed, `+20%` Creature, `+50%` XP | 2x Yellow Candle + Glow Ink Sac |
| **Abyssal Chum** | `MAGMA_CREAM` | `+50%` Speed, `+35%` Creature, `+100%` XP | 2x Orange Candle + Magma Cream |

---

## 🦑 Sea Creatures Compendium

| Creature | Tier | Unlocks At | Health | Base Drop | Rare Bonus Drop |
|---|---|---|---|---|---|
| **Sea Squid** | Tier 1 (Common) | Level 1 | 80 HP | 2–6x Blue Candle | — |
| **Drowned Angler** | Tier 1 (Common) | Level 1 | 70 HP | 1–3x Prismarine Shard | — |
| **Reef Guardian** | Tier 2 (Rare) | Level 5 | 220 HP | 1–3x Prismarine Crystals | — |
| **Acid Leviathan** | Tier 2 (Rare) | Level 9 | 500 HP | 1–3x Yellow Candle | — |
| **Abyssal Hydra** | Tier 3 (Legendary Boss) | Level 18 | 2,500 HP | 1–2x Orange Candle | Mending Enchanted Book (15%) |

---

## 📜 Commands & Permissions

### Player Commands
| Command | Permission | Description |
|---|---|---|
| `/fishing` or `/fishing menu` | `fishingbutbetter.command` | Opens the main Fishing GUI dashboard |
| `/fishing level` | `fishingbutbetter.command` | View your fishing level progress tree |
| `/fishing top` | `fishingbutbetter.command` | View the top 10 fishing leaderboard |
| `/fishing creatures` | `fishingbutbetter.command` | Browse the Sea Creature Compendium guide |
| `/fishing help` | `fishingbutbetter.command` | Displays plugin command help |

### Admin Commands
| Command | Permission | Description |
|---|---|---|
| `/fishing giverod <rod> [player]` | `fishingbutbetter.admin` | Gives a custom fishing rod |
| `/fishing givebait <bait> [player] [amount]` | `fishingbutbetter.admin` | Gives custom bait items |
| `/fishing givedrop <creature> [player]` | `fishingbutbetter.admin` | Gives creature drop items |
| `/fishing spawncreature <creature> [player]`| `fishingbutbetter.admin` | Summons a sea creature at target player |
| `/fishing setlevel <player> <level>` | `fishingbutbetter.admin` | Sets player's fishing level |
| `/fishing addlevel <player> <amount>` | `fishingbutbetter.admin` | Adds levels to a player |
| `/fishing removelevel <player> <amount>` | `fishingbutbetter.admin` | Removes levels from a player |
| `/fishing addxp <player> <amount>` | `fishingbutbetter.admin` | Gives fishing XP to a player |
| `/fishing removexp <player> <amount>` | `fishingbutbetter.admin` | Deducts fishing XP from a player |
| `/fishing reload` | `fishingbutbetter.admin` | Reloads all configuration files and recipes |

---

## 🧩 PlaceholderAPI Placeholders

If [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) is installed on your server, the following placeholders are available:

* `%fishingbutbetter_level%` — Current fishing level (e.g. `12`)
* `%fishingbutbetter_xp%` — Current total fishing XP (e.g. `8500`)
* `%fishingbutbetter_xp_formatted%` — Color-coded and formatted XP (e.g. `8.5K`)
* `%fishingbutbetter_xp_next%` — XP needed to reach next level
* `%fishingbutbetter_rank%` — Current rank title (e.g. `Master Fisher`)
* `%fishingbutbetter_max_level%` — Maximum level configured in `levels.yml`
* `%fishingbutbetter_top_name_<1-10>%` — Name of player at leaderboard position
* `%fishingbutbetter_top_level_<1-10>%` — Level of player at leaderboard position
* `%fishingbutbetter_top_xp_<1-10>%` — Total XP of player at leaderboard position

---

## 📂 Configuration Files

All features are fully configurable:
* `config.yml`: Global settings (base encounter chance, auto-save interval, bossbar toggle).
* `rods.yml`: Custom rod stats, display names, enchants, and crafting shapes.
* `baits.yml`: Custom bait types, bonuses, and recipe ingredients.
* `seacreatures.yml`: Sea creature mob types, stats, equipment, particle effects, and drops.
* `levels.yml`: Required XP per level, milestone broadcast messages, and console reward commands.
* `fishing-gui.yml`: Aesthetics, border panes, and icons for inventory GUIs.

---

## 🚀 Installation

1. Download or compile `FishingButBetter-2.1.0.jar`.
2. Place the jar file inside your server's `plugins/` directory.
3. (Optional) Install [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) for placeholder support.
4. Restart your server.
5. Enjoy enhanced fishing!
