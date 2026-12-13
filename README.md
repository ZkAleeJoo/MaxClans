<div align="center">
  <h1>MaxClans - Official Wiki</h1>
  <p>
    <img src="https://img.shields.io/badge/version-1.0.0-blue" alt="Version">
    <img src="https://img.shields.io/badge/Java-21+-red" alt="Java">
    <img src="https://img.shields.io/badge/Minecraft-1.21--26.4-blue" alt="Minecraft target range">
    <img src="https://img.shields.io/badge/Adventure-MiniMessage-brightgreen" alt="MiniMessage">
    <img src="https://img.shields.io/badge/Languages-EN_|_ES-blue" alt="Languages">
  </p>
</div>

MaxClans by ZkAleeJoo targets Minecraft Java Edition 1.21 through 26.4. See the [tested server builds and limitations](AUDIT.md) before upgrading. A passing startup check covers only the operations listed there.

## Build and install

1. Build with Maven and JDK 21 using `mvn -B -ntp clean verify`. The project uses Java 21 bytecode. Check `mvn -version` if your IDE uses a different JDK.
2. Stop the server. Back up the plugin folder, SQL database, player data and inventories together. Test the upgrade on an isolated copy first. Keep the previous JAR and matching backups for rollback.
3. Copy `target/MaxClans-1.0.0.jar` to `plugins/`. Keep only one copy. Install compatible PlaceholderAPI and Vault plugins if needed. Vault also requires a registered economy provider. LuckPerms can manage Bukkit permissions without a dedicated hook.
4. Run Minecraft 1.21–1.21.11 with Java 21 and 26.x with Java 25. Use the JVM required by your specific server build. Wait for the MaxClans **Plugin Enabled!** message after the asynchronous database load. Check `/clan help`, `/clan`, permissions and persisted data.
5. Configure `plugins/MaxClans/`. Use `/clan reload` for menu, message and gameplay settings. Restart to change storage, drivers or plugin versions. Do not hot-unload plugins while players are using chests or banks.

