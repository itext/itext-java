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

import com.itextpdf.io.util.StreamUtil;
import com.itextpdf.io.util.UrlUtil;
import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.test.ExtendedITextTest;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

@Tag("UnitTest")
public class ImageDataFactoryTest extends ExtendedITextTest {

    private static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/io/image/ImageDataFactoryTest/";
    private static final String IMAGE_NAME = "image";

    @Test
    public void getColorEncodingComponentsNumberTest() {
        byte data[] = new byte[1];
        ImageData raw = ImageDataFactory.create(1, 1, 1, 8, data, null);

        Assertions.assertEquals(1, raw.getColorEncodingComponentsNumber());
    }

    @Test
    public void setColorEncodingComponentsNumberTest() {
        byte data[] = new byte[1];
        ImageData raw = ImageDataFactory.create(1, 1, 1, 8, data, null);
        raw.setColorEncodingComponentsNumber(3);

        Assertions.assertEquals(3, raw.getColorEncodingComponentsNumber());
    }

    @Test
    public void getColorEncodingComponentsNumberCCITTTest() {
        byte data[] = new byte[1];
        ImageData raw = ImageDataFactory.create(1, 1, false, 0x100, 1, data, null);

        Assertions.assertEquals(1, raw.getColorEncodingComponentsNumber());
    }

    @Test
    public void imageTypeSupportUnknownFileTest() throws IOException {
        testImageTypeSupport(UrlUtil.toURL(SOURCE_FOLDER + IMAGE_NAME + ".txt"), false);
    }

    @Test
    public void imageTypeSupportNullSourceTest() {
        Assertions.assertFalse(ImageDataFactory.isSupportedType((byte[]) null));
        Assertions.assertFalse(ImageDataFactory.isSupportedType((URL) null));
    }

    @Test
    public void createRawImageWithLimitTest() {
        byte[] data = new byte[] {1, 2, 3};
        ImageMemoryLimit limits = new ImageMemoryLimit(100);

        ImageData image = ImageDataFactory.createRawImage(data, limits);

        Assertions.assertTrue(image.isRawImage());
        Assertions.assertSame(data, image.getData());
        Assertions.assertEquals(ImageType.RAW, image.getOriginalType());
    }

    @Test
    public void createRawImageWithSharedQuotaTest() {
        ImageMemoryQuota quota = new ImageMemoryQuota(100);
        byte[] data = new byte[] {1, 2};

        ImageData image = ImageDataFactory.createRawImage(data, quota);

        Assertions.assertTrue(image.isRawImage());
        Assertions.assertSame(data, image.getData());
        Assertions.assertEquals(100, quota.getMaxSize());
        Assertions.assertEquals(0, quota.getUsedSize());
    }

    @Test
    public void createCcittImageTest() {
        byte[] data = new byte[] {1, 2};
        int[] transparency = new int[] {0, 1};

        ImageData image = ImageDataFactory.create(10, 20, true, RawImageData.CCITTG4,
                RawImageData.CCITT_BLACKIS1, data, transparency);

        Assertions.assertEquals(ImageType.RAW, image.getOriginalType());
        Assertions.assertEquals(10, image.getWidth());
        Assertions.assertEquals(20, image.getHeight());
        Assertions.assertEquals(RawImageData.CCITTG4, ((RawImageData) image).getTypeCcitt());
        Assertions.assertEquals(RawImageData.CCITT_BLACKIS1, image.getColorEncodingComponentsNumber());
        Assertions.assertArrayEquals(transparency, image.getTransparency());
    }

