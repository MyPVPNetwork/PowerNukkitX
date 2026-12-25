package org.powernukkitx.level.format;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.powernukkitx.GameMockExtension;
import org.powernukkitx.block.BlockBorderBlock;
import org.powernukkitx.block.BlockState;
import org.powernukkitx.block.BlockStone;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The columns found through the palettes must be the columns that really hold a border block. */
@ExtendWith(GameMockExtension.class)
class BorderBlockColumnsTest {

    @Test
    void findsExactlyTheColumnsHoldingABorderBlock(LevelProvider provider) {
        BlockState stone = BlockStone.PROPERTIES.getDefaultState();
        BlockState border = BlockBorderBlock.PROPERTIES.getDefaultState();
        Random random = new Random(1);
        for (int borders : new int[]{0, 1, 7, 300}) {
            Chunk chunk = Chunk.builder().levelProvider(provider).emptyChunk(3, -5);
            for (int i = 0; i < 2_000; i++) {
                chunk.setBlockState(random.nextInt(16), random.nextInt(384) - 64, random.nextInt(16), stone, 0);
            }
            long[] expected = new long[4];
            for (int i = 0; i < borders; i++) {
                int x = random.nextInt(16);
                int z = random.nextInt(16);
                chunk.setBlockState(x, random.nextInt(384) - 64, z, border, 0);
                int column = z << 4 | x;
                expected[column >>> 6] |= 1L << (column & 63);
            }

            chunk.rebuildBorderBlockColumns();

            assertEquals(expected[0], chunk.getBorderColumnsLow());
            assertEquals(expected[1], chunk.getBorderColumnsMidLow());
            assertEquals(expected[2], chunk.getBorderColumnsMidHigh());
            assertEquals(expected[3], chunk.getBorderColumnsHigh());
        }
    }

    @Test
    void aRemovedBorderBlockLeavesNoColumnBehind(LevelProvider provider) {
        Chunk chunk = Chunk.builder().levelProvider(provider).emptyChunk(0, 0);
        chunk.setBlockState(4, 70, 9, BlockBorderBlock.PROPERTIES.getDefaultState(), 0);
        chunk.setBlockState(4, 70, 9, BlockStone.PROPERTIES.getDefaultState(), 0);

        chunk.rebuildBorderBlockColumns();

        assertEquals(0L, chunk.getBorderColumnsLow() | chunk.getBorderColumnsMidLow()
                | chunk.getBorderColumnsMidHigh() | chunk.getBorderColumnsHigh());
    }
}
