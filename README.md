# AE Categories

Network-wide collapsible categories for Applied Energistics 2 terminals.

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-4C4C4C?style=flat)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.234%2B-1F1F1F?style=flat)
![AE2](https://img.shields.io/badge/AE2-19.2.x-orange?style=flat)
![Version](https://img.shields.io/badge/version-0.5.2--beta-8A2BE2?style=flat)
![License](https://img.shields.io/badge/code-GPL--3.0--only-blue?style=flat)

Tired of scrolling through one long list of stored items? AE Categories turns your ME item
list into named groups. You describe the groups once with filter cards, and every terminal on
the same network shows the same groups — fold the ones you are not working with and get to
the item you actually want.

## Screenshots

![Categories in an ME terminal](docs/terminal-categories-en.png)

*An ME terminal sorted into categories: a group of AE2 blocks, redstone blocks, wood and
everything that matched no filter.*

## What you get

- **Grouped storage.** Every terminal of a network shows the same categories, so the grouping
  you set up once applies everywhere.
- **Collapse and expand.** Click a category header to fold it away or bring it back. Your
  choice is remembered for you, on your own client.
- **Items in several groups.** A filter can match more than one category. The copies all point
  at the same stack, so the amount you see is the real amount in the network.
- **Everything that fits nowhere.** Unmatched resources stay in an "Other" group at the end,
  so nothing disappears.
- **Your AE2 terminal, unchanged.** Sorting, searching, the pinned row and shift-clicking all
  keep working exactly as before.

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

## Setting it up

1. Place the **ME Category Controller** on a powered ME network that also stores items. It uses one channel and draws 0.5 AE/t while idle.
2. Craft filters: right-click air with an **ME List Filter** or **ME Attribute Filter**, give it a name, pick your samples, set the rules and save. Samples are not consumed.
3. Right-click the controller and shift-click the filters in your inventory to install them. Already configured Create filters can be installed the same way.
4. Inside the controller, scroll through the pages. Rename with the check mark, reorder with the arrows, remove with the cross. The name shown on the controller is independent of the card name.
5. Open any terminal of the same network and click a category header to fold or unfold it. If the terminal feels short, switch the terminal height to "full" in the AE2 side bar — the mod never changes your AE2 settings.

## Writing filters

A **list filter** is the quick way to build a category: drop up to 27 sample items into it and
the filter matches those items. Turn on exact matching and it compares the data components
too, so a named or damaged item is only matched by that very item. A list filter can also use
another configured card as a sample, which is how you build groups like "everything that is
both redstone and a block". Nesting works up to 8 levels deep.

An **attribute filter** describes items by property instead of by example: mod, item tag,
creative tab, block, food, durability, enchantment, smeltable, fluid container and more. Each
condition can be inverted, and the card can match any of its conditions, all of them, or none.
If Create is installed, its attribute system is used as well.

Filters are checked in the order you arranged them, and the first filter that matches decides
the category. With multi-match enabled an item may land in several categories at once.

Each card supports up to 18,000 rule characters. Both the saved stack and its network encoding
must fit within 64 KiB each. Controllers loaded in the same chunk share a 512 KiB allowance
for cards and reserved entry metadata. There is no fixed category count. If insertion fails,
the card stays in your inventory. Add another controller in a different chunk on the same network.
Legacy cards that exceed the safety checks remain stored and show a barrier icon instead of matching.

## Which terminals work

Categories appear in every terminal that shows AE2's standard storage list, including the ME
terminal, the crafting terminal, the pattern encoding terminal, the wireless terminal and the
wireless crafting terminal. Terminals from add-ons work as well when they reuse AE2's terminal
screen; terminals that bring their own interface fall back to the plain AE2 item list.

The portable fluid cell lists fluids instead of items and is therefore not categorized.

## Recipes

Unordered crafting:

| Item | Ingredients |
| --- | --- |
| ME Category Controller | ME Terminal, ME Chest, Processing Logic Processor, Logic Processor, Fluix Crystal, 4 Iron Ingots |
| ME List Filter | Paper, Logic Processor, Certus Quartz Crystal |
| ME Attribute Filter | Paper, Processing Logic Processor, Fluix Crystal |

## Building from source

```bash
git clone https://github.com/AlkSur/AE-Categories.git
cd AE-Categories
./gradlew build        # Linux / macOS
gradlew.bat build      # Windows
```

Use JDK 21. The finished mod lands in `build/libs`. The build downloads its dependencies from
the NeoForge and Modrinth Maven repositories.

## License

- **Code:** [GPL-3.0-only](LICENSES/GPL-3.0-only.txt). Commercial use is allowed. If you redistribute a modified version you must follow the GPL, provide the corresponding source and keep the license and the change notes.
- **Original icons, textures and models:** [CC BY-NC-SA 4.0](LICENSES/CC-BY-NC-SA-4.0.txt). You must credit AlkSur, keep a link to the license and describe your changes; non-commercial use only, and adaptations must be shared under the same terms.
- The source code is open. A complete release that contains the original art is subject to the non-commercial terms. Commercial projects can use their own art or separately licensed replacements — see [LICENSE](LICENSE).

The artwork was created with the help of AI tools. The design decisions, the pixel work and the choice of the final files are the author's own.

This project is not affiliated with or endorsed by Applied Energistics. Thanks to
[Applied Energistics](https://github.com/AppliedEnergistics/Applied-Energistics-2) and
[Create](https://github.com/Creators-of-Create/Create) for their mods and their openness.
