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
package com.itextpdf.layout;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.utils.CompareTool;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.margins.Footnote;
import com.itextpdf.layout.properties.margins.FootnoteAnchor;
import com.itextpdf.layout.testutil.TestResourceUtil;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.TestUtil;

import java.io.IOException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("IntegrationTest")
public class FootnoteTest extends ExtendedITextTest {

    private static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/layout/FootnoteTest/";
    private static final String DESTINATION_FOLDER = TestUtil.getOutputPath() + "/layout/FootnoteTest/";

    @BeforeAll
    public static void beforeClass() {
        createOrClearDestinationFolder(DESTINATION_FOLDER);
    }

    @Test
    // TODO DEVSIX-10428 allow several references to single footnote
    public void severalReferencesToSingleFootnoteTest() throws IOException, InterruptedException {
        String fileName = "severalReferencesToSingleFootnote";
        String outFileName = DESTINATION_FOLDER + fileName + ".pdf";
        String cmpFileName = SOURCE_FOLDER + "cmp_" + fileName + ".pdf";

        try (PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFileName));
             Document document = new Document(pdfDoc)) {

            Footnote footnote = new Footnote("Single footnote referenced several times");
            footnote.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 1));

            FootnoteAnchor anchor1 = new FootnoteAnchor("[1]", footnote);
            FootnoteAnchor anchor2 = new FootnoteAnchor("[1]", footnote);
            FootnoteAnchor anchor3 = new FootnoteAnchor("[1]", footnote);

            document.add(new Paragraph("First reference").add(anchor1));
            document.add(new Paragraph(TestResourceUtil.getByronStanza()));
            document.add(new Paragraph("Second reference").add(anchor2));
            document.add(new Paragraph(TestResourceUtil.getByronStanza()));
            document.add(new Paragraph("Third reference").add(anchor3));
        }

        Assertions.assertNull(new CompareTool().compareByContent(outFileName, cmpFileName, DESTINATION_FOLDER));
    }

    @Test
    // TODO DEVSIX-10428 allow several references to single footnote
    public void singleAnchorUsedSeveralTimesTest() throws IOException, InterruptedException {
        String fileName = "singleAnchorUsedSeveralTimes";
        String outFileName = DESTINATION_FOLDER + fileName + ".pdf";
        String cmpFileName = SOURCE_FOLDER + "cmp_" + fileName + ".pdf";

        try (PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFileName));
             Document document = new Document(pdfDoc)) {

            Footnote footnote = new Footnote("Single footnote referenced by the same anchor several times");
            footnote.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 1));

            FootnoteAnchor anchor = new FootnoteAnchor("[1]", footnote);

            document.add(new Paragraph("First reference").add(anchor));
            document.add(new Paragraph(TestResourceUtil.getByronStanza()));
            document.add(new Paragraph("Second reference").add(anchor));
            document.add(new Paragraph(TestResourceUtil.getByronStanza()));
            document.add(new Paragraph("Third reference").add(anchor));
        }

        Assertions.assertNull(new CompareTool().compareByContent(outFileName, cmpFileName, DESTINATION_FOLDER));
    }
}
