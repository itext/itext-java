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

import com.itextpdf.commons.utils.FileUtil;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.util.StreamUtil;
import com.itextpdf.io.util.UrlUtil;
import com.itextpdf.test.ExtendedITextTest;

import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

@Tag("UnitTest")
public class BmpTest extends ExtendedITextTest {

    public static final String sourceFolder = "./src/test/resources/com/itextpdf/io/image/";

    @Test
    public void openBmp1() throws IOException {
        ImageData img = ImageDataFactory.create(sourceFolder + "WP_20140410_001.bmp");
        Assertions.assertEquals(2592, img.getWidth(), 0);
        Assertions.assertEquals(1456, img.getHeight(), 0);
        Assertions.assertEquals(8, img.getBpc());
    }

    @Test
    public void openBmp2() throws IOException {
        // Test this a more specific entry point
        ImageData img = ImageDataFactory.createBmp(UrlUtil.toURL(sourceFolder + "WP_20140410_001_gray.bmp"), false);
        Assertions.assertEquals(2592, img.getWidth(), 0);
        Assertions.assertEquals(1456, img.getHeight(), 0);
        Assertions.assertEquals(8, img.getBpc());
    }

    @Test
    public void openBmp3() throws IOException {
        String imageFileName = sourceFolder + "WP_20140410_001_monochrome.bmp";
        try (InputStream fis = FileUtil.getInputStreamForFile(imageFileName)) {
            byte[] imageBytes = StreamUtil.inputStreamToArray(fis);
            // Test this a more specific entry point
            ImageData img = ImageDataFactory.createBmp(imageBytes, false);
            Assertions.assertEquals(2592, img.getWidth(), 0);
            Assertions.assertEquals(1456, img.getHeight(), 0);
            Assertions.assertEquals(1, img.getBpc());
        }
    }

    @Test
    public void open24BitBmpWithoutPalette() {
        ImageData image = ImageDataFactory.createBmp(createBmp(24), false);

        Assertions.assertEquals(1, image.getWidth(), 0);
        Assertions.assertEquals(1, image.getHeight(), 0);
        Assertions.assertEquals(8, image.getBpc());
    }

