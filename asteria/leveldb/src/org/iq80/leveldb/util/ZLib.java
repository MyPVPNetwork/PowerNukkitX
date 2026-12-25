/*
 * Copyright (C) 2011 the original author or authors.
 * See the notice.md file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Modified for Asteria in 2026: see asteria/README.md.
 */
package org.iq80.leveldb.util;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * A wrapper for java based ZLib
 */
public final class ZLib
{
    private static final ThreadLocal<Inflater> INFLATER = ThreadLocal.withInitial(Inflater::new);
    private static final ThreadLocal<Inflater> INFLATER_RAW = ThreadLocal.withInitial(() -> new Inflater(true));
    private static final ThreadLocal<Deflater> DEFLATER = ThreadLocal.withInitial(Deflater::new);
    private static final ThreadLocal<Deflater> DEFLATER_RAW = ThreadLocal.withInitial(() -> new Deflater(Deflater.DEFAULT_COMPRESSION, true));

    /** PNX writes 64 KB blocks; a block holds a little more than that because its last entry is never split. */
    private static final int INITIAL_OUTPUT = 72 * 1024;
    private static final int MAX_KEPT_OUTPUT = 1024 * 1024;
    private static final ThreadLocal<byte[]> OUTPUT = ThreadLocal.withInitial(() -> new byte[INITIAL_OUTPUT]);

    private ZLib()
    {
    }

    /**
     * Inflates into a buffer kept by the thread and returns an exact copy, so a block costs one allocation of its own
     * size. The returned buffer is never shared.
     */
    public static ByteBuffer uncompress(ByteBuffer compressed, boolean raw) throws IOException
    {
        Inflater inflater = (raw ? INFLATER_RAW : INFLATER).get();
        try {
            byte[] output = OUTPUT.get();
            int size = 0;
            inflater.setInput(compressed);
            while (!inflater.finished()) {
                int inflated = inflater.inflate(output, size, output.length - size);
                size += inflated;
                if (inflated == 0 && !inflater.finished()) {
                    if (size < output.length) {
                        throw new IOException("Compressed block is truncated");
                    }
                    output = Arrays.copyOf(output, Math.multiplyExact(output.length, 2));
                    if (output.length <= MAX_KEPT_OUTPUT) {
                        OUTPUT.set(output);
                    }
                }
            }
            return ByteBuffer.wrap(Arrays.copyOf(output, size));
        }
        catch (DataFormatException e) {
            throw new IOException(e);
        }
        finally {
            inflater.reset();
        }
    }

    public static int compress(byte[] input, int inputOffset, int length, byte[] output, int outputOffset, boolean raw)
            throws IOException
    {
        Deflater deflater = (raw ? DEFLATER_RAW : DEFLATER).get();
        try {
            deflater.setInput(input, inputOffset, length);
            deflater.finish();

            return deflater.deflate(output, outputOffset, output.length - outputOffset);
        }
        finally {
            deflater.reset();
        }
    }
}
