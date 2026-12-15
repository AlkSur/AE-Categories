# AE Categories | How fast is an ME terminal with 100,000 item types?

[简体中文](performance.zh-CN.md) · [Storage and NBT tests](storage.en.md) · [Measurements CSV](benchmarks/terminal.csv)

**Minecraft 1.21.1 · NeoForge · AE Categories 0.5.2-beta · AlkSur**

Open your ME terminal, collapse Building Materials, and expand Create to find your cogwheels and shafts together. AE Categories adds collapsible sections directly to the AE2 item list. Search, sorting, and item transfers keep their familiar controls.

Connect an ME Category Controller to your network. Use list filters to pick specific items or attribute filters to group them by tag, source mod, and more. You can nest filters and use Create’s native filters. Choose the first matching category or display an item in every matching category. All appearances share the same stock.

## Collapsing and reopening a category took 1.05 ms at 100,000 item types

The new version keeps AE2’s sorted item order. Clicking a header updates section positions and the scrollbar. When stock levels change, the terminal can reuse its category index as long as the item types and their order stay the same.

| Item types | Collapse + expand, previous | Collapse + expand, new | Clear search and refresh, new |
|---:|---:|---:|---:|
| 1,000 | 8.89 ms | 2.10 ms | 1.72 ms |
| 5,000 | 23.12 ms | 0.95 ms | 12.80 ms |
| 20,000 | 197.48 ms | 1.02 ms | 54.50 ms |
| 64,220 | 723.67 ms | 1.52 ms | 268.44 ms |
| 100,000 | 433.17 ms | **1.05 ms** | 238.12 ms |

The previous version was 0.5.1-beta. Each folding result covers one collapse-and-expand cycle. The old test called the toggle and refresh methods directly. The new test clicked the header through the UI. Clearing search includes AE2’s full list refresh and shows the median of seven runs. Timings exclude the wait for the next rendered frame.

## When do slowdowns become noticeable?

- **1,000–5,000 types.** Clearing search took under 13 ms at both tested sizes. Folding and reopening took about 1–2 ms.
- **20,000 types.** Clearing search took about 54.5 ms, enough for a brief hitch. Folding still took about 1 ms.
- **64,220–100,000 types.** Clearing search took roughly a quarter of a second. At 100,000 types, rebuilding just the category layout with the order unchanged took 1.57 ms in a separate measurement. Turning off categories still leaves the cost of refreshing the full AE2 list.
- **Above 100,000 types.** We did not time larger inventories in this benchmark. These measurements describe one machine and do not establish a hard capacity limit.

A hundred million identical iron ingots share one cache key. Differences in durability, enchantments, or other data components can give otherwise similar items separate keys.

## Extreme case — every item matches 100 categories

At 100,000 types, that creates **10 million category memberships**. The new index records item positions in 64-bit masks. Categories share the original AE2 entries, and the terminal looks up the item for a slot on demand.

| Operation | 0.5.1-beta | 0.5.2-beta |
|---|---:|---:|
| Initial setup and refresh | 933.72 ms | 635.13 ms |
| Next refresh | 339.41 ms | 202.50 ms |

We measured each operation once using temporary client-side rules. The game completed both refreshes and passed checks on the first and last item in every category. The initial refresh still caused a noticeable pause. **For large networks, start with first-match mode** and enable overlapping categories only where they help you find items.

## Filter and save safeguards

Each card has separate 64 KiB limits for saved data and network encoding. Loaded controllers in one chunk share a 512 KiB card budget, including reserved entry metadata. NBT nesting is limited to 48 levels and recursive filter matching to 8 levels. There is no fixed category count.

The controller rejected an oversized card and left the original intact. Exiting the world took about 4.07 seconds. On reload, the controller was online with all 100 cards present.

## How much time did grouping add?

We alternated between disabling and enabling categories in the same terminal with the mod loaded. Each column shows the median of seven measurements. The last column times layout separately with the order unchanged. Subtracting the two search timings does not isolate that work.

| Item types | Clear search, off | Clear search, on | Layout only |
|---:|---:|---:|---:|
| 5,000 | 12.82 ms | 12.80 ms | 0.54 ms |
| 20,000 | 51.63 ms | 54.50 ms | 0.11 ms |
| 100,000 | 253.55 ms | 238.12 ms | 1.57 ms |

Some samples were faster with grouping enabled. Run-to-run variation prevents a claim of faster search. At each size we checked the first item after expanding and two rows of slots after scrolling three rows.

## Test setup

The isolated ATM10 test instance loaded 490 mods, including AE Categories and a test mod. The system used an i9-13900HX, 16 GB of RAM, a 9 GiB Java heap, NeoForge 21.1.249, and AE2 19.2.17.

An in-game terminal accessed simulated storage through AE2, with about one million units per type. Stock changed for 500 types every 10 server ticks. The largest inventory contained 64,220 registered items and 35,780 additional component variants. The test did not cover long-running factories, physical storage cell writes, or multiplayer servers.

[View AE Categories on GitHub](https://github.com/AlkSur/AE-Categories)
