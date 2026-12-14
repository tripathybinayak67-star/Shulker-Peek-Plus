# ShulkerPeek+

**ShulkerPeek+** is a Fabric client & optional server-sync mod for **Minecraft 26.4** (compatible with 26.1–26.4) that renders an interactive, high-information tooltip grid whenever you hover over a **Shulker Box**, **Bundle**, **Ender Chest**, or container item in any inventory—plus **24 built-in storage and survival utilities** designed for fast looting, organizing, and building.

---

## Core Preview Engine

- **Interactive Container Grid**: Hover over Shulker Boxes, Bundles, Ender Chests, Chests, Barrels, Furnaces, Hoppers, Dispensers, Droppers, Crafters, Lecterns, and modded containers to inspect contents without placing them down.
- **Compact & Full Grid Modes**: Hold `Shift` for a compact merged preview or `Alt + Shift` for the exact slot-for-slot layout.
- **Locked Tooltip Inspection**: Hold `Ctrl` to freeze the preview window in place and hover individual items inside to view full enchantments, lore, durability, and attributes.
- **Ender Chest Sync & Vanilla Caching**: Syncs Ender Chest contents in real time when installed on a Fabric server, and automatically caches your Ender Chest client-side on vanilla servers whenever you open one.

---

## 24 Power Utilities in ShulkerPeek+

### Visual Overlays & Diagnostics
1. **Nested Container X-Ray** — Recursively inspects Shulker Boxes inside Bundles or Ender Chests and displays a nesting depth badge (`[2x]`, `[3x]`) plus nested item totals.
2. **Live Capacity & Fill-Percentage Bar** — Renders a color-graded occupancy bar (`green → amber → red`) along the bottom of every preview grid (`18/27 (67%)`).
3. **Enchantment Pip & Summary Counter** — Marks enchanted items inside the grid with a purple corner pip and counts total enchanted items in the tooltip header.
4. **Durability Alert & Low-Health Pulse** — Flashes a red warning outline around any tool, weapon, or armor piece at or below 15% durability (configurable) and reports the lowest durability percentage.
5. **Smart Category Color-Coding** — Subtle corner ticks classify every slot at a glance: Combat (red), Tools (cyan), Food (green), Redstone (crimson), Potions (purple), Valuables (gold), and Blocks (slate).
6. **Potion & Tipped Arrow Indicator** — Flags potion, splash, lingering, and tipped arrow slots directly on the grid and indexes their effect names for search.
7. **Duplicate & Mergeable Stack Detector** — Detects partial stacks of identical items occupying multiple slots, marks them with a cyan dot, and reports how many slots can be freed.
8. **Zero-Hover Inventory Slot Badges** — Draws a 2px mini fill bar directly on Shulker Box and Bundle icons in your inventory, a hollow indicator dot on empty boxes, and a gold outline on active search matches.

### Interactive Inventory Tools
9. **Live Inventory Container Search (`Ctrl + F`)** — Opens a compact search bar at the top of any inventory screen. Matching Shulker Boxes, Bundles, and Ender Chests glow gold in your inventory, and matching slots pulse inside their preview. Matches item names, IDs, enchantments, potion effects, and nested items.
10. **Pin-to-HUD Floating Preview (`P`)** — Pins up to 3 hovered container previews to the right side of your HUD so you can keep tracking building materials or raid supplies while walking around. Press `Shift + P` to clear.
11. **Side-by-Side Container Diff (`C`)** — Marks the hovered container as a reference; hovering any other container displays exact `+added / -removed` type counts and net item delta.
12. **Live Preview Quick-Sort (`Tab`)** — Cycles preview display order between *Native*, *Count (Desc)*, *A–Z*, *Category*, and *Rarity/Enchanted First* without modifying the actual container.
13. **Hover-Scroll Pagination (Mouse Wheel)** — Smoothly scrolls through oversized containers that exceed the configured maximum visible rows.
14. **One-Keystroke Clipboard Manifest (`Ctrl + Shift + C`)** — Copies a clean Markdown inventory report (occupancy, rarity tier, item counts, enchantments, durability %) straight to your clipboard for Discord or trading.

