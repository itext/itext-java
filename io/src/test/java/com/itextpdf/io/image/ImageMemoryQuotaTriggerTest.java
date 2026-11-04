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
import com.itextpdf.test.ExtendedITextTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

@Tag("IntegrationTest")
public class ImageMemoryQuotaTriggerTest extends ExtendedITextTest {
    private static final String SOURCE_FOLDER =
            "./src/test/resources/com/itextpdf/io/image/ImageMemoryQuotaTriggerTest/";

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixedLimitImageSources")
    public void reachImageMemoryLimit2Test(String name, String filename) throws Exception {
        byte[] bytes = Files.readAllBytes(Paths.get(SOURCE_FOLDER + filename));
        IOException exception = Assertions.assertThrows(IOException.class, () -> {
            ImageDataFactory.createGif(bytes, ImageMemoryLimit.DEFAULT);
        }, name);
        Assertions.assertEquals(MessageFormatUtil.format(
                        IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT,
                        ImageMemoryLimit.DEFAULT.getMaxAllocationSize()),
                exception.getMessage(), name);
    }

    private static Iterable<Object[]> fixedLimitImageSources() {
        return Arrays.asList(new Object[][]{
                {"GIF", "33000x33000-gray8.gif"}});
    }
}
