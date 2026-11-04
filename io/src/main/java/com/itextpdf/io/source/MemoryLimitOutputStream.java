/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2026 Apryse Group NV
    Authors: Apryse Software.

    This program is offered under a commercial and under the AGPL license.
    For commercial licensing, contact us at https://itextpdf.com/sales.  For AGPL licensing, see below.

    AGPL licensing:
    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.itextpdf.io.source;

import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.image.ImageMemoryQuota;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

/**
 * A byte array output stream which bounds both its size and buffer growth during decompression.
 */
public class MemoryLimitOutputStream extends ByteArrayOutputStream {

    /**
     * The maximum size of array to allocate.
     * Attempts to allocate larger arrays will result in an exception.
     */
    private static final int DEFAULT_MAX_STREAM_SIZE = Integer.MAX_VALUE - 8;
    private final int maxStreamSize;
    private final ImageMemoryQuota imageMemoryQuota;

    /**
     * Creates an output stream with an image memory quota
     *
     * @param imageMemoryQuota image memory quota
     */
    public MemoryLimitOutputStream(ImageMemoryQuota imageMemoryQuota) {
        super();
        this.imageMemoryQuota = imageMemoryQuota;
        this.maxStreamSize = (int) Math.min(DEFAULT_MAX_STREAM_SIZE,
                imageMemoryQuota.getMaxSize() - imageMemoryQuota.getUsedSize());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public byte[] toByteArray() {
        imageMemoryQuota.acquireMemory(count);
        return super.toByteArray();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void write(int b) {
        ensureCapacity(1);
        imageMemoryQuota.acquireMemory(1);
        super.write(b);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void write(byte[] b, int off, int len) {
        if (off < 0 || off > b.length || len < 0 || len > b.length - off) {
            throw new IndexOutOfBoundsException();
        }

        ensureCapacity(len);
        imageMemoryQuota.acquireMemory(len);
        super.write(b, off, len);
    }

    private void ensureCapacity(int len) {
        int minCapacity = count + len;
        if (minCapacity < 0) {
            throw new IOException(
                    IoExceptionMessageConstant.DURING_DECOMPRESSION_SINGLE_STREAM_OCCUPIED_MORE_THAN_MAX_INTEGER_VALUE);
        }
        if (minCapacity > maxStreamSize) {
            throw new IOException(
                    IoExceptionMessageConstant.DURING_DECOMPRESSION_SINGLE_STREAM_OCCUPIED_MORE_MEMORY_THAN_ALLOWED)
                    .setMessageParams(maxStreamSize);
        }

        // calculate new capacity
        int newCapacity = buf.length;
        // Here we "predict" how buf is going to grow in ByteArrayOutputStream
        // to not allow it to grow over maxStreamSize
        if (newCapacity < minCapacity) {
            newCapacity = buf.length << 1;
            if (newCapacity < 0 || newCapacity - minCapacity < 0) {
                // overflow
                newCapacity = minCapacity;
            }
        }

        if (newCapacity - maxStreamSize > 0) {
            newCapacity = maxStreamSize;
            buf = Arrays.copyOf(buf, newCapacity);
        }
    }
}
