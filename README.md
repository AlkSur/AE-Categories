# AE Categories

**English** · [简体中文](README.zh-CN.md) · [Release notes](docs/changelog/0.5.2-beta.md) · [ATM10 benchmarks](docs/performance.en.md) · [Storage and NBT tests](docs/storage.en.md)

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-4C4C4C?style=flat)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.234%2B-1F1F1F?style=flat)
![AE2](https://img.shields.io/badge/AE2-19.2.x-orange?style=flat)
![Version](https://img.shields.io/badge/version-0.5.2--beta-8A2BE2?style=flat)
![License](https://img.shields.io/badge/code-GPL--3.0--only-blue?style=flat)

**Organize your Applied Energistics 2 terminal into collapsible categories.** Keep cogwheels and shafts under *Create*, and iron and copper ingots under *Metals*. Set up the filters once on a controller and every compatible terminal on the same network shares those categories.

![An ME terminal with clickable category headers above each group of items](docs/terminal-categories-en.png)

## How categories work

- **Click a heading to collapse or expand a group.** Each player’s client remembers their own choices.
- **Choose where items appear.** The first matching filter wins by default. Enable multi-match to show an item in several categories. Every appearance draws from the same stock.
- **Keep using AE2’s controls.** Search, sort, pin items, and shift-click as usual. Items that match no filter appear under **Uncategorized** at the end.

## Performance on large networks

In 0.5.2-beta, folding a category updates only the section positions and scrollbar. Stock changes reuse the category index when item types and their order stay the same.

| Item types | Collapse and expand | Clear search and refresh the full list |
| ---: | ---: | ---: |
| 5,000 | 0.95 ms | 12.80 ms |
| 20,000 | 1.02 ms | 54.50 ms |
| 100,000 | 1.05 ms | 238.12 ms |

We tested 100 list filters against simulated AE2 storage in a modified single-player ATM10 instance. Folding was timed once per size. Clearing search shows the median of seven runs. The largest inventory included 64,220 registered items and 35,780 component variants.

**Start with first-match mode if many filters overlap.** When all 100,000 types matched all 100 categories, initial setup and refresh took about 635 ms. [See the test setup, version comparison, and limitations](docs/performance.en.md).

## Does grouping make storage cells larger?

In a separate test, 160 ME Drives held **1,598 storage cells with 100,630 item types**. After we connected a controller with 100 filters, opened the terminal, saved and reloaded, the combined SHA-256 of all cells still matched the baseline without the mod. The controller stores its settings in its own block entity. The chunk grew by about 451 KiB before compression in this test.

[See the storage comparison, oversized chunk backup advice, and AE2 Things test](docs/storage.en.md)

## Requirements

| Component | Version or requirement |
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

> **Coming from the old mod id:** early builds used the id `mecategories`. The
> current id is `aecategories`. Controllers, filters and their settings are **not** migrated
> automatically, so back up your world before switching.

## Setting it up

1. Place the **ME Category Controller** on a powered ME network that also stores items. It uses one channel and draws 0.5 AE/t while idle.
2. Craft filters: right-click air with an **ME List Filter** or **ME Attribute Filter**, give it a name, pick your samples, set the rules and save. Samples are not consumed.
3. Right-click the controller and shift-click the filters in your inventory to install them. Already configured Create filters can be installed the same way.
4. Inside the controller, scroll through the pages. Rename with the check mark, reorder with the arrows, remove with the cross. The name shown on the controller is independent of the card name.
5. Open a compatible terminal on the same network and click a category header to fold or unfold it. If the terminal feels short, switch the terminal height to "full" in the AE2 side bar — the mod never changes your AE2 settings.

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

## Data limits

Each card supports up to 18,000 rule characters. Both the saved stack and its network encoding
must fit within 64 KiB each. Controllers loaded in the same chunk share a 512 KiB allowance
for cards and reserved entry metadata. There is no fixed category count. If insertion fails,
the card stays in your inventory. Add another controller in a different chunk on the same network.
Legacy cards that exceed the safety checks remain stored and show a barrier icon instead of matching.

## Which terminals work

Supported AE2 screens include the ME Terminal, Crafting Terminal, Pattern Encoding Terminal, Wireless Terminal, and Wireless Crafting Terminal. Add-on compatibility depends on reusing AE2’s storage menu and screen. Custom interfaces may omit categories. The portable fluid cell is excluded.

## Recipes

All three recipes are shapeless.

| Item | Ingredients |
| --- | --- |
| ME Category Controller | ME Terminal, ME Chest, Calculation Processor, Logic Processor, Fluix Crystal, 4 Iron Ingots |
| ME List Filter | Paper, Logic Processor, Certus Quartz Crystal |
| ME Attribute Filter | Paper, Calculation Processor, Fluix Crystal |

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
