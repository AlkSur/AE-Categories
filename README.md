# AE Categories

Network-wide collapsible categories for Applied Energistics 2 terminals.

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-4C4C4C?style=flat)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.234%2B-1F1F1F?style=flat)
![AE2](https://img.shields.io/badge/AE2-19.2.x-orange?style=flat)
![Version](https://img.shields.io/badge/version-0.5.0--beta-8A2BE2?style=flat)
![License](https://img.shields.io/badge/code-GPL--3.0--only-blue?style=flat)

AE Categories adds named, collapsible groups to the ME item list. Put filter cards into a
controller and every terminal on the same network sorts its storage into the same groups —
no per-terminal setup and no second inventory to maintain.

## Features

- Click a category header to collapse or expand it. The choice is remembered per player.
- Categories follow the network: the same groups show up in every terminal of that grid.
- List filters place up to 27 samples, match whole items or exact data components, and can use other filter cards as samples.
- Attribute filters test properties such as mod, tag, block, food, durability, enchantment, smelting or fluid handling, and can call Create's own attribute system.
- An item may appear in several categories at once. Every copy points at the same stack, so the amount shown is the real one.
- Resources that match nothing stay in an "Other" group at the end.
- AE2's pinned row, sorting, searching and shift-click behaviour keep working as usual.
- Optional integration with JEI, EMI and Create.

## Requirements

| | |
| --- | --- |
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1.234 or newer in the 21.1 line |
| Applied Energistics 2 | 19.2.17 – 19.2.x (AE2 requires GuideME) |
| Java | 21 |
| Optional | Create, JEI, EMI |

Install the mod on the **server and on every client** that opens a terminal. The optional
mods are only needed if you want their integration.

## Installation

1. Put `ae-categories-<version>.jar` into the `mods` folder of the server and of the clients.
2. Start the game. The items are in the "AE Categories" creative tab.

> **Coming from the old mod id:** releases before 0.4.0 used the id `mecategories`. The
> current id is `aecategories`. Controllers, filters and their settings are **not** migrated
> automatically, so back up your world before switching.

## Getting started

1. Place the **ME Category Controller** on a powered ME network that also stores items. It uses one channel and draws 0.5 AE/t while idle.
2. Craft filters: right-click air with an **ME List Filter** or **ME Attribute Filter**, give it a name, pick your samples, set the rules and save. Samples are not consumed.
3. Right-click the controller and shift-click the filters in your inventory to install them. Already configured Create filters can be installed the same way.
4. Inside the controller, scroll through the pages. Rename with the check mark, reorder with the arrows, remove with the cross. The name shown on the controller is independent of the card name.
5. Open any terminal of the same network and click a category header to fold or unfold it. If the terminal feels short, switch the terminal height to "full" in the AE2 side bar — the mod never changes your AE2 settings.

## How matching works

- Filters are evaluated in order. The first matching filter decides the category.
- With multi-match enabled an item can appear in several categories. All copies point at the same stack, so the amount is the real one.
- Resources that match nothing are listed under "Other".
- Only items are categorized. Fluids and other key types fall into "Other".
- A list card holds up to 27 samples and may use other configured cards as samples. Nesting is limited to 8 levels.
- An attribute card holds up to 27 conditions. Each condition can be inverted, and the card can be set to match any, all or none of them.
- A single card is limited to 18000 characters of rule data.
- The number of categories is not limited. The real cost depends on how many different item types the network holds and how complex the rules are.

## Terminal support

Categories appear in every terminal that uses AE2's standard storage item list, including the
ME terminal, the crafting terminal, the pattern encoding terminal, the wireless terminal and
the wireless crafting terminal. Add-on terminals work as well, as long as they reuse AE2's
terminal screen; terminals with their own interface fall back to the plain AE2 item list.

The portable fluid cell lists fluids instead of items and is therefore not categorized.

## Recipes

Unordered crafting:

| Item | Ingredients |
| --- | --- |
| ME Category Controller | ME Terminal, ME Chest, Processing Logic Processor, Logic Processor, Fluix Crystal, 4 Iron Ingots |
| ME List Filter | Paper, Logic Processor, Certus Quartz Crystal |
| ME Attribute Filter | Paper, Processing Logic Processor, Fluix Crystal |

## Performance notes

The classification cache depends only on the filters, so searching a terminal does not throw
the results away and clearing the search reuses them. The category layout is rebuilt from
reused collections, list filters match through an index, and the server only sends data when
the controller setup really changes. Tag and recipe reloads drop stale results automatically.

These are code level improvements. The actual gain depends on the size of your network and
on your rules, so measure it on your own pack if the numbers matter to you.

## Building from source

```bash
git clone https://github.com/AlkSur/AE-Categories.git
cd AE-Categories
./gradlew build        # Linux / macOS
gradlew.bat build      # Windows
```

Use JDK 21. The mod jar ends up in `build/libs`. The build resolves its dependencies from
the NeoForge and Modrinth Maven repositories. An offline mode that compiles against a local
dependency folder is described in [README.zh-CN.md](README.zh-CN.md).

## License

- **Code:** [GPL-3.0-only](LICENSES/GPL-3.0-only.txt). Commercial use is allowed. If you redistribute a modified version you must follow the GPL, provide the corresponding source and keep the license and the change notes.
- **Original icons, textures and models:** [CC BY-NC-SA 4.0](LICENSES/CC-BY-NC-SA-4.0.txt). You must credit AlkSur, keep a link to the license and describe your changes; non-commercial use only, and adaptations must be shared under the same terms.
- The source code is open. A complete release that contains the original art is subject to the non-commercial terms. Commercial projects can use their own art or separately licensed replacements — see [LICENSE](LICENSE).

This project is not affiliated with or endorsed by Applied Energistics. Thanks to
[Applied Energistics](https://github.com/AppliedEnergistics/Applied-Energistics-2) and
[Create](https://github.com/Creators-of-Create/Create) for their mods and their openness.
