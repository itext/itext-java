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

import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.io.util.UrlUtil;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

@Tag("UnitTest")
public class Jpeg2000Test extends ExtendedITextTest {

    public static final String sourceFolder = "./src/test/resources/com/itextpdf/io/image/";

    @Test
    public void openJpeg2000_1() throws java.io.IOException {
        try {
            // Test a more specific entry point
            ImageDataFactory.createJpeg2000(UrlUtil.toURL(sourceFolder + "bee.jp2"));
        } catch (IOException e) {
            Assertions.assertEquals(IoExceptionMessageConstant.UNSUPPORTED_BOX_SIZE_EQ_EQ_0, e.getMessage());
        }
    }

    @Test
    public void parsedParametersAreExposedTest() throws java.io.IOException {
        Jpeg2000ImageData image = (Jpeg2000ImageData) ImageDataFactory.create(sourceFolder + "bee.jpc");
        Assertions.assertNotNull(image.getParameters());
        Assertions.assertEquals(3, image.getParameters().getNumOfComps());
    }

    @Test
    public void parametersAccessorsTest() {
        Jpeg2000ImageData.Parameters parameters = new Jpeg2000ImageData.Parameters();
        List<Jpeg2000ImageData.ColorSpecBox> colorSpecBoxes = Arrays.asList(
                new Jpeg2000ImageData.ColorSpecBox());
        byte[] bpcBoxData = {1, 2};

        parameters.setNumOfComps(3);
        parameters.setColorSpecBoxes(colorSpecBoxes);
        parameters.setJp2(true);
        parameters.setJpxBaseline(true);
        parameters.setBpcBoxData(bpcBoxData);

        Assertions.assertEquals(3, parameters.getNumOfComps());
        Assertions.assertSame(colorSpecBoxes, parameters.getColorSpecBoxes());
        Assertions.assertTrue(parameters.isJp2());
        Assertions.assertTrue(parameters.isJpxBaseline());
        Assertions.assertSame(bpcBoxData, parameters.getBpcBoxData());
    }

    @Test
    public void colorSpecBoxAccessorsTest() {
        Jpeg2000ImageData.ColorSpecBox colorSpecBox = new Jpeg2000ImageData.ColorSpecBox();
        colorSpecBox.addAll(Arrays.asList(1, 2, 3, 4));

        Assertions.assertEquals(1, colorSpecBox.getMeth());
        Assertions.assertEquals(2, colorSpecBox.getPrec());
        Assertions.assertEquals(3, colorSpecBox.getApprox());
        Assertions.assertEquals(4, colorSpecBox.getEnumCs());
        Assertions.assertNull(colorSpecBox.getColorProfile());
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = IoLogMessageConstant.IMAGE_HAS_JPXDECODE_FILTER))
    public void jpeg2000ImageCannotBeInlineTest() throws java.io.IOException {
        ImageData image = ImageDataFactory.create(sourceFolder + "bee.jpc");
        Assertions.assertFalse(image.canImageBeInline());
    }

    @Test
    public void openJpeg2000_2() throws java.io.IOException {
        ImageData img = ImageDataFactory.create(sourceFolder + "bee.jpc");
        Assertions.assertEquals(640, img.getWidth(), 0);
        Assertions.assertEquals(800, img.getHeight(), 0);
        Assertions.assertEquals(7, img.getBpc());
    }
}
