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
package com.itextpdf.io.util;

import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.io.image.ImageMemoryLimit;
import com.itextpdf.io.image.ImageMemoryQuota;
import com.itextpdf.io.codec.PngWriter;
import com.itextpdf.io.source.DeflaterOutputStream;
import com.itextpdf.test.ExtendedITextTest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class FilterUtilTest extends ExtendedITextTest {

    private static final int MAX_DECOMPRESSED_SIZE = 1024 * 1024;
    private static final ImageMemoryLimit TEST_MEMORY_LIMIT = new ImageMemoryLimit(MAX_DECOMPRESSED_SIZE);

    @Test
    public void emptyFlateDecodeTest() {
        Assertions.assertArrayEquals(new byte[0], FilterUtil.flateDecode(new byte[0]));
    }

    @Test
    public void legacyFlateDecodeTest() throws java.io.IOException {
        byte[] compressed = compressZeros(32);
        byte[] truncated = Arrays.copyOf(compressed, compressed.length - 1);
        Assertions.assertArrayEquals(new byte[32], FilterUtil.flateDecode(truncated));
    }

    @Test
    public void inflateDataTest() throws java.io.IOException {
        byte[] compressed = compressZeros(5);
        byte[] inflated = new byte[5];
        FilterUtil.inflateData(compressed, inflated);
        Assertions.assertArrayEquals(new byte[5], inflated);
    }

    @Test
    public void inflateDataRejectsMalformedDataTest() {
        Assertions.assertEquals(IoExceptionMessageConstant.CANNOT_INFLATE_TIFF_IMAGE,
                Assertions.assertThrows(IOException.class,
                        () -> FilterUtil.inflateData(new byte[] {1, 2, 3}, new byte[5])).getMessage());
    }

    @Test
    public void inflaterInputStreamDispatchesDataTest() throws java.io.IOException {
        byte[] compressed = compressZeros(17);
        try (InputStream inflater = FilterUtil.getInflaterInputStream(new ByteArrayInputStream(compressed))) {
            Assertions.assertArrayEquals(new byte[17], StreamUtil.inputStreamToArray(inflater));
        }
    }

    @Test
    public void explicitQuotaIsSharedTest() throws java.io.IOException {
        byte[] compressed = compressZeros(32);
        ImageMemoryQuota quota = new ImageMemoryQuota(compressed.length, new ImageMemoryLimit(10_000));
        long before = quota.getUsedSize();
        Assertions.assertArrayEquals(new byte[32], FilterUtil.flateDecode(compressed, true, quota));
        long afterFirst = quota.getUsedSize();
        Assertions.assertArrayEquals(new byte[32], FilterUtil.flateDecode(compressed, true, quota));
        Assertions.assertTrue(quota.getUsedSize() > afterFirst);
        Assertions.assertTrue(afterFirst > before);
    }

    @Test
    public void malformedFlateWithSmallQuotaTest() throws java.io.IOException {
        byte[] compressed = compressZeros(1);
        Assertions.assertThrows(IOException.class,
                () -> FilterUtil.flateDecode(compressed, true, new ImageMemoryQuota(1)));
    }

    @Test
    public void flateDecodeTest() throws java.io.IOException {
        byte[] expected = new byte[8192];
        byte[] compressed = compressZeros(expected.length);
        Assertions.assertArrayEquals(expected, FilterUtil.flateDecode(compressed, false,
                new ImageMemoryQuota(compressed.length, ImageMemoryLimit.DEFAULT)));
        Assertions.assertArrayEquals(expected, FilterUtil.flateDecode(compressed, true,
                new ImageMemoryQuota(compressed.length, ImageMemoryLimit.DEFAULT)));
    }

    @Test
    public void corruptedFlateDecodeTest() throws java.io.IOException {
        byte[] compressed = compressZeros(1024);
        byte[] truncated = Arrays.copyOf(compressed, compressed.length - 4);
        Assertions.assertNull(FilterUtil.flateDecode(truncated, true,
                new ImageMemoryQuota(truncated.length, ImageMemoryLimit.DEFAULT)));
        Assertions.assertArrayEquals(new byte[1024], FilterUtil.flateDecode(truncated, false,
                new ImageMemoryQuota(truncated.length, ImageMemoryLimit.DEFAULT)));
    }

    @Test
    public void flateDecodeAtLimitTest() throws java.io.IOException {
        byte[] compressed = compressZeros(256);
        ImageMemoryQuota quota = new ImageMemoryQuota(compressed.length, ImageMemoryLimit.DEFAULT);
        FilterUtil.flateDecode(compressed, true, quota);
        byte[] decoded = FilterUtil.flateDecode(compressed, true, quota);
        Assertions.assertNotNull(decoded);
        Assertions.assertEquals(256, decoded.length);
        Assertions.assertTrue(quota.getUsedSize() > compressed.length);
    }

    @Test
    public void strictFlateDecodeOverLimitTest() throws java.io.IOException {
        byte[] compressed = compressZeros(MAX_DECOMPRESSED_SIZE + 1);
        Assertions.assertEquals(MessageFormatUtil.format(
                IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT,
                TEST_MEMORY_LIMIT.getMaxAllocationSize()),
                Assertions.assertThrows(IOException.class,
                        () -> FilterUtil.flateDecode(compressed, true, new ImageMemoryQuota(MAX_DECOMPRESSED_SIZE))).getMessage());
    }

    @Test
    public void lenientFlateDecodeOverLimitTest() throws java.io.IOException {
        byte[] compressed = compressZeros(MAX_DECOMPRESSED_SIZE + 1);
        Assertions.assertEquals(MessageFormatUtil.format(
                IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT,
                TEST_MEMORY_LIMIT.getMaxAllocationSize()),
                Assertions.assertThrows(IOException.class,
                        () -> FilterUtil.flateDecode(compressed, false, new ImageMemoryQuota(MAX_DECOMPRESSED_SIZE))).getMessage());
    }

    @Test
    public void oversizedPngIccProfileTest() throws java.io.IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        PngWriter writer = new PngWriter(png);
        writer.writeHeader(1, 1, 8, 2);
        ByteArrayOutputStream profile = new ByteArrayOutputStream();
        profile.write(new byte[] {(byte) 'I', (byte) 'C', (byte) 'C', 0, 0});
        profile.write(compressZeros(MAX_DECOMPRESSED_SIZE + 1));
        writer.writeChunk("iCCP".getBytes(StandardCharsets.US_ASCII), profile.toByteArray());
        writer.writeChunk("IDAT".getBytes(StandardCharsets.US_ASCII), compressZeros(4));
        writer.writeEnd();

        Assertions.assertEquals(MessageFormatUtil.format(
                IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT,
                TEST_MEMORY_LIMIT.getMaxAllocationSize()),
                Assertions.assertThrows(IOException.class,
                        () -> ImageDataFactory.create(png.toByteArray(), TEST_MEMORY_LIMIT)).getMessage());
    }

    private static byte[] compressZeros(int size) throws java.io.IOException {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(compressed)) {
            byte[] buffer = new byte[8192];
            for (int remaining = size; remaining > 0; remaining -= Math.min(remaining, buffer.length)) {
                deflater.write(buffer, 0, Math.min(remaining, buffer.length));
            }
        }
        return compressed.toByteArray();
    }

}