    @Test
    public void openIndexedBmpWithoutPalette() {
        com.itextpdf.io.exceptions.IOException exception = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.createBmp(createBmp(8), false));
        Assertions.assertEquals(IoExceptionMessageConstant.INCOMPLETE_PALETTE, exception.getMessage());
    }

    @Test
    public void openTopDown24BitBmpWithDpiTest() {
        byte[] bmp = createBmp(2, -2, 24, 0, 70);
        writeInt(bmp, 38, 11811);
        writeInt(bmp, 42, 11811);
        // Top-down rows: blue, white, then red, green (BMP stores BGR).
        bmp[70] = 0;
        bmp[71] = 0;
        bmp[72] = (byte) 255;
        bmp[73] = (byte) 255;
        bmp[74] = (byte) 255;
        bmp[75] = (byte) 255;
        bmp[76] = 0;
        bmp[77] = 0;
        bmp[78] = (byte) 255;
        bmp[79] = 0;
        bmp[80] = (byte) 255;
        bmp[81] = 0;

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(2, image.getWidth(), 0);
        Assertions.assertEquals(2, image.getHeight(), 0);
        Assertions.assertEquals(300, image.getDpiX());
        Assertions.assertEquals(300, image.getDpiY());
        Assertions.assertEquals(12, image.getData().length);
    }

    @Test
    public void open16BitBitfieldsBmpTest() {
        byte[] bmp = createBmp(1, 1, 16, 3, 68);
        writeInt(bmp, 54, 0x7C00);
        writeInt(bmp, 58, 0x03E0);
        writeInt(bmp, 62, 0x001F);
        writeShort(bmp, 68, 0x7C00);

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(1, image.getWidth(), 0);
        Assertions.assertEquals(1, image.getHeight(), 0);
        Assertions.assertEquals(0, image.getData()[0]);
    }

    @Test
    public void openBmpWithInvalidMagicValueTest() {
        byte[] bmp = createBmp(24);
        bmp[0] = (byte) 'X';

        IllegalArgumentException exception = Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> ImageDataFactory.createBmp(bmp, false));

        Assertions.assertEquals("BMP image expected.", exception.getMessage());
    }

    @Test
    public void openBmpWithInvalidCompressionTest() {
        byte[] bmp = createBmp(1, 1, 8, 99, 58);

        com.itextpdf.io.exceptions.IOException exception = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.createBmp(bmp, false));

        Assertions.assertEquals(IoExceptionMessageConstant.INVALID_BMP_FILE_COMPRESSION, exception.getMessage());
    }

    @Test
    public void bmpByteArrayAndUrlConstructorsTest() throws Exception {
        byte[] bmp = createBmp(24);
        ImageData byteImage = ImageDataFactory.createBmp(bmp, false);
        ImageData urlImage = ImageDataFactory.createBmp(UrlUtil.toURL(sourceFolder + "WP_20140410_001.bmp"), false);

        Assertions.assertEquals(ImageType.BMP, byteImage.getOriginalType());
        Assertions.assertFalse(((BmpImageData) byteImage).isNoHeader());
        Assertions.assertEquals(ImageType.BMP, urlImage.getOriginalType());
        Assertions.assertFalse(((BmpImageData) urlImage).isNoHeader());
        Assertions.assertNotNull(urlImage.getData());
    }

    @Test
    public void bmpNoHeaderByteArrayTest() {
        byte[] withHeader = createBmp(24);
        byte[] withoutHeader = java.util.Arrays.copyOfRange(withHeader, 14, withHeader.length);

        ImageData image = ImageDataFactory.createBmp(withoutHeader, true);

        Assertions.assertTrue(((BmpImageData) image).isNoHeader());
        Assertions.assertEquals(1, image.getWidth(), 0);
        Assertions.assertEquals(1, image.getHeight(), 0);
    }

    @Test
    public void bmpExplicitMemoryLimitTest() throws Exception {
        ImageMemoryLimit limits = new ImageMemoryLimit(512 * 1024 * 1024);

        ImageData byteImage = ImageDataFactory.createBmp(createBmp(24), false, limits);
        ImageData urlImage = ImageDataFactory.createBmp(UrlUtil.toURL(sourceFolder + "WP_20140410_001.bmp"), false, limits);

        Assertions.assertEquals(limits.getMaxAllocationSize(), byteImage.getImageMemoryQuota().getMaxSize());
        Assertions.assertEquals(limits.getMaxAllocationSize(), urlImage.getImageMemoryQuota().getMaxSize());
    }

    @Test
    public void bmpLowExplicitMemoryLimitTest() {
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.createBmp(createBmp(24), false, new ImageMemoryLimit(1)));
    }

    @Test
    public void openRle8BmpTest() {
        byte[] bmp = createBmp(2, 1, 8, 1, 1078);
        // Palette entries are BGRA; leave them black and encode two pixels with value 1.
        bmp[1078] = 2;
        bmp[1079] = 1;
        bmp[1080] = 0;
        bmp[1081] = 1;

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(2, image.getWidth(), 0);
        Assertions.assertEquals(1, image.getHeight(), 0);
        Assertions.assertEquals(8, image.getBpc());
        Assertions.assertEquals(2, image.getData().length);
    }

    @Test
    public void openRle4BmpTest() {
        byte[] bmp = createBmp(2, 1, 4, 2, 118);
        bmp[118] = 2;
        bmp[119] = 0x12;
        bmp[120] = 0;
        bmp[121] = 1;

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(2, image.getWidth(), 0);
        Assertions.assertEquals(1, image.getHeight(), 0);
        Assertions.assertEquals(4, image.getBpc());
        Assertions.assertEquals(1, image.getData().length);
    }

    @Test
    public void open32BitBmpTest() {
        byte[] bmp = createBmp(1, 1, 32, 0, 54);
        writeInt(bmp, 54, 0x00112233);

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(1, image.getWidth(), 0);
        Assertions.assertEquals(1, image.getHeight(), 0);
        Assertions.assertEquals(3, image.getData().length);
    }

    @Test
    public void openBmpMalformedHeaderTest() {
        byte[] bmp = createBmp(24);
        bmp[0] = (byte) 'X';

        BmpImageData image = new BmpImageData(bmp, false);
        com.itextpdf.io.exceptions.IOException exception = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> BmpImageHelper.processImage(image));

        Assertions.assertEquals(IoExceptionMessageConstant.INVALID_MAGIC_VALUE_FOR_BMP_FILE_MUST_BE_BM,
                exception.getMessage());
    }

    @Test
    public void openBmpUnsupportedHeaderTest() {
        byte[] bmp = createBmp(24);
        writeInt(bmp, 14, 124);

        Assertions.assertThrows(RuntimeException.class, () -> ImageDataFactory.createBmp(bmp, false));
    }

    @Test
    public void openBmpV3BitfieldsWithAlphaMaskTest() {
        byte[] bmp = createBmpWithHeader(1, 1, 32, 3, 56, 74);
        writeInt(bmp, 54, 0x00FF0000);
        writeInt(bmp, 58, 0x0000FF00);
        writeInt(bmp, 62, 0x000000FF);
        writeInt(bmp, 66, -16777216);
        writeInt(bmp, 70, 0x00112233);

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertArrayEquals(new byte[] {0x11, 0x22, 0x33}, image.getData());
    }

    @Test
    public void openBmpV4Srgb16BitTest() {
        byte[] bmp = createBmpWithHeader(1, 1, 16, 0, 108, 122);
        writeInt(bmp, 54, 0);
        writeInt(bmp, 58, 0);
        writeInt(bmp, 62, 0);
        writeInt(bmp, 66, 0);
        writeInt(bmp, 70, 1);
        writeShort(bmp, 122, 0x7C00);

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(1, image.getWidth(), 0);
        Assertions.assertEquals(3, image.getData().length);
    }

    @Test
    public void openBmpV4CalibratedColorSpaceIsNotSupportedTest() {
        byte[] bmp = createBmpWithHeader(1, 1, 24, 0, 108, 112);
        writeInt(bmp, 70, 0);

        Assertions.assertThrows(RuntimeException.class, () -> ImageDataFactory.createBmp(bmp, false));
    }

    @Test
    public void openRle8EscapeModesTest() {
        byte[] bmp = createBmp(3, 2, 8, 1, 1078);
        byte[] rle = {0, 3, 1, 2, 3, 0, 0, 0, 0, 1};
        System.arraycopy(rle, 0, bmp, 1078, rle.length);
        writeInt(bmp, 34, rle.length);

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(3, image.getWidth(), 0);
        Assertions.assertEquals(2, image.getHeight(), 0);
        Assertions.assertEquals(6, image.getData().length);
    }

    @Test
    public void openRle4DeltaModeTest() {
        byte[] bmp = createBmp(4, 2, 4, 2, 118);
        byte[] rle = {0, 2, 1, 0, 0, 4, 0x12, 0x34, 0, 1};
        System.arraycopy(rle, 0, bmp, 118, rle.length);
        writeInt(bmp, 34, rle.length);

        ImageData image = ImageDataFactory.createBmp(bmp, false);

        Assertions.assertEquals(4, image.getWidth(), 0);
        Assertions.assertEquals(2, image.getHeight(), 0);
        Assertions.assertEquals(4, image.getBpc());
    }

    private static byte[] createBmpWithHeader(int width, int height, int bitsPerPixel, int compression,
            int headerSize, int bitmapOffset) {
        byte[] bmp = new byte[Math.max(bitmapOffset + 16, 122)];
        bmp[0] = (byte) 'B';
        bmp[1] = (byte) 'M';
        writeInt(bmp, 2, bmp.length);
        writeInt(bmp, 10, bitmapOffset);
        writeInt(bmp, 14, headerSize);
        writeInt(bmp, 18, width);
        writeInt(bmp, 22, height);
        writeShort(bmp, 26, 1);
        writeShort(bmp, 28, bitsPerPixel);
        writeInt(bmp, 30, compression);
        writeInt(bmp, 34, bmp.length - bitmapOffset);
        return bmp;
    }

    private static byte[] createBmp(int bitsPerPixel) {
        return java.util.Arrays.copyOf(createBmp(1, 1, bitsPerPixel, 0, 54), 58);
    }

    private static byte[] createBmp(int width, int height, int bitsPerPixel, int compression, int bitmapOffset) {
        byte[] bmp = new byte[Math.max(bitmapOffset + 16, 70)];
        bmp[0] = (byte) 'B';
        bmp[1] = (byte) 'M';
        writeInt(bmp, 2, bmp.length);
        writeInt(bmp, 10, bitmapOffset);
        writeInt(bmp, 14, 40);
        writeInt(bmp, 18, width);
        writeInt(bmp, 22, height);
        writeShort(bmp, 26, 1);
        writeShort(bmp, 28, bitsPerPixel);
        writeInt(bmp, 30, compression);
        writeInt(bmp, 34, bmp.length - bitmapOffset);
        return bmp;
    }


    private static void writeShort(byte[] bytes, int offset, int value) {
        bytes[offset] = (byte) value;
        bytes[offset + 1] = (byte) (value >>> 8);
    }

    private static void writeInt(byte[] bytes, int offset, int value) {
        writeShort(bytes, offset, value);
        writeShort(bytes, offset + 2, value >>> 16);
    }
}
