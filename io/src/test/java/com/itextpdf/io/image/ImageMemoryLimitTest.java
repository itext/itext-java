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
import com.itextpdf.io.codec.PngWriter;
import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.source.DeflaterOutputStream;
import com.itextpdf.io.util.FilterUtil;
import com.itextpdf.io.util.StreamUtil;
import com.itextpdf.test.ExtendedITextTest;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("UnitTest")
public class ImageMemoryLimitTest extends ExtendedITextTest {
    private static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/io/image/";
    private static final ImageType[] IMAGE_TYPES = {ImageType.JPEG, ImageType.PNG, ImageType.GIF, ImageType.BMP,
            ImageType.TIFF, ImageType.WMF, ImageType.PS, ImageType.JPEG2000, ImageType.JBIG2, ImageType.RAW,
            ImageType.WEBP, ImageType.NONE};

    @Test
    public void invalidLimitTest() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new ImageMemoryLimit(0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new ImageMemoryLimit(-1));
        Assertions.assertDoesNotThrow(() -> new ImageMemoryLimit(Integer.MAX_VALUE));
        Assertions.assertDoesNotThrow(() -> new ImageMemoryLimit(200 * 1024 * 1024 - 1));
        Assertions.assertDoesNotThrow(() -> new ImageMemoryLimit(100));
    }

    @Test
    public void unlimitedLimitTest() {
        Assertions.assertEquals(Long.MAX_VALUE, ImageMemoryLimit.UNLIMITED.getMaxAllocationSize());
        ImageMemoryQuota quota = new ImageMemoryQuota(1, ImageMemoryLimit.UNLIMITED);
        Assertions.assertEquals(Long.MAX_VALUE, quota.getMaxSize());
        Assertions.assertDoesNotThrow(() -> quota.acquireMemory(Integer.MAX_VALUE));
    }

    @Test
    public void fiveGigabyteLimitAndLongAccountingTest() {
        long fiveGigabytes = 5L * 1024 * 1024 * 1024;
        ImageMemoryLimit settings = new ImageMemoryLimit(fiveGigabytes);
        ImageMemoryQuota quota = new ImageMemoryQuota(settings.getMaxAllocationSize());

        Assertions.assertEquals(fiveGigabytes, settings.getMaxAllocationSize());
        Assertions.assertEquals(fiveGigabytes, quota.getMaxSize());
        quota.acquireMemory(Integer.MAX_VALUE);
        quota.acquireMemory(1L * 1024 * 1024 * 1024);
        Assertions.assertEquals(Integer.MAX_VALUE + 1L * 1024 * 1024 * 1024, quota.getUsedSize());
    }

    @ParameterizedTest
    @MethodSource("pngFormatAwareBoundaryData")
    public void pngFormatAwareBoundaryTest(int colorType, int bitDepth, int components) throws Exception {
        int expanded = (((32 * bitDepth * components + 7) / 8) + 1) * 32;
        byte[] bytes = png(32, 32, colorType, bitDepth, expanded);
        ImageMemoryLimit limits =  ImageMemoryLimit.DEFAULT;
        ImageData image = ImageDataFactory.create(bytes, limits);
        Assertions.assertEquals(32, image.getWidth());
        Assertions.assertEquals(new ImageMemoryQuota(bytes.length, limits, ImageType.PNG).getMaxSize(),
                image.getImageMemoryQuota().getMaxSize());
        if (image.getImageMask() != null) {
            Assertions.assertSame(image.getImageMemoryQuota(), image.getImageMask().getImageMemoryQuota());
        }
        Assertions.assertEquals(32, ImageDataFactory.create(bytes,
                ImageMemoryLimit.DEFAULT).getWidth());
        Assertions.assertEquals(32, ImageDataFactory.createPng(bytes, limits).getHeight());
    }

    @ParameterizedTest
    @MethodSource("imageMemoryScaleCoefficientGroupsData")
    public void imageMemoryScaleCoefficientGroupsTest(ImageType imageType, int expectedCoefficient) {
        Assertions.assertEquals(expectedCoefficient, ImageMemoryLimit.getMemoryScaleCoefficient(imageType));
    }

    @ParameterizedTest
    @MethodSource("colorTypePngData")
    public void sixMegapixelPngTest(int colorType) throws Exception {
        int components = colorType == 2 ? 3 : 1;
        byte[] bytes = png(3000, 2000, colorType, 8, (3000 * components + 1) * 2000);
        Assertions.assertEquals(3000, ImageDataFactory.create(bytes,
                new ImageMemoryLimit(1024 * 1024 * 1024)).getWidth());
    }

    @Test
    public void encodedSizeMultiplierLimitsValidPngTest() throws Exception {
        byte[] bytes = png(2000, 2000, 2, 16, 12001 * 2000);
        Assertions.assertEquals(2000, ImageDataFactory.create(bytes, new ImageMemoryLimit(1024 * 1024 * 1024)).getWidth());
        ImageMemoryLimit larger = new ImageMemoryLimit(1024 * 1024 * 1024);
        Assertions.assertEquals(2000, ImageDataFactory.create(bytes, larger).getWidth());
        Assertions.assertEquals(2000, ImageDataFactory.create(bytes, new ImageMemoryLimit(1024 * 1024 * 1024)).getWidth());
    }

    @Test
    public void packedBmpTest() throws Exception {
        int width = 33;
        int height = 32;
        ByteArrayOutputStream bmp = new ByteArrayOutputStream(62 + 256);
        bmp.write('B');
        bmp.write('M');
        writeIntLittleEndian(bmp, 62 + 256);
        writeIntLittleEndian(bmp, 0);
        writeIntLittleEndian(bmp, 62);
        writeIntLittleEndian(bmp, 40);
        writeIntLittleEndian(bmp, width);
        writeIntLittleEndian(bmp, height);
        writeShortLittleEndian(bmp, 1);
        writeShortLittleEndian(bmp, 1);
        writeIntLittleEndian(bmp, 0);
        writeIntLittleEndian(bmp, 256);
        writeIntLittleEndian(bmp, 0);
        writeIntLittleEndian(bmp, 0);
        writeIntLittleEndian(bmp, 2);
        writeIntLittleEndian(bmp, 0);
        writeIntLittleEndian(bmp, 0);
        writeIntLittleEndian(bmp, 0x00ffffff);
        bmp.write(new byte[62 + 256 - bmp.size()]);
        Assertions.assertEquals(width, ImageDataFactory.create(bmp.toByteArray(),
                ImageMemoryLimit.DEFAULT).getWidth());
    }

    @Test
    public void tiffDirectoryAndRasterUseSettingsTest() throws Exception {
        ByteArrayOutputStream tiff = new ByteArrayOutputStream(98 + 2048);
        tiff.write('I');
        tiff.write('I');
        writeShortLittleEndian(tiff, 42);
        writeIntLittleEndian(tiff, 8);
        writeShortLittleEndian(tiff, 7);
        int[][] fields = {{256, 4, 64}, {257, 4, 32}, {258, 3, 8}, {262, 3, 1},
                {273, 4, 98}, {278, 4, 32}, {279, 4, 2048}};
        for (int[] field : fields) {
            writeShortLittleEndian(tiff, field[0]);
            writeShortLittleEndian(tiff, field[1]);
            writeIntLittleEndian(tiff, 1);
            writeIntLittleEndian(tiff, field[2]);
        }
        writeIntLittleEndian(tiff, 0);
        tiff.write(new byte[2048]);
        byte[] tiffBytes = tiff.toByteArray();
        Assertions.assertEquals(64, ImageDataFactory.create(tiffBytes, ImageMemoryLimit.DEFAULT).getWidth());
        Assertions.assertEquals(64, ImageDataFactory.create(tiffBytes,
                ImageMemoryLimit.DEFAULT).getWidth());
    }

    @Test
    public void flateUsesExplicitLimitTest() throws Exception {
        byte[] bytes = compressed(1025);
        Assertions.assertEquals(1025, FilterUtil.flateDecode(bytes, true,
                new ImageMemoryQuota()).length);
    }

    @Test
    public void customLimitIsExactAndIndependentOfImageTypeTest() {
        int customLimit = 100;
        ImageMemoryLimit limits = new ImageMemoryLimit(customLimit);
        for (ImageType imageType : IMAGE_TYPES) {
            ImageMemoryQuota quota = new ImageMemoryQuota(1, limits, imageType);
            Assertions.assertEquals(customLimit, quota.getMaxSize(), imageType.name());
        }
        Assertions.assertThrows(IOException.class, () -> new ImageMemoryQuota(101, limits));
    }

    @Test
    public void quotaCountBytesRejectsProductOverLimitTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(10);
        Assertions.assertThrows(IOException.class, () -> quota.acquireMemory(2, 6));
        Assertions.assertEquals(0, quota.getUsedSize());
    }

    @Test
    public void acquireMemoryRejectsSizeOutsideIntegerRangeTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(Long.MAX_VALUE);
        Assertions.assertThrows(IOException.class, () -> quota.acquireMemory((long) Integer.MAX_VALUE + 1));
        Assertions.assertThrows(IOException.class, () -> quota.acquireMemory(-1));
        Assertions.assertEquals(0, quota.getUsedSize());
    }

    @Test
    public void acquireMemoryRejectsOperandsOutsideIntegerRangeTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(Long.MAX_VALUE);
        Assertions.assertThrows(IOException.class,
                () -> quota.acquireMemory((long) Integer.MAX_VALUE + 1, 1));
        Assertions.assertThrows(IOException.class, () -> quota.acquireMemory(-1, 1));
        Assertions.assertThrows(IOException.class,
                () -> quota.acquireMemory(1, (long) Integer.MAX_VALUE + 1));
        Assertions.assertThrows(IOException.class, () -> quota.acquireMemory(1, -1));
        Assertions.assertEquals(0, quota.getUsedSize());
    }

    @Test
    public void quotaUsesOnlyConfiguredLimit() {
        Assertions.assertEquals(100, new ImageMemoryQuota(10, new ImageMemoryLimit(100)).getMaxSize());
        Assertions.assertEquals(200 * 1024 * 1024,
                new ImageMemoryQuota(10, ImageMemoryLimit.DEFAULT).getMaxSize());
        Assertions.assertThrows(IOException.class, () -> new ImageMemoryQuota(101, new ImageMemoryLimit(100)));
    }

    @Test
    public void allocationsShareOneCumulativeQuotaTest() {
        ImageMemoryLimit settings = ImageMemoryLimit.DEFAULT;
        ImageMemoryQuota quota = new ImageMemoryQuota(10, settings);
        quota.acquireMemory(40);
        quota.acquireMemory(25, 2);
        Assertions.assertEquals(100, quota.getUsedSize());
        Assertions.assertEquals(200 * 1024 * 1024, quota.getMaxSize());
        Assertions.assertEquals(10, new ImageMemoryQuota(10, settings).getUsedSize());
    }

    @Test
    public void repeatedReadsWithSharedSettingsHaveIndependentQuotasTest() throws Exception {
        byte[] bytes = png(8, 8, 6, 8, 33 * 8);
        ImageMemoryLimit settings =  ImageMemoryLimit.DEFAULT;
        ImageData first = ImageDataFactory.create(bytes, settings);
        ImageData second = ImageDataFactory.create(bytes, settings);
        Assertions.assertNotSame(first.getImageMemoryQuota(), second.getImageMemoryQuota());
        Assertions.assertEquals(first.getImageMemoryQuota().getUsedSize(), second.getImageMemoryQuota().getUsedSize());
        Assertions.assertSame(first.getImageMemoryQuota(), first.getImageMask().getImageMemoryQuota());
    }

    @Test
    public void metadataAndPixelsSharequotaTest() throws Exception {
        ImageMemoryLimit settings = new ImageMemoryLimit(512 * 1024 * 1024);
        Assertions.assertEquals(1, ImageDataFactory.create(pngWithProfiles(1), settings).getWidth());
        Assertions.assertEquals(1, ImageDataFactory.create(pngWithProfiles(2), settings).getWidth());
    }

    @ParameterizedTest
    @MethodSource("imageTypeMemorySpendData")
    public void imageTypeMemorySpendTest(String filename, int expectedMemorySpend) throws Exception {
        byte[] bytes = StreamUtil.inputStreamToArray(FileUtil.getInputStreamForFile(SOURCE_FOLDER + filename));
        ImageData image = ImageDataFactory.create(bytes);
        long memorySpend = image.getImageMemoryQuota().getUsedSize();
        if (filename.endsWith(".tif")) {
            // TIFF color images are re-compressed with the runtime's DEFLATE implementation.
            // The output is counted both while writing and when copying it with toByteArray().
            // Exclude both allocations because their sizes differ between Java and .NET.
            memorySpend -= 2L * image.getData().length;
        }
        Assertions.assertEquals(expectedMemorySpend, memorySpend);
    }

    @Test
    public void gifFramesShareQuotaTest() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(new byte[] {(byte) 'G',(byte) 'I',(byte) 'F',(byte) '8',(byte) '9',(byte) 'a', 1, 0, 1, 0, (byte) 128, 0, 0,
                0, 0, 0, (byte) 255, (byte) 255, (byte) 255});
        for (int i = 0; i < 8; ++i) {
            bytes.write(new byte[] {0x2c, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 0x44, 1, 0});
        }
        bytes.write(0x3b);
        byte[] source = bytes.toByteArray();
        GifImageData measured = ImageDataFactory.createGif(source);
        Assertions.assertEquals(8, measured.getFrames().size());
        for (ImageData frame : measured.getFrames()) {
            Assertions.assertSame(measured.getImageMemoryQuota(), frame.getImageMemoryQuota());
        }
        Assertions.assertEquals(8, ImageDataFactory.createGif(source,  ImageMemoryLimit.DEFAULT).getFrames().size());
        Assertions.assertEquals(8, ImageDataFactory.createGif(source,
                ImageMemoryLimit.DEFAULT).getFrames().size());
    }

    private static Iterable<Object[]> pngFormatAwareBoundaryData() {
        return Arrays.asList(
                new Object[]{0, 1, 1},
                new Object[]{0, 8, 1},
                new Object[]{0, 16, 1},
                new Object[]{2, 8, 3},
                new Object[]{2, 16, 3},
                new Object[]{4, 8, 2},
                new Object[]{6, 8, 4}
        );
    }

    private static Iterable<Object[]> imageMemoryScaleCoefficientGroupsData() {
        return Arrays.asList(
                new Object[]{ImageType.BMP, 10},
                new Object[]{ImageType.JPEG, 10},
                new Object[]{ImageType.JPEG2000, 10},
                new Object[]{ImageType.JBIG2, 10},
                new Object[]{ImageType.WMF, 10},
                new Object[]{ImageType.GIF, 300},
                new Object[]{ImageType.PNG, 300},
                new Object[]{ImageType.TIFF, 300},
                new Object[]{ImageType.WEBP, 6500},
                new Object[]{ImageType.NONE, 6500},
                new Object[]{ImageType.PS, 6500},
                new Object[]{ImageType.RAW, 6500}
        );
    }

    private static Iterable<Object[]> colorTypePngData() {
        return Arrays.asList(new Object[]{0}, new Object[]{2});
    }

    private static Iterable<Object[]> imageTypeMemorySpendData() {
        return Arrays.asList(
                new Object[]{"GifTest/image-2frames.gif", 17300},
                new Object[]{"WP_20140410_001.jpg", 1007247},
                new Object[]{"bee.jpc", 189730},
                new Object[]{"Jbig2Test/image.jb2", 443},
                new Object[]{"PngTest/rgb8Bpc.png", 17916},
                new Object[]{"TiffTest/WP_20140410_001.tif", 162810159}
        );
    }

    private static byte[] pngWithProfiles(int profiles) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PngWriter writer = new PngWriter(bytes);
        writer.writeHeader(1, 1, 8, 2);
        for (int i = 0; i < profiles; ++i) {
            ByteArrayOutputStream profile = new ByteArrayOutputStream();
            profile.write(new byte[] {(byte) 'I',(byte) 'C',(byte) 'C', 0, 0});
            profile.write(compressed(4096));
            writer.writeIccProfile(profile.toByteArray());
        }
        writer.writeData(new byte[4], 4);
        writer.writeEnd();
        return bytes.toByteArray();
    }

    private static byte[] png(int width, int height, int colorType, int bitDepth, int expanded) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PngWriter writer = new PngWriter(bytes);
        writer.writeHeader(width, height, bitDepth, colorType);
        writer.writeData(new byte[expanded], expanded);
        writer.writeEnd();
        return bytes.toByteArray();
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

    private static byte[] compressed(int size) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DeflaterOutputStream output = new DeflaterOutputStream(bytes);
        byte[] buffer = new byte[8192];
        for (int remaining = size; remaining > 0;) {
            int count = Math.min(remaining, buffer.length);
            output.write(buffer, 0, count);
            remaining -= count;
        }
        output.finish();
        return bytes.toByteArray();
    }
}
