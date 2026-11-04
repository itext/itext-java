/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2026 Apryse Group NV
    Authors: Apryse Software.

    This program is offered under a commercial and under the AGPL license.
 */
package com.itextpdf.io.image;

import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.test.ExtendedITextTest;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("IntegrationTest")
public class OutOfMemoryImageTest extends ExtendedITextTest {

    private static final String SOURCE_FOLDER =
            "./src/test/resources/com/itextpdf/io/image/ImageDecoderLimitsTest/";
    private static Iterable<Object[]> images() {
        return Arrays.asList(new Object[][]{
                {"JBIG2 header", "jbig2_fuzzer_oom_header.jb2",
                        MessageFormatUtil.format(IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT,
                                ImageMemoryLimit.MINIMUM_IMAGE_MEMORY_LIMIT)},
                {"TIFF directory", "tiff_fuzzer_oom.tif",
                        IoExceptionMessageConstant.CANNOT_READ_TIFF_IMAGE},
                {"JBIG2 segment", "jbig2_fuzzer_oom_segment.jb2",
                        MessageFormatUtil.format(IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT,
                                ImageMemoryLimit.MINIMUM_IMAGE_MEMORY_LIMIT)}
        });
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("images")
    public void oomImageTest(String name, String filename, String message)
            throws java.io.IOException {
        byte[] data = Files.readAllBytes(Paths.get(SOURCE_FOLDER + filename));
        IOException byteArrayException = Assertions.assertThrows(IOException.class,
                () -> ImageDataFactory.create(data), name);
        Assertions.assertEquals(message, byteArrayException.getMessage(), name);
    }
}
