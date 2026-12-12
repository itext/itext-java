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

    @Test
    public void footnoteReferencedOnlyInsideAnotherFootnoteTest() throws IOException, InterruptedException {
        String fileName = "footnoteReferencedOnlyInsideAnotherFootnote";
        String outFileName = DESTINATION_FOLDER + fileName + ".pdf";
        String cmpFileName = SOURCE_FOLDER + "cmp_" + fileName + ".pdf";

        try (PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFileName));
             Document document = new Document(pdfDoc)) {

            Footnote innerFootnote = new Footnote("Inner footnote referenced only from the outer footnote");
            innerFootnote.setBorder(new SolidBorder(ColorConstants.BLUE, 1));
            FootnoteAnchor innerAnchor = new FootnoteAnchor("[2]", innerFootnote);

            Footnote outerFootnote = new Footnote(
                    new Paragraph("Outer footnote with reference to inner one").add(innerAnchor));
            outerFootnote.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 1));
            FootnoteAnchor outerAnchor = new FootnoteAnchor("[1]", outerFootnote);

            document.add(new Paragraph("Reference to outer footnote").add(outerAnchor));
            document.add(new Paragraph(TestResourceUtil.getByronStanza()));
        }

        Assertions.assertNull(new CompareTool().compareByContent(outFileName, cmpFileName, DESTINATION_FOLDER));
    }

    @Test
    public void innerFootnoteAlsoReferencedInTextTest() throws IOException, InterruptedException {
        String fileName = "innerFootnoteAlsoReferencedInText";
        String outFileName = DESTINATION_FOLDER + fileName + ".pdf";
        String cmpFileName = SOURCE_FOLDER + "cmp_" + fileName + ".pdf";

        try (PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFileName));
             Document document = new Document(pdfDoc)) {

            Footnote innerFootnote = new Footnote("Inner footnote referenced from the outer footnote and the text");
            innerFootnote.setBorder(new SolidBorder(ColorConstants.BLUE, 1));
            FootnoteAnchor innerAnchorInFootnote = new FootnoteAnchor("[2]", innerFootnote);
            FootnoteAnchor innerAnchorInText = new FootnoteAnchor("[2]", innerFootnote);

            Footnote outerFootnote = new Footnote(
                    new Paragraph("Outer footnote with reference to inner one").add(innerAnchorInFootnote));
            outerFootnote.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 1));
            FootnoteAnchor outerAnchor = new FootnoteAnchor("[1]", outerFootnote);

            document.add(new Paragraph("Reference to outer footnote").add(outerAnchor));
            document.add(new Paragraph(TestResourceUtil.getByronStanza()));
            document.add(new Paragraph("Reference to inner footnote directly from the text").add(innerAnchorInText));
        }

        Assertions.assertNull(new CompareTool().compareByContent(outFileName, cmpFileName, DESTINATION_FOLDER));
    }
}
