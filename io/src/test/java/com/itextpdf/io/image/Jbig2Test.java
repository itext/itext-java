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
import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.io.source.RandomAccessFileOrArray;
import com.itextpdf.io.source.RandomAccessSourceFactory;
import com.itextpdf.io.util.StreamUtil;
import com.itextpdf.io.util.UrlUtil;
import com.itextpdf.test.ExtendedITextTest;

import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

@Tag("UnitTest")
public class Jbig2Test extends ExtendedITextTest {

    private static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/io/image/Jbig2Test/";

    @Test
    public void readingJbigBytesTest() throws IOException {
        try (InputStream is = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "image.jb2")) {
            byte[] inputImage = StreamUtil.inputStreamToArray(is);
            ImageData imageData = ImageDataFactory.createJbig2(inputImage, 1);
            Assertions.assertEquals(100, (int)imageData.getHeight());
            Assertions.assertEquals(100, (int)imageData.getWidth());
            Assertions.assertNull(imageData.getUrl());
            Assertions.assertEquals(1, ((Jbig2ImageData) imageData).getPage());
        }
    }

    @Test
    public void readingJbigExplicitLimitBytesTest() throws IOException {
        byte[] bytes;
        try (InputStream is = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "image.jb2")) {
            bytes = StreamUtil.inputStreamToArray(is);
        }
        ImageMemoryLimit limits = new ImageMemoryLimit(1024 * 1024);
        ImageData imageData = ImageDataFactory.createJbig2(bytes, 1, limits);
        Assertions.assertEquals(limits.getMaxAllocationSize(), imageData.getImageMemoryQuota().getMaxSize());
    }

    @Test
    public void invalidPageLowLimitTest() throws IOException {
        byte[] bytes;
        try (InputStream is = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "image.jb2")) {
            bytes = StreamUtil.inputStreamToArray(is);
        }
        Assertions.assertThrows(IllegalArgumentException.class, () -> ImageDataFactory.createJbig2(bytes, 0));
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> ImageDataFactory.createJbig2(bytes, 1, new ImageMemoryLimit(1)));
    }

    @Test
    public void getNumberOfPagesFromBytesTest() throws IOException {
        byte[] bytes;
        try (InputStream is = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "image.jb2")) {
            bytes = StreamUtil.inputStreamToArray(is);
        }
        Assertions.assertEquals(1, Jbig2ImageData.getNumberOfPages(bytes));
    }

    @Test
    public void getNumberOfPagesFromRandomAccessFileTest() throws IOException {
        byte[] bytes;
        try (InputStream is = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "image.jb2")) {
            bytes = StreamUtil.inputStreamToArray(is);
        }
        RandomAccessFileOrArray raf = new RandomAccessFileOrArray(
                new RandomAccessSourceFactory().createSource(bytes));
        Assertions.assertEquals(1, Jbig2ImageData.getNumberOfPages(raf));
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = IoLogMessageConstant.IMAGE_HAS_JBIG2DECODE_FILTER))
    public void jbig2ImageCannotBeInlineTest() throws IOException {
        ImageData imageData = ImageDataFactory.createJbig2(UrlUtil.toURL(SOURCE_FOLDER + "image.jb2"), 1);
        Assertions.assertFalse(imageData.canImageBeInline());
    }

    @Test
    public void readingJbigUrlTest() throws IOException {
        ImageData imageData = ImageDataFactory.createJbig2(UrlUtil.toURL(SOURCE_FOLDER + "image.jb2"), 1);
        Assertions.assertEquals("JBIG2Decode", imageData.getFilter());
        Assertions.assertEquals(1, imageData.getBpc());
        Assertions.assertNotNull(imageData.getUrl());
    }

    @Test
    public void readingJbigExplicitLimitUrlTest() throws IOException {
        ImageMemoryLimit limits = new ImageMemoryLimit(1024 * 1024);
        ImageData imageData = ImageDataFactory.createJbig2(UrlUtil.toURL(SOURCE_FOLDER + "image.jb2"), 1, limits);
        Assertions.assertEquals(limits.getMaxAllocationSize(), imageData.getImageMemoryQuota().getMaxSize());
    }

    @Test
    public void creatingJbigUrlTest() throws IOException {
        ImageData imageData = ImageDataFactory.create(UrlUtil.toURL(SOURCE_FOLDER + "image.jb2"));
        Assertions.assertTrue(imageData instanceof Jbig2ImageData);
        Assertions.assertEquals(1, ((Jbig2ImageData) imageData).getPage());
    }

    @Test
    public void creatingJbigUrlBytesTest() throws IOException {
        String imageFilePath = SOURCE_FOLDER + "image.jb2";
        ImageData imageDataFromUrl = ImageDataFactory.create(UrlUtil.toURL(imageFilePath));
        try (InputStream fis = FileUtil.getInputStreamForFile(imageFilePath)) {
            byte[] imageBytes = StreamUtil.inputStreamToArray(fis);
            ImageData imageDataFromBytes = ImageDataFactory.create(imageBytes);
            Assertions.assertArrayEquals(imageDataFromBytes.getData(), imageDataFromUrl.getData());
        }
    }

}
