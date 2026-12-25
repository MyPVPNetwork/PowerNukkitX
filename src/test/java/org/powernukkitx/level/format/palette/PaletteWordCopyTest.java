package org.powernukkitx.level.format.palette;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;
import org.powernukkitx.level.format.ChunkSection;
import org.powernukkitx.level.format.bitarray.BitArrayVersion;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The bulk word copy must stay byte-identical to writing and reading the words one at a time. */
class PaletteWordCopyTest {

    /** Heap, direct, growing from empty, a slice with an offset, and a composite that has no single NIO buffer. */
    private static final List<Supplier<ByteBuf>> BUFFERS = List.of(
            Unpooled::buffer,
            Unpooled::directBuffer,
            () -> Unpooled.buffer(0),
            () -> Unpooled.directBuffer(20_000).slice(3, 19_000).clear(),
            () -> Unpooled.compositeBuffer().addComponent(true, Unpooled.buffer(5).writeZero(5)).addComponent(true, Unpooled.buffer(9).writeZero(9))
    );

    @Test
    void writesAndReadsTheSameBytesAsSingleWords() {
        Random random = new Random(1);
        for (BitArrayVersion version : BitArrayVersion.values()) {
            if (version == BitArrayVersion.V0) continue; // stores no words
            int[] words = random.ints(version.getWordsForSize(ChunkSection.SIZE)).toArray();
            for (Supplier<ByteBuf> buffers : BUFFERS) {
                ByteBuf expected = buffers.get().writeByte(7);
                for (int word : words) expected.writeIntLE(word);
                expected.writeByte(9);

                ByteBuf actual = buffers.get().writeByte(7);
                Palette.writeIntsLE(actual, words);
                actual.writeByte(9);
                assertArrayEquals(ByteBufUtil.getBytes(expected), ByteBufUtil.getBytes(actual), version.name());

                actual.skipBytes(actual.readableBytes() - words.length * Integer.BYTES - 1);
                int[] read = new int[words.length];
                Palette.readIntsLE(actual, read);
                assertArrayEquals(words, read, version.name());
                assertEquals(9, actual.readByte());
            }
        }
    }

    @Test
    void truncatedInputStillFails() {
        ByteBuf byteBuf = Unpooled.buffer(64).writeZero(7);
        assertThrows(IndexOutOfBoundsException.class, () -> Palette.readIntsLE(byteBuf, new int[2]));
    }
}