### Smart Calculators & Tracking
15. **Total Resource & Block Equivalents** — Computes total item count, stack equivalents (`12.5 stacks`), and condensed block equivalents for Diamond, Iron, Gold, Emerald, Netherite, Coal, and Redstone.
16. **Container Value & Rarity Tier** — Scores each container by item rarity, enchantments, and endgame gear density (`Common`, `Uncommon`, `Rare`, `Epic`, `Mythic`) and displays a colored header badge.
17. **Smart Auto-Labeling** — Automatically classifies unnamed containers (`Combat Gear`, `Ore Vault`, `Redstone Lab`, `Food Crate`, `Brewing Pack`, `Tool Box`, `Builder's Box`, `Mixed Kit`) in the preview header.
18. **Food & Saturation Rations Calculator** — Sums total hunger points and saturation across all food items in the container.
19. **Fuel & Smelting Power Estimator** — Calculates total smelting capacity across Coal, Charcoal, Coal Blocks, Blaze Rods, Lava Buckets, Dried Kelp Blocks, and wood.
20. **TNT & Explosive / Rocket Payload Counter** — Tallies TNT, End Crystals, Respawn Anchors, and Firework Rockets (including highest flight duration).
21. **Session Snapshot Change Tracker** — Tracks named containers during your play session and shows a `Session change: +X / -Y` delta whenever items were added or removed since your last hover.

### Customization, Safety & Commands
22. **6 Built-In Visual Themes (`T`)** — Cycle live between *Classic Shulker*, *Obsidian Glass*, *Frosted Ice*, *Nether Ember*, *High Contrast*, and *Vanilla Bundle*.
23. **Smart Combat Auto-Hide** — Automatically suppresses large preview grids when you take damage or drop to 3 hearts or below (configurable), keeping your screen clear during PvP or Hardcore fights.
24. **Client Command Suite (`/shulkerpeek`)** — Search across every container in your inventory, run full inventory container audits, switch themes/sort modes, and toggle features from chat.

---

## Controls & Hotkeys

| Input | Context | Action |
| :--- | :--- | :--- |
| `Shift` | Hovering container | Compact preview grid |
| `Alt + Shift` | Hovering container | Full slot-by-slot preview grid |
| `Ctrl` | Preview open | Lock tooltip to inspect inner items |
| `Ctrl + F` | Any inventory screen | Open / toggle container search bar |
| `P` | Hovering container | Pin container preview to HUD |
| `Shift + P` | Hovering container | Clear all HUD-pinned previews |
| `C` | Hovering container | Set reference container for live diff |
| `Tab` | Hovering container | Cycle preview sort mode |
| `T` | Hovering container | Cycle visual theme |
| `Ctrl + Shift + C` | Hovering container | Copy Markdown manifest to clipboard |
| `Mouse Wheel` | Hovering large container | Scroll rows vertically |

---

## Commands

- `/shulkerpeek find <query>` — Searches all Shulker Boxes, Bundles, and Ender Chests in your inventory for `<query>`, prints exact slot locations, and activates the gold inventory highlight.
- `/shulkerpeek clear` — Clears the active search filter.
- `/shulkerpeek summary` — Prints an inventory-wide audit of all containers, occupancy, total items, food rations, and smelting capacity.
- `/shulkerpeek theme <name>` — Switches theme (`classic`, `obsidian_glass`, `frosted_ice`, `nether_ember`, `high_contrast`, `vanilla_bundle`).
- `/shulkerpeek sort <mode>` — Sets sort order (`native`, `count_desc`, `alphabetical`, `category`, `rarity_enchanted`).
- `/shulkerpeek pin clear` — Clears all HUD-pinned container cards.
- `/shulkerpeek toggle <feature>` — Toggles any feature (`capacity`, `enchants`, `durability`, `categories`, `rarity`, `autolabel`, `duplicates`, `food`, `fuel`, `explosives`, `resources`, `potions`, `nested`, `delta`, `badges`, `combat`, `hotkeys`).

---

## Installation & Compatibility

- **Minecraft**: Java Edition **26.4** (supports `26.1`–`26.4`)
- **Mod Loader**: **Fabric Loader** (all compatible versions)
- **Required Dependency**: **Fabric API**
- **Optional**: **Mod Menu** for in-game core config access
- **Config Files**:
  - Core preview config: `config/shulkerpeekplus.json5`
  - ShulkerPeek+ extras config: `config/shulkerpeekplus_extras.json`

Drop `shulkerpeekplus-fabric-1.0.0+26.4.jar` alongside **Fabric API** into your `.minecraft/mods/` folder and launch Minecraft.

---

## License & Credits

Released under the **MIT License**. Built upon the MIT-licensed [ShulkerBoxTooltip](https://github.com/MisterPeModder/ShulkerBoxTooltip) project by MisterPeModder and contributors.
