/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2027 Apryse Group NV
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

import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.image.ImageMemoryQuota;
import com.itextpdf.io.image.ImageMemoryLimit;
import com.itextpdf.test.ExtendedITextTest;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class MemoryLimitOutputStreamTest extends ExtendedITextTest {

    @Test
    public void cumulativeGrowthAndCopyTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(1, ImageMemoryLimit.DEFAULT);
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(quota);
        stream.write(new byte[33], 0, 33);
        Assertions.assertTrue(quota.getUsedSize() > 1);
        Assertions.assertEquals(33, stream.toByteArray().length);
        Assertions.assertTrue(quota.getUsedSize() >= stream.size());

        stream.reset();
        stream.write(new byte[33], 0, 33);
        stream.write(2);
        Assertions.assertEquals(34, stream.toByteArray().length);
        Assertions.assertTrue(quota.getUsedSize() >= stream.size());
        Assertions.assertEquals(34, stream.size());
    }

    @Test
    public void toByteArrayAccountsForCopiedArrayTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(1, new ImageMemoryLimit(34));
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(quota);
        stream.write(new byte[33], 0, 33);

        Assertions.assertEquals(33, stream.size());
        Assertions.assertEquals(34, quota.getUsedSize());
        Assertions.assertThrows(IOException.class, stream::toByteArray);
    }

    @Test
    public void toByteArrayTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(1, new ImageMemoryLimit(100));
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(quota);
        byte[] data = new byte[] {1, 2, 3};
        stream.write(data, 0, data.length);

        Assertions.assertArrayEquals(data, stream.toByteArray());
        Assertions.assertEquals(7, quota.getUsedSize());
    }

    @Test
    public void resetRetainsQuotaAccountingTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(1, new ImageMemoryLimit(100));
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(quota);
        stream.write(new byte[8], 0, 8);
        stream.reset();
        stream.write(new byte[4], 0, 4);
        Assertions.assertEquals(4, stream.size());
        Assertions.assertEquals(13, quota.getUsedSize());
    }

    @Test
    public void writeNegativeOffsetRejectedTest() {
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(1, new ImageMemoryLimit(10)));
        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> stream.write(new byte[1], -1, 1));
    }

    @Test
    public void writeInvalidRangeRejectedTest() {
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(1, new ImageMemoryLimit(10)));
        byte[] data = new byte[3];

        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> stream.write(data, 4, 0));
        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> stream.write(data, 0, -1));
        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> stream.write(data, 2, 2));
    }

    @Test
    public void writeEmptyRangeDoesNotChangeStreamTest() {
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(1, new ImageMemoryLimit(10)));

        stream.write(new byte[] {1, 2, 3}, 3, 0);

        Assertions.assertEquals(0, stream.size());
    }

    @Test
    public void capacityGrowthIsClampedToMaximumTest() {
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(1, new ImageMemoryLimit(34)));

        stream.write(new byte[33], 0, 33);

        Assertions.assertEquals(33, stream.size());
    }

    @Test
    public void writeArrayExceedingMaximumRejectedTest() {
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(1, new ImageMemoryLimit(3)));

        Assertions.assertThrows(IOException.class, () -> stream.write(new byte[4], 0, 4));
        Assertions.assertEquals(0, stream.size());
    }

    @Test
    public void writeSingleByteAtExactLimitTest() {
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(1, new ImageMemoryLimit(3)));
        stream.write(1);
        stream.write(2);
        Assertions.assertEquals(2, stream.size());
    }

    @Test
    public void maxSizeSingleByteWritesTest() {
        int maxSize = 100;
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(0, new ImageMemoryLimit(maxSize)));

        for (int i = 0; i < maxSize; i++) {
            stream.write(0);
        }

        Assertions.assertEquals(maxSize, stream.size());
        IOException exception = Assertions.assertThrows(IOException.class, () -> stream.write(0));
        Assertions.assertEquals(MessageFormatUtil.format(
                IoExceptionMessageConstant.DURING_DECOMPRESSION_SINGLE_STREAM_OCCUPIED_MORE_MEMORY_THAN_ALLOWED,
                maxSize), exception.getMessage());
    }

    @Test
    public void writeArrayAtExactLimitTest() {
        MemoryLimitOutputStream stream = new MemoryLimitOutputStream(
                new ImageMemoryQuota(1, new ImageMemoryLimit(4)));
        stream.write(new byte[] {1, 2, 3}, 0, 3);
        Assertions.assertEquals(3, stream.size());
    }
}