## Table of Contents
1. [Features](#features)
2. [Commands & Permissions](#commands--permissions)
3. [Clan Flags & Privileges](#clan-flags--privileges)
4. [Clan KDR & Global Statistics](#clan-kdr--global-statistics)
5. [Leaderboard & Top Clans (/clan top)](#leaderboard--top-clans-clan-top)
6. [Placeholders](#placeholders)
7. [Color & Text Formatting Guide (MiniMessage & Legacy)](#color--text-formatting-guide-minimessage--legacy)
8. [Menus Guide](#menus-guide)
9. [Performance & Rate Limits Guide](#performance--rate-limits-guide)
10. [Database Configuration](#database-configuration)
11. [Upgrade and recovery](#upgrade-and-recovery)

---

## Features
MaxClans is designed to be a lightweight, highly customizable, and easy-to-use clan system for modern Minecraft servers.
- **Full GUI Support**: Create, manage, and view your clan through interactive inventory menus.
- **Text formatting** supports Adventure MiniMessage, HEX, gradients and legacy codes in trusted templates. Player-supplied clan decorations have restricted formatting. Interactive tags in clan chat are escaped.
- **Clan Roles**: Leader, Moderator, and Member roles with different permissions (invite, kick, promote, demote).
- **Clan KDR & Global Statistics**: Real-time database tracking for clan kills, deaths, kills against players from other non-allied clans, and ratio ($KDR = \frac{Kills}{Deaths}$).
- **Leaderboard & Top Clans (`/clan top`)**: Interactive paginated GUI and commands to rank top clans by KDR, Kills, or Member roster size.
- **Advanced Clan Flags & Privileges**: Interactive GUI menu for leaders and moderators to toggle 7 advanced clan flags: Friendly Fire, Open Join, Ally Damage, Member Invites, Visibility in List, Public Home, and Administrative Spy Chat.
- **Clan Chat & Spy**: Private communication channel for clan members (`/c <message>`) and administrative monitoring mode for staff (`/clan spy`).
- **PlaceholderAPI Integration**: Display clan stats, global top leaderboards, roles, and flag statuses anywhere (chat, scoreboard, tablist, holograms).
- **Multiple Databases**: Supports both SQLite (local) and MySQL (remote) storage with additive schema upgrades. Each database needs a single active MaxClans server.
- **Multilingual**: Built-in support for English and Spanish, fully customizable in `messages_en.yml` and `messages_es.yml`.
- **Folia** uses entity, global and asynchronous schedulers. Each shared clan chest allows one viewer at a time on Folia.
- **Progression** unlocks homes, alliances, shared chests and bank access according to the configured level perks.

---

## Commands & Permissions

> [!NOTE]
> All `/clan` commands can also be executed using the aliases `/mxc`, `/clans` or `/maxclans`.

### Player Commands
Basic commands accessible to all players by default (`maxclans.use` or individual `maxclans.command.*` permissions).

| Command | Aliases | Description | Permission | Default |
|---------|---------|-------------|------------|---------|
| `/clan` | `/mxc`, `/maxclans` | Opens the main GUI menu. | `maxclans.command.main` | `true` |
| `/clan help` | `/mxc help` | Displays the help message and wiki link. | `maxclans.command.help` | `true` |
| `/clan list` | `/mxc browse`, `/clan browse` | Opens the clan browser GUI to view all clans. | `maxclans.command.list` | `true` |
| `/clan info` | `/mxc info` | Displays your clan's info and roster in a menu. | `maxclans.command.info` | `true` |
| `/clan top [kdr\|kills\|members]` | `/mxc top`, `/clan leaderboard` | Opens the clan leaderboard GUI (or filters by category). | `maxclans.command.top` | `true` |
| `/clan create <name>` | `/mxc create <name>` | Creates a new clan (can also be done via GUI). | `maxclans.command.create` | `true` |
| `/clan request <clan>` | `/mxc join <clan>`, `/clan join` | Requests to join an existing clan. | `maxclans.command.request` | `true` |
| `/clan accept` | `/mxc accept` | Accepts a pending clan invitation. | `maxclans.command.accept` | `true` |
| `/clan deny` | `/mxc deny` | Denies a pending clan invitation. | `maxclans.command.deny` | `true` |
| `/clan leave` | `/mxc leave` | Leaves your current clan. | `maxclans.command.leave` | `true` |
| `/clan chat <msg>` | `/c <msg>`, `/cc <msg>`, `/clanchat` | Sends a message to the private clan chat. | `maxclans.command.chat` | `true` |
| `/clan level` | `perks`, `nivel`, `niveles`, `exp` | Level, XP and perks | `maxclans.command.level` | `true` |
| `/clan homes` | `listhomes`, `homelist` | List homes | `maxclans.command.homes` | `true` |
| `/clan home [name]` or `/clan home <ally> <name>` | `base` | Teleport subject to access, warmup and cooldown | `maxclans.command.home` | `true` |
| `/clan chest` | `baul`, `cbaul` | Shared storage | `maxclans.command.chest` | `true` |
| `/clan bank [balance\|deposit <amount>\|withdraw <amount>]` | `banco` | Withdrawals require moderator or leader | `maxclans.command.bank` | `true` |
| `/clan ally list` | `aliado`, `aliados` | List alliances | `maxclans.command.ally` | `true` |
| `/clan quests` | `quest`, `misiones`, `mision` | Existing quest view | `maxclans.command.quests` | `true` |

### Clan Management Commands
Commands available for Clan Leaders and Moderators.

| Command | Aliases | Description | Role Required | Permission | Default |
|---------|---------|-------------|---------------|------------|---------|
| `/clan sethome [name]` | `createsetpoint` | Set a home | Leader, Moderator | `maxclans.command.sethome` | `true` |
| `/clan delhome <name>` | `deletehome`, `rmhome` | Delete a home | Leader, Moderator | `maxclans.command.delhome` | `true` |
| `/clan ally <add\|accept\|deny\|remove> <clan>` | `aliado`, `aliados` | Manage alliances | Leader, Moderator | `maxclans.command.ally` | `true` |
| `/clan settings` | `/mxc settings` | Open clan settings | Leader, Moderator | `maxclans.command.settings` | `true` |
| `/clan flags` | `/mxc flags` | Opens the Clan Flags & Privileges GUI. | Leader, Moderator | `maxclans.command.flags` | `true` |
| `/clan flag <flag> [on\|off\|toggle]` | `/mxc flag ...` | Toggles or sets a clan flag via command. | Leader, Moderator | `maxclans.command.flags` | `true` |
| `/clan invite <player>` | `/mxc invite <player>` | Invites a player to your clan (Members can invite if `member_invites` is enabled). | Leader, Moderator, Member* | `maxclans.command.invite` | `true` |
| `/clan acceptrequest <player>` | `/mxc acceptjoin` | Accepts a player's request to join the clan. | Leader, Moderator | `maxclans.command.acceptrequest` | `true` |
| `/clan denyrequest <player>` | `/mxc denyjoin` | Denies a player's request to join the clan. | Leader, Moderator | `maxclans.command.denyrequest` | `true` |
| `/clan kick <player>` | `/mxc kick <player>` | Kicks a player from the clan. | Leader, Moderator | `maxclans.command.kick` | `true` |
| `/clan promote <player>` | `/mxc promote <player>` | Promotes a Member to Moderator. | Leader | `maxclans.command.promote` | `true` |
| `/clan demote <player>` | `/mxc demote <player>` | Demotes a Moderator to Member. | Leader | `maxclans.command.demote` | `true` |
| `/clan tag <tag>` | `/mxc tag <tag>`, `/clan settag` | Changes the clan tag (supports colors, hex & MiniMessage). | Leader | `maxclans.command.tag` | `true` |
| `/clan decor <name\|reset>` | `/clan displayname`, `/clan color` | Decorates clan name with colors/gradients or resets to default. | Leader | `maxclans.command.decor` | `true` |
| `/clan disband` | `/mxc disband` | Permanently deletes the clan. | Leader | `maxclans.command.disband` | `true` |

### Admin Commands
Commands and privileges reserved for server administrators.

| Command | Aliases | Description | Permission | Default |
|---------|---------|-------------|------------|---------|
| `/clan admin <addexp\|setlevel> <clan> <amount>`, `/clan admin resetexp <clan>` | `/clan a` | Manage XP and levels | `maxclans.admin` | `op` |
| `/clan spy [on\|off]` | `/mxc spy` | Toggles global clan chat spy monitoring for staff. | `maxclans.spy` / `maxclans.admin` | `op` |
| `/clan reload` | `/mxc reload`, `/maxclans reload` | Reloads all configuration files, messages, and menus. | `maxclans.command.reload` / `maxclans.admin` | `op` |
| *Update Notifications* | N/A | Receives in-game notifications when a new update is available. | `maxclans.admin` | `op` |

---

### Permissions Reference & Hierarchy

MaxClans uses a hierarchical permission structure compatible with all standard permission managers (**LuckPerms**, UltraPermissions, PermissionsEx, etc.).

```text
maxclans.admin (default: op)
├── maxclans.command.reload
├── maxclans.spy
├── maxclans.bypass.warmup
├── maxclans.bypass.cooldown
└── maxclans.use (default: true)
    ├── maxclans.command.main
    ├── maxclans.command.help
    ├── maxclans.command.list
    ├── maxclans.command.top
    ├── maxclans.command.info
    ├── maxclans.command.flags
    ├── maxclans.command.settings
    ├── maxclans.command.create
    ├── maxclans.command.request
    ├── maxclans.command.accept
    ├── maxclans.command.deny
    ├── maxclans.command.leave
    ├── maxclans.command.chat
    ├── maxclans.command.invite
    ├── maxclans.command.acceptrequest
    ├── maxclans.command.denyrequest
    ├── maxclans.command.kick
    ├── maxclans.command.promote
    ├── maxclans.command.demote
    ├── maxclans.command.tag
    ├── maxclans.command.decor
    ├── maxclans.command.home
    ├── maxclans.command.homes
    ├── maxclans.command.sethome
    ├── maxclans.command.delhome
    ├── maxclans.command.level
    ├── maxclans.command.chest
    ├── maxclans.command.bank
    ├── maxclans.command.ally
    ├── maxclans.command.quests
    └── maxclans.command.disband
```

#### Example LuckPerms Configurations:
* **Revoke clan creation for default players (e.g. VIP-only feature):**
  ```bash
  /lp group default permission set maxclans.command.create false
  /lp group vip permission set maxclans.command.create true
  ```
* **Disable clan chat on a specific world/server:**
  ```bash
  /lp group default permission set maxclans.command.chat false
  ```
* **Grant clan chat spy permission to moderators:**
  ```bash
  /lp group mod permission set maxclans.spy true
  ```
* **Grant full admin access:**
  ```bash
  /lp user <admin> permission set maxclans.admin true
  ```

---

## Clan Flags & Privileges

MaxClans features an advanced flag system allowing leaders and moderators to fine-tune combat, invitations, visibility, and privacy. Flags can be toggled through the interactive GUI (`/clan flags` or `/clan settings`) or via command (`/clan flag <flag> [on|off|toggle]`).

| Flag Key | Icon | Default | Who Can Toggle | Description |
|---|:---:|:---:|---|---|
| `friendly_fire` | ⚔️ | `false` | Leader, Moderator | Enables or disables PvP combat damage between members of the same clan. |
| `open_join` | 🔓 | `false` | Leader, Moderator | When enabled, players can join instantly without needing an invite or waiting for request approval (works via `/clan join <clan>` or clicking in `/clan list`). |
| `ally_damage` | 🛡️ | `false` | Leader, Moderator | Prevents or allows PvP combat damage against members of allied clans. If either clan has it disabled, damage is cancelled. |
| `member_invites`| 📢 | `false` | Leader, Moderator | Allows regular Members to invite new players (`/clan invite <player>`). If disabled, only Leaders and Moderators can invite. |
| `visible_in_list`| 👁️ | `true` | Leader, Moderator | Controls whether the clan appears in the public `/clan list` browser. Server admins and members of the clan can always see it. |
| `public_home` | 🏠 | `false` | Leader, Moderator | Allows or restricts allied clans from teleporting to your clan base. |
| `spy_chat` | 💬 | `false` | **Staff** | Administrative monitoring for players with `maxclans.spy` or `maxclans.admin`. |

---

## Clan KDR & Global Statistics

The plugin maintains clan PvP statistics independently of each player's vanilla statistics.

### Recorded Database Statistics
* **Clan Kills (`clan_kills`)**: Total kills made by clan members against clanless players or members of rival clans.
* **Clan Deaths (`clan_deaths`)**: Total deaths suffered by clan members at the hands of enemy players.
* **Rival Clan Kills (`rival_kills`)**: Counts kills against members of other non-allied clans.
* **Clan KDR (`KDR`)**: Real-time ratio calculated using:
  $$\text{KDR} = \frac{\text{Clan Kills}}{\text{Clan Deaths}}$$
  *(If deaths equal 0, the KDR equals the total kills. Formatted to two decimal places, e.g. `4.50`)*.

### PvP Combat & Anti-Exploit Rules
| Killer | Victim | Stat Effects |
|---|---|---|
| Member of Clan A | Clanless Player | Clan A `clan_kills + 1` |
| Member of Clan A | Member of non-allied Clan B | Clan A `clan_kills + 1`<br>Clan A `rival_kills + 1`<br>Clan B `clan_deaths + 1` |
| Clanless Player | Member of Clan A | Clan A `clan_deaths + 1` |
| Member of Clan A | Member of Clan A or an allied clan | No stats awarded |

---

## Leaderboard & Top Clans (`/clan top`)

Players and administrators can view rankings refreshed at most once per second for visible clans on the server using `/clan top` or by clicking the Top Clans icon in the main menu (`/clan`).

### Subcommands & Filters
* `/clan top`: Opens the interactive Top Clans GUI with the default filter (KDR).
* `/clan top kdr`: Opens the leaderboard sorted by highest KDR ratio.
* `/clan top kills`: Opens the leaderboard sorted by total clan kills.
* `/clan top members`: Opens the leaderboard sorted by member count.

### Interactive Leaderboard GUI Features
* **Live Sorting Buttons**: Toggle directly between Top KDR, Top Kills, and Top Members from within the menu with one click.
* **Dynamic Clan Heads**: Renders real-time player heads of top clan leaders.
* **Rank Badges**: Distinct visual badges for top clans (`#1 ✦` Gold, `#2 ✦` Silver, `#3 ✦` Bronze, `#4+` Gray).
* **Multi-Page Pagination**: Seamlessly browse through all server clans with Next and Previous buttons.

---

## Placeholders

MaxClans integrates with **PlaceholderAPI** and provides internal placeholders for menus and chat. Placeholders dynamically adapt according to `general.language` in `config.yml`, and can also be queried with an explicit language suffix (`_en`, `_es`) or prefix (`en_`, `es_`).

### PlaceholderAPI Expansion (`%maxclans_<placeholder>%`)
You can use these placeholders in plugins like TAB, EssentialsX Chat, DecentHolograms, or scoreboard plugins:

| Placeholder | Description | Example (EN) | Example (ES) |
|-------------|-------------|--------------|--------------|
| `%maxclans_name%` | Clan name (raw identifier) | `Vikings` | `Vikings` |
| `%maxclans_displayname%` | Decorated clan name with colors/gradients | `&#FF0055&lVikings` | `&#FF0055&lVikings` |
| `%maxclans_name_formatted%` | Alias of `%maxclans_displayname%` | `&#FF0055&lVikings` | `&#FF0055&lVikings` |
| `%maxclans_tag%` | Clan tag (with colors if styled) | `VIK` / `&cVIK` | `VIK` / `&cVIK` |
| `%maxclans_tag_raw%` | Raw clan tag stripped of all colors | `VIK` | `VIK` |
| `%maxclans_tag_formatted%` | Formatted colored tag with template brackets | `&#8727F5[VIK]` | `&#8727F5[VIK]` |
| `%maxclans_role%` | Localized role name | `Leader` / `Moderator` / `Member` | `Líder` / `Moderador` / `Miembro` |
| `%maxclans_role_raw%` | Raw role enum name | `LEADER` / `MODERATOR` / `MEMBER` | `LEADER` / `MODERATOR` / `MEMBER` |
| `%maxclans_role_formatted%` | Role badge with icon | `&#FFD700★ Leader` | `&#FFD700★ Líder` |
| `%maxclans_members_count%` | Total clan member count | `8` | `8` |
| `%maxclans_members_online%` | Number of currently online members | `3` | `3` |
| `%maxclans_leader%` | Username of the clan leader | `ZkAleeJoo` | `ZkAleeJoo` |
| `%maxclans_ff%` | Friendly Fire status | `ON` / `OFF` | `ON` / `OFF` |
| `%maxclans_ff_status%` | Friendly Fire formatted status | `&#00FF88✔ Enabled` | `&#00FF88✔ Activado` |
| `%maxclans_ff_badge%` | Friendly Fire badge | `&#00FF88&lENABLED` | `&#00FF88&lHABILITADO` |
| `%maxclans_flag_<flag>%` | Formatted status of a clan flag | `&#00FF88✔ Enabled` | `&#00FF88✔ Activado` |
| `%maxclans_flag_<flag>_badge%` | Formatted badge of a clan flag | `&#00FF88&lENABLED` | `&#00FF88&lHABILITADO` |
| `%maxclans_flag_<flag>_status%` | Formatted status of a clan flag | `&#00FF88✔ Enabled` | `&#00FF88✔ Activado` |
| `%maxclans_clan_kills%` | Total clan kills in PvP wars | `142` | `142` |
| `%maxclans_clan_deaths%` | Total clan deaths in PvP wars | `38` | `38` |
| `%maxclans_clan_kdr%` | Real-time Clan KDR ratio | `3.74` | `3.74` |
| `%maxclans_clan_rival_kills%` | Bajas contra miembros de clanes rivales | `95` | `95` |
| `%maxclans_created%` | Clan founding date | `29/08/2026` | `29/08/2026` |

### Global Top & Leaderboard Placeholders
Easily create Holograms, Scoreboards, and Tablists displaying the server's top-ranking clans!
Format: `%maxclans_top_<type>_<rank>_<property>%`

* **Available Types (`<type>`)**:
  * `kdr` — Ranked by highest Kill/Death ratio
  * `kills` — Ranked by total clan kills
  * `members` — Ranked by member roster size
* **Available Ranks (`<rank>`)**:
  * `1`, `2`, `3`, `4`, `5` ... any integer rank.
* **Available Properties (`<property>`)**:
  * `name` — Clan name (e.g. `Vikings`)
  * `tag` — 3-letter tag (e.g. `VIK`)
  * `tag_formatted` — Formatted tag with brackets
  * `leader` — Username of the clan leader
  * `val` / `value` — Value according to the sort type (`KDR` formatted for kdr, count for kills/members)
  * `kdr` — Explicit KDR ratio (`3.50`)
  * `kills` — Total clan kills
  * `deaths` — Total clan deaths
  * `rival_kills` — Kills against rival clans
  * `members` — Total clan members

#### Top Placeholders Examples:
| Placeholder | Description | Example Output |
|---|---|---|
| `%maxclans_top_kdr_1_name%` | Clan name of #1 KDR clan | `Vikings` |
| `%maxclans_top_kdr_1_val%` | KDR value of #1 KDR clan | `5.20` |
| `%maxclans_top_kdr_1_leader%` | Leader of #1 KDR clan | `ZkAleeJoo` |
| `%maxclans_top_kills_1_name%` | Clan name of #1 Most Kills | `Spartans` |
| `%maxclans_top_kills_1_val%` | Total kills of #1 clan | `1250` |
| `%maxclans_top_members_1_name%` | Name of largest clan | `Empire` |
| `%maxclans_top_members_1_val%` | Member count of largest clan | `32` |

### Multi-Language Explicit Placeholders
If your network supports multiple languages at once, you can explicitly request the output language directly:
* `%maxclans_role_formatted_en%` ➔ `★ Leader`
* `%maxclans_role_formatted_es%` ➔ `★ Líder`
* `%maxclans_role_en%` ➔ `Leader`
* `%maxclans_role_es%` ➔ `Líder`
* `%maxclans_ff_badge_en%` ➔ `ENABLED`
* `%maxclans_ff_badge_es%` ➔ `HABILITADO`
* `%maxclans_ff_status_en%` ➔ `✔ Enabled`
* `%maxclans_ff_status_es%` ➔ `✔ Activado`
* `%maxclans_flag_open_join_en%` ➔ `✔ Enabled`
* `%maxclans_flag_open_join_es%` ➔ `✔ Activado`

---

## Color & Text Formatting Guide (MiniMessage & Legacy)

MaxClans uses [Adventure MiniMessage](https://docs.papermc.io/adventure/minimessage/) and a legacy formatting converter for trusted templates. You can combine gradients, named colors, HEX and legacy codes. User chat escapes MiniMessage tags. Clan tags and display names permit restricted styling.

---

### Gradients & Rainbows
Smooth transitions between two or more hexadecimal colors or standard Minecraft color names:

| Format | Syntax Example | Description |
|---|---|---|
| **Two-Color Gradient** | `<gradient:#2F6AFA:#00E5FF>MaxClans</gradient>` | Smooth linear fade between two hex colors. |
| **Multi-Stop Gradient** | `<gradient:#FF007A:#7928CA:#00DFD8>Top Clan</gradient>` | Linear interpolation across three or more colors. |
| **Phased Gradient** | `<gradient:red:blue:0.5>Dynamic Title</gradient>` | Moves the color gradient phase forward (between -1.0 and 1.0). |
| **Standard Rainbow** | `<rainbow>MaxClans</rainbow>` | Full spectrum rainbow cycle. |
| **Inverted / Phased Rainbow** | `<rainbow:!>Reversed</rainbow>` or `<rainbow:5>Offset</rainbow>` | Inverts color direction or shifts initial phase. |

---

### Hex & Named Colors
You can use any modern Adventure color tag, standard Spigot hex, or legacy color codes:

| Style | Syntax | Example |
|---|---|---|
| **MiniMessage Hex** | `<#RRGGBB>Text</#RRGGBB>` or `<#RRGGBB>Text` | `<#00E5FF>Cyan Clan Name` |
| **MiniMessage Tagged** | `<color:#RRGGBB>Text</color>` | `<color:#FFAA00>Gold Clan Tag</color>` |
| **MiniMessage Named** | `<color_name>Text</color_name>` | `<gold>Gold</gold>`, `<yellow>Yellow</yellow>`, `<green>Green</green>` |
| **Spigot Hex** | `&#RRGGBBText` | `&#00E5FFCyan Clan Name` |
| **Legacy Hex (Bungee)**| `&x&r&r&g&g&b&bText` | `&x&0&0&E&5&F&FCyan Clan Name` |
| **Classic Codes** | `&0`–`&9`, `&a`–`&f` | `&aGreen &6Gold &cRed` |

> [!TIP]
> Standard supported Adventure color names include: `black`, `dark_blue`, `dark_green`, `dark_aqua`, `dark_red`, `dark_purple`, `gold`, `gray`, `dark_gray`, `blue`, `green`, `aqua`, `red`, `light_purple`, `yellow`, and `white`.

---

### Text Styles & Decorations
Decorations can be applied using MiniMessage tags or standard legacy style codes:

| Decoration | MiniMessage Tags | Legacy Code |
|---|---|---|
| **Bold** | `<b>Text</b>` or `<bold>Text</bold>` | `&l` |
| **Italic** | `<i>Text</i>` or `<italic>Text</italic>` | `&o` |
| **Underlined** | `<u>Text</u>` or `<underlined>Text</underlined>` | `&n` |
| **Strikethrough**| `<s>Text</s>` or `<strikethrough>Text</strikethrough>` | `&m` |
| **Obfuscated** | `<obf>Text</obf>` or `<obfuscated>Text</obfuscated>` | `&k` |
| **Reset** | `<reset>` | `&r` |

> [!NOTE]
> Test name and lore styling with your server version and resource pack. Legacy inventory metadata can render italics differently from chat components.

---

### Interactive Click & Hover Events (Trusted Messages)
Use clickable actions and hover tooltips in trusted message templates.

* **Execute Command on Click**:
  ```yaml
  "<click:run_command:/clan accept><green>[ACCEPT]</green></click>"
  ```
* **Suggest Command into Player's Chat Bar**:
  ```yaml
  "<click:suggest_command:/clan invite ><yellow>[INVITE]</yellow></click>"
  ```
* **Open External URL**:
  ```yaml
  "<click:open_url:https://discord.gg/yourserver><aqua>[DISCORD]</aqua></click>"
  ```
* **Hover Tooltip**:
  ```yaml
  "<hover:show_text:'<gray>Click to view stats'><gold>%clan_name%</gold></hover>"
  ```
* **Combined Click + Hover Button**:
  ```yaml
  "<click:run_command:/clan accept><hover:show_text:'<green>Click to accept the invitation!'>&a&l[ACCEPT]</hover></click>"
  ```

---

### Pixel-Perfect Chat Centering (`<center>`)
MaxClans features a built-in text centering system that works seamlessly with MiniMessage!

When you prefix a line with `<center>` (or wrap it in `<center>...</center>`), the plugin calculates the pixel width of every character according to Minecraft's vanilla font glyph metrics:
- All MiniMessage tags (`<gradient:...>`, `</gradient>`, `<hover:...>`, etc.), Hex codes, and legacy color codes are cleanly ignored during measurement.
- Bold formatting (`<b>` or `&l`) is automatically taken into account (each character is 1 pixel wider).
- The text is padded with spaces to center it in the default Minecraft chat window (320 pixels wide).

**Example in `messages_en.yml`:**
```yaml
clan_invite_received:
  - "&8━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
  - "<center><gradient:#2F6AFA:#00E5FF><b>CLAN INVITATION</b></gradient></center>"
  - "<center>&7You have been invited to join <gold>%clan%</gold> by <yellow>%inviter%</yellow></center>"
  - ""
  - "<center><click:run_command:/clan accept><hover:show_text:'&aClick to join %clan%'>&a&l[ACCEPT]</hover></click>     <click:run_command:/clan deny><hover:show_text:'&cClick to reject'>&c&l[DENY]</hover></click></center>"
  - "&8━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
```

---

### Dual-Engine & Hybrid Syntax
You do not need to rewrite your existing configuration files. MaxClans transparently converts legacy `&` codes into the Adventure component tree while leaving native MiniMessage tags intact:

```yaml
# Mixing legacy codes, MiniMessage gradients, and placeholders in menus.yml:
title: "&8» <gradient:#2F6AFA:#00E5FF>Clan Members</gradient> &7(Page {PAGE})"

# Using gradients in item names:
name: "<gradient:#FFD700:#FFA500><b>★ Clan Leader:</b></gradient> &f%clan_leader%"
```

---

## Menus Guide

MaxClans features a fully customizable, animated GUI system in `menus.yml` with support for MiniMessage, HEX gradients, custom sound effects, multi-slot decorative frames, custom Base64 heads, and dynamic member rendering.

### Modifying `menus.yml`
Each menu supports configurable sizes, opening sounds, background fillers, and item definitions.

#### Item Configuration Example:
```yaml
      'btn_clan_info':
        slot: 22                             # Single slot (0 to size-1)
        material: PLAYER_HEAD                # Item Material
        owner: "%player%"                    # Dynamic player skull (see Player Heads guide below)
        name: "<gradient:#00E5FF:#0070F3><b>🛡 Tu Clan:</b></gradient> <white>%clan_name%</white>" # Supports MiniMessage, HEX & Legacy
        lore:
          - "&#718096━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
          - "&#718096▪ &#A0AEC0Líder: <gold>%clan_leader%</gold>"
          - "&#718096▪ &#A0AEC0Tu Rango: %clan_role%"
          - "&#718096▪ &#A0AEC0Miembros: <green>%clan_members_online%</green>&#718096/<white>%clan_members%</white>"
          - "&#718096▪ &#A0AEC0PvP Aliado: %clan_ff%"
          - "&#718096━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
          - "<gradient:#00E5FF:#2F6AFA>▶ Clic para abrir el panel</gradient>"
        glow: true                           # Glowing enchantment effect
        sound: "UI_BUTTON_CLICK"             # Sound played when clicked
        sound_volume: 1.0                    # Sound volume (default 1.0)
        sound_pitch: 1.2                     # Sound pitch (default 1.0)
        action: "open:info"                  # Click action
```

### Configuring Player Heads (`PLAYER_HEAD`)
You have three flexible ways to display player heads:

1. **Viewing Player's Head (Automatic):**
   Simply set `material: PLAYER_HEAD` and omit the `base64` line. The plugin will automatically render the skin of the player viewing the menu:
   ```yaml
   material: PLAYER_HEAD
   ```
2. **Explicit Owner with Placeholders:**
   Use the `owner:` key with placeholders or usernames:
   * `owner: "%player%"` — The viewing player's skin.
   * `owner: "%clan_leader%"` — The clan leader's skin.
   * `owner: "Notch"` — Specific player name.
   ```yaml
   material: PLAYER_HEAD
   owner: "%player%"
   ```
3. **Custom Base64 Skull Texture:**
   Provide a custom Base64 skin value:
   ```yaml
   material: PLAYER_HEAD
   base64: "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvM2VkMWFiYTczZjYzOWY0YmM0MmJkNDgxOTZjNzE1MTk3YmUyNzEyYzNiOTYyYzk3ZWJmOWU5ZWQ4ZWZhMDI1In19fQ=="
   ```

---

### Sound Effects Configuration
You can assign sounds to both menu openings and individual item clicks:

* **Menu Opening Sound:**
  ```yaml
  main:
    title: "&#8727F5&lMaxClans"
    size: 45
    open_sound: "BLOCK_CHEST_OPEN"
    open_sound_volume: 0.8
    open_sound_pitch: 1.1
  ```
* **Item Click Sound:**
  ```yaml
  sound: "UI_BUTTON_CLICK"
  sound_volume: 1.0
  sound_pitch: 1.5
  ```

---

### Multi-Slot Borders & Frames
You can define multiple slots for decorative glass panes or borders using a list or range string:
```yaml
      'border_purple':
        slots: [0, 1, 7, 8, 9, 17, 27, 35, 36, 37, 43, 44]
        material: PURPLE_STAINED_GLASS_PANE
        name: " "
```

---

### Dynamic Clan Members Roster
In the `members` menu, you can enable `dynamic_members: true`. The plugin will automatically populate the specified slots with real player heads of all clan members, sorted by role (Leader ➔ Mod ➔ Member) with online status badges:
```yaml
  members:
    title: "&#8727F5&l%clan_name% &#718096» &#FFD700&lMiembros"
    size: 45
    dynamic_members: true
    member_slots: [10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34]
```

---

### Available Menu Actions
When a player clicks an item in the GUI, you can assign it an action:

| Action | Description |
|--------|-------------|
| `open:<menu_id>` | Opens another menu (e.g., `open:create`, `open:info`, `open:members`, `open:top`, `open:settings`, `open:flags`). |
| `action:top_sort:<type>` | Changes top leaderboard sorting category (`kdr`, `kills`, `members`). |
| `action:cycle_top_sort` | Cycles to the next top leaderboard sorting category. |
| `action:top_page_prev` | Navigates to the previous page in the Top Clans GUI. |
| `action:top_page_next` | Navigates to the next page in the Top Clans GUI. |
| `action:create_clan` | Prompts the player to type their clan name in chat to create it. |
| `action:toggle_ff` | Toggles the clan's Friendly Fire (Leader & Moderator). |
| `action:toggle_flag:<flag>` | Toggles a specific clan flag (Leader & Moderator, or Admin for `spy_chat`). |
| `action:disband` | Opens the disband confirmation menu (Leader only). |
| `action:confirm_disband` | Permanently deletes the clan (Leader only). |
| `action:leave` | Leaves the player's current clan. |
| `command:<command>` | Executes a command as the player (e.g., `command:clan help`). |
| `console_command:<cmd>` | Dispatches a trusted console template. Keep command names literal. Placeholders must resolve to a single safe argument. |
| `close` | Closes the open inventory. |

---

### Menu General Settings
Each menu in `menus.yml` can be configured with:
* `title`: Display title of the GUI (supports MiniMessage tags, HEX gradients, legacy colors, and placeholders).
* `size`: Inventory size (9, 18, 27, 36, 45, 54).
* `open_sound`: Sound played when the menu opens (e.g. `BLOCK_CHEST_OPEN` or `none`).
* `filler`: Background glass pane material (e.g. `BLACK_STAINED_GLASS_PANE` or `none`).
* `update_interval`: Frequency in server ticks to auto-refresh the menu while open (e.g., `60` for every 3 seconds). Set to `0` to disable auto-refresh.

---

### Menu Placeholders
Inside `menus.yml`, you can use these dynamic placeholders in item names, lore, and titles:

| Placeholder | Description | Example Output |
|-------------|-------------|----------------|
| `%player%` | The viewing player's name | `ZkAleeJoo` |
| `%clan_name%` | The clan's name | `Vikings` |
| `%clan_tag%` | The 3-letter clan tag | `VIK` |
| `%clan_members%` | Total clan member count | `8` |
| `%clan_members_online%` | Online member count | `3` |
| `%clan_leader%` | Clan leader's username | `ZkAleeJoo` |
| `%clan_role%` | Formatted role badge with icon | `&#FFD700★ Líder` |
| `%clan_ff%` | Friendly fire status | `&#00FF88✔ Activado` / `&#FF3366✖ Desactivado` |
| `%clan_ff_badge%` | Friendly fire badge | `HABILITADO` / `DESHABILITADO` |
| `%clan_flag_<flag>%` | Formatted clan flag status | `&#00FF88✔ Activado` / `&#FF3366✖ Desactivado` |
| `%clan_flag_<flag>_badge%` | Formatted clan flag badge | `HABILITADO` / `DESHABILITADO` |
| `%clan_kills%` | Total clan kills in PvP | `142` |
| `%clan_deaths%` | Total clan deaths in PvP | `38` |
| `%clan_kdr%` | Clan kill/death ratio | `3.74` |
| `%clan_rival_kills%` | Kills against rival clan members | `95` |
| `%top_sort_mode%` | Current leaderboard sort mode | `KDR (Ratio)` |
| `%clan_created%` | Clan creation date | `29/08/2026` |

*(Note: Also supports any installed PlaceholderAPI placeholders automatically!)*

---

## Performance & Rate Limits Guide

- Inventory refreshes are scoped to the open viewer. Set `update_interval` to 0 to disable periodic updates. Avoid frequent redraws of large rosters.
- Player statistics are cached for 30 seconds. Offline reads run asynchronously and may initially return zero. Player profiles and textures depend on the server's profile service. Use valid Minecraft texture URLs inside Base64 head data.
- Keep slots in the configured inventory. Use integer `custom_model_data` with a matching resource pack. Modern item components represent this legacy value as one float. This plugin does not convert packs or define new item models.
- On Folia, verify that every installed integration and economy provider supports regional execution. On Spigot, teleports use Bukkit's synchronous API and may load chunks.

## Database Configuration

The default SQLite database is `plugins/MaxClans/clans.db`. Stop the server before copying SQLite data, including any WAL or SHM sidecars. Use an existing empty schema and a dedicated account for a new MySQL installation. The server supplies JDBC drivers.

```yaml
database:
  type: 'mysql'
  host: 'db.example.org'
  port: 3306
  name: 'maxclans'
  ssl-mode: 'VERIFY_IDENTITY'
  username: 'maxclans'
  password: '' # Provide locally and keep the file private
```

Use a trusted CA and matching hostname for verified TLS. The compatibility default is `PREFERRED`, which permits unencrypted fallback. The account needs DML, table creation and column upgrade permissions. SQL runs in an ordered queue. Normal shutdown drains pending writes. Interrupted writes can still be lost on process or disk failure. A connection or migration failure does not switch databases.

## Upgrade and recovery

- One server owns the live clan state per database. Changing the database setting does not copy data. An in-place upgrade adds missing columns and a transfer journal and can widen MySQL storage columns. Make a consistent backup first.
- Existing menus keep custom sections. Missing menus and missing configuration defaults can be added. Invalid YAML aborts a reload. Preserve custom translations when comparing bundled files.
- Paper-family chests use the versioned native item format. Spigot writes Bukkit YAML and cannot decode native Paper NBT items. Empty chests on the original platform before switching to Spigot. Do not downgrade saved item data. Unreadable chests remain closed for recovery.
- Bank payments require Vault and an enabled provider. Enter a positive decimal up to 1,000,000,000 with at most two fractional digits. A pending entry in `clan_bank_transfers` blocks new payments and disbanding for that clan. Stop the server, back up both systems and compare the transaction ID, account, time, direction and amount with the provider ledger. A successful deposit increases the clan balance, a successful withdrawal reduces it. Only after confirming the outcome should a database administrator reconcile the balance and remove the matching pending entry together in one transaction. Never retry an ambiguous payment automatically.
- For rollback restore the previous plugin, configuration, player data and matching database backup together. Account for any external economy transactions after that snapshot.

See [AUDIT.md](AUDIT.md) for reproducible checks, build numbers, known limits and the changelog.
