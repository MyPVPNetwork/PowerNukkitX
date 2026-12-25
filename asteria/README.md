# Asteria changes to PowerNukkitX

This branch is PowerNukkitX 3.0.8 (`f206ff9`) plus the changes below. PowerNukkitX is licensed under the LGPL-3.0; the sources of every change are in this branch. This is not an official PowerNukkitX build, so please do not report problems with it upstream.

Every change must keep game behaviour and saved worlds the same; it may only make the server do less work.

| Change | Where |
|---|---|
| leveldb: reads no longer schedule compactions, and decompression reuses its work buffer | `asteria/leveldb/` |
| Chunks around a joining player are no longer read from disk on the level thread | `Level.addResolvedTickChunk` |
| Blocks of a loaded chunk are counted before it reaches the level thread | `BlockPalette.isEmpty`, `LevelDBChunkSerializer` |
| Path searches evaluate each block once | `SimpleFlatAStarRouteFinder`, `Utils` |
| Tick-cached blocks use primitive-keyed maps | `Level.getTickCachedBlock` |
| No Block objects for air around entities | `Entity.getTickCachedCollisionBlocks`, `hasWaterAt` |
| Cloned items decode their NBT when it is read | `Item`, `BaseInventory` |
| No NetworkStackLatency packet every tick | `Player.onUpdate` |
| A flag change sends the flags and body size, not all metadata | `Entity.setDataFlag` |
| Chunk block data is copied in bulk instead of one int at a time | `Palette.writeIntsLE`, `readIntsLE` |
| Border blocks are looked up in the palettes, not in every cell, when a chunk is first sent | `Chunk.rebuildBorderBlockColumns` |
| The level thread shares the mob AI work instead of sleeping until it is done | `Level.doTick` |
| Loading a chunk no longer sends its signs, shelves and chests again to every other player there | `LevelDBProvider.requestChunkData` |

`asteria/leveldb/` holds modified copies of two classes from [leveldb-mcpe-java](https://github.com/HiveGamesOSS/leveldb-mcpe-java) 1.1.0 (Apache License 2.0). `build.sh` puts them into the released jar.

`.github/workflows/asteria-build.yml` compiles the server jar, runs the unit tests, and builds the leveldb jar on every push.
