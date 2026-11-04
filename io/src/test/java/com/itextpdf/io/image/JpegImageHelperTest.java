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
import com.itextpdf.commons.utils.FileUtil;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.io.util.StreamUtil;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.LogLevelConstants;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class JpegImageHelperTest extends ExtendedITextTest {
    public static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/io/image/";

    @Test
    public void processValidJpegSetsImageAttributesTest() throws IOException {
        try (InputStream fis = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "WP_20140410_001.jpg")) {
            ImageData image = ImageDataFactory.createJpeg(StreamUtil.inputStreamToArray(fis));

            Assertions.assertEquals("DCTDecode", image.getFilter());
            Assertions.assertEquals(8, image.getBpc());
            Assertions.assertTrue(image.getWidth() > 0);
            Assertions.assertTrue(image.getHeight() > 0);
            Assertions.assertEquals(3, image.getColorEncodingComponentsNumber());
        }
    }

    @Test
    public void processInvalidJpegThrowsExceptionTest() {
        JpegImageData image = new JpegImageData(new byte[] {0, 1, 2, 3});
        com.itextpdf.io.exceptions.IOException exception = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> JpegImageHelper.processImage(image));
        Assertions.assertEquals("Byte array is not a valid jpeg file.", exception.getMessage());
    }

    @Test
    public void processJpegWithZeroColorTransformSetsDecodeParametersTest() throws IOException {
        try (InputStream fis = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "WP_20140410_001.jpg")) {
            JpegImageData image = new JpegImageData(StreamUtil.inputStreamToArray(fis));
            image.setColorTransform(0);
            JpegImageHelper.processImage(image);

            Assertions.assertEquals(0, image.getColorTransform());
            Assertions.assertNotNull(image.getDecodeParms());
            Assertions.assertEquals(0, image.getDecodeParms().get("ColorTransform"));
        }
    }

    @Test
    public void iccProfileMemoryLimitTest() throws IOException {
        try (InputStream fis = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "WP_20140410_001.jpg")) {
            long limit = 200L * 1024 * 1024;
            ImageMemoryLimit memoryLimit = new ImageMemoryLimit(limit);
            ImageData image = ImageDataFactory.createJpeg(StreamUtil.inputStreamToArray(fis), memoryLimit);
            int chunkSize = 65535;
            int chunkCount = (int) (limit / (chunkSize - 14)) + 1;
            byte[][] icc = new byte[chunkCount][];
            for (int i = 0; i < chunkCount; i++) {
                icc[i] = new byte[chunkSize];
                icc[i][0] = (byte) 'I';
                icc[i][1] = (byte) 'C';
                icc[i][2] = (byte) 'C';
                icc[i][3] = (byte) '_';
                icc[i][4] = (byte) 'P';
                icc[i][5] = (byte) 'R';
                icc[i][6] = (byte) 'O';
                icc[i][7] = (byte) 'F';
                icc[i][8] = (byte) 'I';
                icc[i][9] = (byte) 'L';
                icc[i][10] = (byte) 'E';
            }
            com.itextpdf.io.exceptions.IOException exception = Assertions.assertThrows(
                    com.itextpdf.io.exceptions.IOException.class,
                    () -> JpegImageHelper.attemptToSetIccProfileToImage(icc, image));
            Assertions.assertEquals(MessageFormatUtil.format(
                    IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT, limit), exception.getMessage());
        }
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = IoLogMessageConstant.DURING_CONSTRUCTION_OF_ICC_PROFILE_ERROR_OCCURRED, logLevel = LogLevelConstants.ERROR)
    })
    public void attemptToSetInvalidIccProfileToImageTest() throws IOException {
        try (InputStream fis = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "WP_20140410_001.jpg")) {

            ImageData img = ImageDataFactory.createJpeg(StreamUtil.inputStreamToArray(fis));
            int size = 100;
            // Instantiate new byte[size][] instead new byte[size][size] necessary for autoporting
            byte[][] icc = new byte[size][];
            for (int i = 0; i < size; i++) {
                icc[i] = new byte[size];
                for (int j = 0; j < size; j++) {
                    icc[i][j] = (byte) j;
                }
            }
            Assertions.assertDoesNotThrow(() -> JpegImageHelper.attemptToSetIccProfileToImage(icc, img));
        }
    }

    @Test
    public void invalidIccProfileSegmentOrderTest() throws IOException {
        try (InputStream fis = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "WP_20140410_001.jpg")) {
            byte[] jpeg = StreamUtil.inputStreamToArray(fis);
            ByteArrayOutputStream malformedJpeg = new ByteArrayOutputStream();
            malformedJpeg.write(jpeg, 0, 2);
            malformedJpeg.write(new byte[]{(byte) 0xFF, (byte) 0xE2, 0, 16});
            malformedJpeg.write(new byte[]{(byte) 'I', (byte) 'C', (byte) 'C', (byte) '_', (byte) 'P', (byte) 'R', (byte) 'O', (byte) 'F', (byte) 'I', (byte) 'L', (byte) 'E', 0, 2, 1});
            malformedJpeg.write(jpeg, 2, jpeg.length - 2);

            com.itextpdf.io.exceptions.IOException exception = Assertions.assertThrows(
                    com.itextpdf.io.exceptions.IOException.class,
                    () -> ImageDataFactory.createJpeg(malformedJpeg.toByteArray()));
            Assertions.assertEquals(IoExceptionMessageConstant.INVALID_ICC_PROFILE, exception.getMessage());
        }
    }

    @Test
    public void attemptToSetNullIccProfileToImageTest() throws IOException {
        try (InputStream fis = FileUtil.getInputStreamForFile(SOURCE_FOLDER + "WP_20140410_001.jpg")) {
            byte[][] icc = new byte[][] {null, null};
            ImageData img = ImageDataFactory.createJpeg(StreamUtil.inputStreamToArray(fis));
            Assertions.assertDoesNotThrow(() -> JpegImageHelper.attemptToSetIccProfileToImage(icc, img));
        }
    }
}
