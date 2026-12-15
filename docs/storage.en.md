# AE Categories 0.5.2-beta | Storage cells and save data

[简体中文](storage.zh-CN.md) · [ATM10 terminal performance](performance.en.md) · [Cell measurements CSV](benchmarks/cells.csv) · [Save comparison CSV](benchmarks/persistence.csv)

**Where do categories add data?** After we installed 100 filters and reloaded the world, the combined hash of all 1,598 storage cells still matched the baseline. The chunk grew by 461,453 bytes, of which 461,365 bytes belonged to the Category Controller. Both figures refer to uncompressed NBT.

## Test setup

We used Minecraft 1.21.1, NeoForge 21.1.249, Java 21, AE2 19.2.17, GuideME 21.1.17, and MEGA Cells 4.11.0 in an isolated single-player world with a 5 GiB heap, infinite channels, and creative power. A test mod inserted items through AE2’s `StorageCells` API, persisted each cell, and installed it in an ME Drive. We opened the in-game terminal and used Minecraft’s normal world save and reload process.

All 160 drives were online in one chunk. We filled 1,588 MEGA 256M cells with 100,000 paper variants distinguished by custom model data, one million units each. Another ten AE2 256k cells held 630 distinct shulker boxes. Each box contained 27 stacks of paper with 80 pseudorandom bytes per stack. The network reported 100,630 distinct keys and 100,000,000,630 units, excluding items nested inside boxes.

## How much does one cell store in NBT?

| Contents | Types | Units per type | AE2 256k bytes | MEGA 256M bytes |
|---|---:|---:|---:|---:|
| Paper | 1 | 1 | 186 | 192 |
| Paper | 1 | 1,000,000 | 186 | 192 |
| Paper | 63 | 1 | 6,076 | 6,082 |
| Paper | 63 | 1,000,000 | Exceeds capacity | 6,082 |
| Named diamond pickaxes with varying damage and Efficiency V | 63 | 1 | 12,177 | 12,183 |
| Filled shulker boxes | 63 | 1 | 318,997 | 319,003 |

These are uncompressed NBT sizes for the cell item stack. At 63 types, both cells rejected a simulated insertion of a new type. The sample of 63 filled boxes took about 52.5 times as much space as 63 paper variants. The ratio depends on the contents.

## Same-world comparison

| Measurement in bytes | Without mod | Installed, no controller | Controller active after reload |
|---|---:|---:|---:|
| NBT for all 160 drives | 12,865,294 | 12,865,294 | 12,865,294 |
| Entire chunk, uncompressed | 12,881,233 | 12,881,233 | 13,342,686 |
| External chunk file on disk | 1,796,335 | Not captured separately | 2,243,827 |

Seven of the 100 filters each carried 63,000 pseudorandom test bytes. Minecraft used an external chunk file, `region/c.0.0.mcc`, both before and after installation. Both saves reloaded successfully. **Include both .mca and .mcc files in backups.** The 512 KiB allowance applies to this mod’s filter entries. Other block entities can add more data to the same chunk.

At each checkpoint, we verified every type and quantity and fed the serialized bytes of all nonempty cells into one SHA-256 digest in fixed drive and slot order. All checkpoints produced the same digest.

`dbcfc33bb1bb7e5945faebb408975bf90857022c16dded8234633ac6795440a8`

## AE2 Things and separate inventory storage

In another world, a single AE2 Things 1.4.2-beta 256k DISK occupied 138 bytes at 63, 10,000, and 100,000 paper variants, one unit each. At 100,000 types the drive occupied 307 bytes. We verified all entries before and after connecting the controller and again after reload. The inventory lived in `data/disk_manager.dat`, which occupied 394,495 bytes on disk and 9,100,133 bytes uncompressed.

## Filter safety limits

A separate automated test of 0.5.1-beta exercised the item codecs and controller insertion logic with simulated chunks. The same limits apply in 0.5.2-beta.

| Check | Accepted | Rejected |
|---|---:|---:|
| Saved card size | 65,536 bytes | 65,537 bytes |
| Network card size | 65,536 bytes | 65,537 bytes |
| Per-chunk filter budget including reserved metadata | 524,288 bytes | 524,289 bytes |
| NBT depth | 48 levels | 49 levels |

Each card must pass both size checks independently. Rejected insertions left the original stack count and components intact. A sync message containing eight near-limit cards occupied 524,592 bytes and decoded with all stacks intact.

## Scope

These tests did not establish a Minecraft crash threshold. They did not cover every third-party cell, player inventory synchronization, drive removal, moving drives between chunks, abrupt shutdowns, third-party backups, or long-running multiplayer servers.
