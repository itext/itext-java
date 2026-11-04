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
package com.itextpdf.io.image;

import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.test.ExtendedITextTest;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("UnitTest")
public class ImageDecoderLimitsTest extends ExtendedITextTest {

    private static final String SOURCE_FOLDER =
            "./src/test/resources/com/itextpdf/io/image/ImageDecoderLimitsTest/";

    @ParameterizedTest
    @MethodSource("malformedHeaderData")
    public void malformedHeaderTest(String filename) throws java.io.IOException {
        byte[] data = read(filename);
        Assertions.assertThrows(IOException.class, () -> ImageDataFactory.create(data));
        Assertions.assertThrows(IOException.class, () -> ImageDataFactory.create(SOURCE_FOLDER + filename));
    }

    @Test
    public void truncatedJpeg2000HeaderTest() {
        byte[] data = {
                0, 0, 0, 12,(byte) 'j',(byte) 'P',(byte) ' ',(byte) ' ', 0x0d, 0x0a, (byte) 0x87, 0x0a,
                0, 0, 0
        };

        IOException exception = Assertions.assertThrows(IOException.class,
                () -> ImageDataFactory.createJpeg2000(data));
        Assertions.assertTrue(exception.getCause() instanceof java.io.EOFException);
    }

    @Test
    public void oversizedTiffStripTest() {
        byte[] data = tiffHeader(1, 2, Integer.MAX_VALUE);
        Assertions.assertThrows(IOException.class, () -> ImageDataFactory.create(data));
    }

    @Test
    public void pngWrappedPositiveSizeTest() throws java.io.IOException {
        byte[] data = read("png_oom.png");
        putInt(data, 16, 65536);
        putInt(data, 20, 65536);
        IOException exception = Assertions.assertThrows(IOException.class,
                () -> ImageDataFactory.create(data));
        Assertions.assertEquals(IoExceptionMessageConstant.PNG_IMAGE_EXCEPTION,
                exception.getMessage());
    }

    @Test
    public void bmpDimensionProductOverflowTest() throws java.io.IOException {
        byte[] data = read("bmp_oom.bmp");
        putIntLittleEndian(data, 18, 50_000);
        putIntLittleEndian(data, 22, 50_000);
        IOException exception = Assertions.assertThrows(IOException.class,
                () -> ImageDataFactory.create(data));
        Assertions.assertEquals(IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_INT_CALCULATION,
                exception.getMessage());
    }

    @Test
    public void bmpPaletteOverflowTest() throws java.io.IOException {
        byte[] data = read("bmp_oom.bmp");
        putIntLittleEndian(data, 18, 1);
        putIntLittleEndian(data, 22, 1);
        putIntLittleEndian(data, 10, Integer.MAX_VALUE);
        Assertions.assertThrows(IOException.class, () -> ImageDataFactory.create(data));
    }

    @Test
    public void tiffUnsignedCountTest() throws java.io.IOException {
        byte[] data = read("tiff_oom.tif");
        putIntLittleEndian(data, 14, -1);
        Assertions.assertThrows(IOException.class, () -> ImageDataFactory.create(data, true));
    }

    @Test
    public void jbig2TruncatedReferencesTest() throws java.io.IOException {
        byte[] data = read("jbig2_oom.jb2");
        putInt(data, 18, 0xe0000100);
        Assertions.assertThrows(IOException.class, () -> ImageDataFactory.create(data));
    }

    @Test
    public void invalidJpegSegmentLengthTest() throws java.io.IOException {
        byte[] data = read("jpeg_oob.jpg");
        data[4] = 0;
        data[5] = 1;
        Assertions.assertThrows(IOException.class, () -> ImageDataFactory.create(data));
    }

    private static Iterable<Object[]> malformedHeaderData() {
        return Arrays.asList(
                new Object[]{"bmp_oom.bmp"},
                new Object[]{"bmp_neg.bmp"},
                new Object[]{"gif_oom.gif"},
                new Object[]{"gif_neg.gif"},
                new Object[]{"png_oom.png"},
                new Object[]{"jbig2_oom.jb2"},
                new Object[]{"jbig2_neg.jb2"},
                new Object[]{"tiff_oom.tif"}
        );
    }

    private static byte[] read(String filename) throws java.io.IOException {
        return Files.readAllBytes(Paths.get(SOURCE_FOLDER + filename));
    }

    private static byte[] tiffHeader(int width, int height, int stripSize) {
        ByteArrayOutputStream header = new ByteArrayOutputStream(99);
        header.write('I');
        header.write('I');
        writeShortLittleEndian(header, 42);
        writeIntLittleEndian(header, 8);
        writeShortLittleEndian(header, 7);
        int[][] fields = {{256, 4, width}, {257, 4, height}, {258, 3, 8}, {262, 3, 1},
                {273, 4, 98}, {278, 4, 1}, {279, 4, stripSize}};
        for (int[] field : fields) {
            writeShortLittleEndian(header, field[0]);
            writeShortLittleEndian(header, field[1]);
            writeIntLittleEndian(header, 1);
            writeIntLittleEndian(header, field[2]);
        }
        writeIntLittleEndian(header, 0);
        return header.toByteArray();
    }

    private static void putInt(byte[] data, int offset, int value) {
        data[offset] = (byte) (value >>> 24);
        data[offset + 1] = (byte) (value >>> 16);
        data[offset + 2] = (byte) (value >>> 8);
        data[offset + 3] = (byte) value;
    }

    private static void putIntLittleEndian(byte[] data, int offset, int value) {
        data[offset] = (byte) value;
        data[offset + 1] = (byte) (value >>> 8);
        data[offset + 2] = (byte) (value >>> 16);
        data[offset + 3] = (byte) (value >>> 24);
    }

    private static void writeIntLittleEndian(ByteArrayOutputStream output, int value) {
        output.write(value);
        output.write(value >>> 8);
        output.write(value >>> 16);
        output.write(value >>> 24);
    }

    private static void writeShortLittleEndian(ByteArrayOutputStream output, int value) {
        output.write(value);
        output.write(value >>> 8);
    }
}