    @Test
    public void createCcittImageRejectsInvalidArgumentsTest() {
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.create(1, 1, false, 0x100, 1, new byte[1], new int[] {0}));
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.create(1, 1, false, 0x200, 1, new byte[1], null));
    }

    @Test
    public void createRawImageRejectsInvalidArgumentsTest() {
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.create(1, 1, 2, 8, new byte[1], new int[] {0, 1}));
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.create(1, 1, 1, 3, new byte[1], null));
    }

    @Test
    public void createBmpRejectsWrongImageTypeTest() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ImageDataFactory.createBmp(new byte[8], false));
    }

    @Test
    public void createImageFromUrlWithLimitTest() throws IOException {
        URL url = UrlUtil.toURL(SOURCE_FOLDER + IMAGE_NAME + ".gif");
        ImageMemoryLimit limits = new ImageMemoryLimit(200 * 1024 * 1024);

        ImageData image = ImageDataFactory.create(url, limits);

        Assertions.assertEquals(ImageType.GIF, image.getOriginalType());
        Assertions.assertEquals(limits.getMaxAllocationSize(), image.getImageMemoryQuota().getMaxSize());
    }

    @Test
    public void imageDataStateAccessorsTest() throws IOException {
        ImageData image = ImageDataFactory.createRawImage(new byte[] {1});
        URL url = UrlUtil.toURL(SOURCE_FOLDER + IMAGE_NAME + ".gif");
        int[] transparency = new int[] {1, 2};
        float[] decode = new float[] {0, 1};
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("key", "value");

        image.setUrl(url);
        image.setTransparency(transparency);
        image.setInverted(true);
        image.setRotation(1.5f);
        image.setDpi(72, 144);
        image.setColorTransform(0);
        image.setDeflated(true);
        image.setWidth(10);
        image.setHeight(20);
        image.setBpc(8);
        image.setInterpolation(true);
        image.setXYRatio(1.25f);
        image.setImageAttributes(attributes);
        image.setFilter("FlateDecode");
        image.setDecode(decode);

        Assertions.assertSame(url, image.getUrl());
        Assertions.assertSame(transparency, image.getTransparency());
        Assertions.assertTrue(image.isInverted());
        Assertions.assertEquals(1.5f, image.getRotation());
        Assertions.assertEquals(72, image.getDpiX());
        Assertions.assertEquals(144, image.getDpiY());
        Assertions.assertEquals(0, image.getColorTransform());
        Assertions.assertTrue(image.isDeflated());
        Assertions.assertEquals(10, image.getWidth());
        Assertions.assertEquals(20, image.getHeight());
        Assertions.assertEquals(8, image.getBpc());
        Assertions.assertTrue(image.isInterpolation());
        Assertions.assertEquals(1.25f, image.getXYRatio());
        Assertions.assertSame(attributes, image.getImageAttributes());
        Assertions.assertEquals("FlateDecode", image.getFilter());
        Assertions.assertSame(decode, image.getDecode());
        Assertions.assertNotNull(image.getImageMemoryQuota());
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = IoLogMessageConstant.IMAGE_HAS_MASK))
    public void imageMaskAndInlineStateTest() {
        ImageData image = ImageDataFactory.createRawImage(new byte[] {1});
        image.setColorEncodingComponentsNumber(1);
        Assertions.assertFalse(image.isMask());
        Assertions.assertTrue(image.canBeMask());
        Assertions.assertTrue(image.canImageBeInline());

        ImageData softMask = ImageDataFactory.createRawImage(new byte[] {1});
        softMask.setColorEncodingComponentsNumber(1);
        softMask.setBpc(8);
        softMask.makeMask();
        Assertions.assertTrue(softMask.isMask());
        Assertions.assertTrue(softMask.isSoftMask());
        image.setImageMask(softMask);
        Assertions.assertSame(softMask, image.getImageMask());
        Assertions.assertFalse(image.canImageBeInline());
    }

    @Test
    public void imageMaskValidationTest() {
        ImageData image = ImageDataFactory.createRawImage(new byte[] {1});
        image.setColorEncodingComponentsNumber(1);
        ImageData notMask = ImageDataFactory.createRawImage(new byte[] {1});

        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> image.setImageMask(notMask));
        image.makeMask();
        Assertions.assertTrue(image.isMask());
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> image.setImageMask(notMask));
    }

    @Test
    public void imageTypeSupportGifFileTest() throws IOException {
        testImageTypeSupport(UrlUtil.toURL(SOURCE_FOLDER + IMAGE_NAME + ".gif"), true);
    }

    @Test
    public void imageTypeSupportJpegFileTest() throws IOException {
        testImageTypeSupport(UrlUtil.toURL(SOURCE_FOLDER + IMAGE_NAME + ".jpg"), true);
    }

    @Test
    public void imageTypeSupportTiffFileTest() throws IOException {
        testImageTypeSupport(UrlUtil.toURL(SOURCE_FOLDER + IMAGE_NAME + ".tiff"), true);
    }

    @Test
    public void imageTypeSupportWmfTypeTest() {
        Assertions.assertFalse(ImageDataFactory.isSupportedType(ImageType.WMF));
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = WebPLogMessageConstant.WEBP_NOT_FOUND))
    public void isWebPSupportedTypeTest() {
        Assertions.assertFalse(ImageDataFactory.isSupportedType(ImageType.WEBP));
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = WebPLogMessageConstant.WEBP_NOT_FOUND))
    public void readWebPImageTest() {
        byte[] webpImageDummy = new byte[]{(byte) 'R', (byte) 'I', (byte) 'F', (byte) 'F',
                0x00, 0x00, 0x00, 0x00, (byte) 'W', (byte) 'E', (byte) 'B', (byte) 'P', 0};
        ImageData imageData = ImageDataFactory.createWebP(webpImageDummy);
        Assertions.assertNull(imageData);
    }

    private void testImageTypeSupport(URL location, boolean expectedResult) throws IOException {
        Assertions.assertEquals(expectedResult, ImageDataFactory.isSupportedType(location));
        try (InputStream inputStream = UrlUtil.get(location)) {
            Assertions.assertEquals(expectedResult, ImageDataFactory.isSupportedType(StreamUtil.inputStreamToArray(inputStream)));
        }
    }
}
