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
package com.itextpdf.layout.renderer;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.utils.CompareTool;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.AnonymousInlineBox;
import com.itextpdf.layout.element.Div;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.WrongParentTreeDiv;
import com.itextpdf.layout.font.FontProvider;
import com.itextpdf.layout.layout.LayoutArea;
import com.itextpdf.layout.layout.LayoutContext;
import com.itextpdf.layout.layout.LayoutPosition;
import com.itextpdf.layout.layout.LayoutResult;
import com.itextpdf.layout.logs.LayoutLogMessageConstant;
import com.itextpdf.layout.minmaxwidth.MinMaxWidth;
import com.itextpdf.layout.properties.FloatPropertyValue;
import com.itextpdf.layout.properties.OverflowPropertyValue;
import com.itextpdf.layout.properties.Property;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.LogLevelConstants;
import com.itextpdf.test.TestUtil;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("IntegrationTest")
public class BlockRendererTest extends ExtendedITextTest {

    private static final float EPS = 0.001f;
    public static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/layout/BlockRendererTest/";
    public static final String DESTINATION_FOLDER = TestUtil.getOutputPath() + "/layout/BlockRendererTest/";

    @BeforeAll
    public static void beforeClass() {
        createOrClearDestinationFolder(DESTINATION_FOLDER);
    }

    @AfterAll
    public static void afterClass() {
        CompareTool.cleanup(DESTINATION_FOLDER);
    }

    @Test
    public void applyMinHeightForSpecificDimensionsCausingFloatPrecisionErrorTest() {
        float divHeight = 42.55f;

        Div div = new Div();
        div.setHeight(UnitValue.createPointValue(divHeight));

        float occupiedHeight = 17.981995f;
        float leftHeight = 24.567993f;

        Assertions.assertTrue(occupiedHeight + leftHeight < divHeight);

        BlockRenderer blockRenderer = (BlockRenderer) div.createRendererSubTree();
        blockRenderer.occupiedArea = new LayoutArea(1, new Rectangle(0, 267.9681f, 0, occupiedHeight));
        AbstractRenderer renderer = blockRenderer.applyMinHeight(OverflowPropertyValue.FIT,
                new Rectangle(0, 243.40012f, 0, leftHeight));
        Assertions.assertNull(renderer);
    }

    @Test
    public void relativeWidthInMinMaxWidthCalculationsTest() {
        Div div = new Div();
        div.setWidth(UnitValue.createPercentValue(42.5F));
        BlockRenderer divRenderer = (BlockRenderer) div.getRenderer();
        MinMaxWidth minMaxWidth = divRenderer.getMinMaxWidth(200.0F);
        Assertions.assertEquals(85.0F, minMaxWidth.getMaxWidth(), EPS);
    }

    @Test
    public void relativeMaxWidthInMinMaxWidthCalculationsTest() {
        Div div = new Div();
        div.setProperty(Property.MAX_WIDTH, UnitValue.createPercentValue(42.5F));
        BlockRenderer divRenderer = (BlockRenderer) div.getRenderer();
        MinMaxWidth minMaxWidth = divRenderer.getMinMaxWidth(200.0F);
        Assertions.assertEquals(85.0F, minMaxWidth.getMaxWidth(), EPS);
    }

    @Test
    public void relativeMinWidthInMinMaxWidthCalculationsTest() {
        Div div = new Div();
        div.setProperty(Property.MIN_WIDTH, UnitValue.createPercentValue(42.5F));
        BlockRenderer divRenderer = (BlockRenderer) div.getRenderer();
        MinMaxWidth minMaxWidth = divRenderer.getMinMaxWidth(200.0F);
        Assertions.assertEquals(85.0F, minMaxWidth.getMinWidth(), EPS);
        Assertions.assertEquals(85.0F, minMaxWidth.getMaxWidth(), EPS);
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = IoLogMessageConstant.OCCUPIED_AREA_HAS_NOT_BEEN_INITIALIZED, count = 3,
                    logLevel = LogLevelConstants.ERROR)
    })
    // TODO DEVSIX-6488 all elements should be layouted first in case when parent box should wrap around child boxes
    public void parentBoxWrapAroundChildBoxesTest() throws IOException, InterruptedException {
        String cmpFileName = SOURCE_FOLDER + "cmp_parentBoxWrapAroundChildBoxes.pdf";
        String outFile = DESTINATION_FOLDER + "parentBoxWrapAroundChildBoxes.pdf";
        int enoughDivsToOccupyWholePage = 30;
        Document document = new Document(new PdfDocument(CompareTool.createTestPdfWriter(outFile)));

        Div div = new Div();
        div.setBackgroundColor(ColorConstants.CYAN);
        div.setProperty(Property.POSITION, LayoutPosition.ABSOLUTE);

        Div childDiv = new Div();
        childDiv.add(new Paragraph("ChildDiv"));
        childDiv.setBackgroundColor(ColorConstants.YELLOW);
        childDiv.setWidth(100);

        for (int i = 0; enoughDivsToOccupyWholePage > i; i++) {
            div.add(childDiv);
        }
        Div divThatDoesntFitButItsWidthShouldBeConsidered = new Div();
        divThatDoesntFitButItsWidthShouldBeConsidered.add(new Paragraph("ChildDiv1"));
        divThatDoesntFitButItsWidthShouldBeConsidered.setBackgroundColor(ColorConstants.GREEN);
        divThatDoesntFitButItsWidthShouldBeConsidered.setWidth(200);

        div.add(divThatDoesntFitButItsWidthShouldBeConsidered);
        document.add(div);

        document.close();
        Assertions.assertNull(new CompareTool().compareByContent(outFile, cmpFileName, DESTINATION_FOLDER));
    }

    @Test
    public void resolveFontTest() throws IOException {
        PdfDocument pdfDocument = new PdfDocument(new PdfWriter(new ByteArrayOutputStream()));
        Div div = new Div();
        div.setProperty(Property.FONT, PdfFontFactory.createFont(StandardFonts.TIMES_ROMAN));
        DivRenderer renderer = (DivRenderer) div.getRenderer();
        PdfFont font = renderer.getResolvedFont(pdfDocument);
        Assertions.assertEquals("Times-Roman", font.getFontProgram().getFontNames().getFontName());
    }


    @Test
    public void resolveFontWithPdfDocumentNullTest() {
        Div div = new Div();
        DivRenderer renderer = (DivRenderer) div.getRenderer();
        PdfFont font = renderer.getResolvedFont(null);
        Assertions.assertNull(font);
    }


    @Test
    public void resolveFontFromFontProviderTest() {
        PdfDocument pdfDocument = new PdfDocument(new PdfWriter(new ByteArrayOutputStream()));
        Div div = new Div();

        FontProvider provider = new FontProvider();
        provider.getFontSet().addFont(StandardFonts.COURIER, null, "courier");
        div.setProperty(Property.FONT_PROVIDER, provider);
        div.setProperty(Property.FONT, new String[] {"courier"});
        DivRenderer renderer = (DivRenderer) div.getRenderer();
        PdfFont font = renderer.getResolvedFont(pdfDocument);
        Assertions.assertEquals("Courier", font.getFontProgram().getFontNames().getFontName());
    }


    @Test
    public void resolveFontFromFontProviderNullTest() {
        PdfDocument pdfDocument = new PdfDocument(new PdfWriter(new ByteArrayOutputStream()));
        Div div = new Div();

        div.setProperty(Property.FONT_PROVIDER, null);
        div.setProperty(Property.FONT, new String[] {"courier"});
        DivRenderer renderer = (DivRenderer) div.getRenderer();
        PdfFont font = renderer.getResolvedFont(pdfDocument);
        Assertions.assertEquals("Helvetica", font.getFontProgram().getFontNames().getFontName());
    }

    @Test
    public void resolveFontFromFontProviderNullAndDocNullTest() {
        Div div = new Div();

        div.setProperty(Property.FONT_PROVIDER, null);
        div.setProperty(Property.FONT, new String[] {"courier"});
        DivRenderer renderer = (DivRenderer) div.getRenderer();
        PdfFont font = renderer.getResolvedFont(null);
        Assertions.assertNull(font);
    }

    @Test
    @LogMessages(messages = {@LogMessage(messageTemplate = LayoutLogMessageConstant.ELEMENT_DOES_NOT_FIT_AREA)})
    public void enableForcePlacementIfCauseOfNothingNotInOverflowTreeTest() throws IOException, InterruptedException {
        String cmpFileName = SOURCE_FOLDER + "cmp_enableForcePlacementIfCauseOfNothingNotInOverflowTree.pdf";
        String outFile = DESTINATION_FOLDER + "enableForcePlacementIfCauseOfNothingNotInOverflowTree.pdf";

        PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFile));
        Document doc = new Document(pdfDoc);

        // In this test we use custom DivRenderer implementation to break parent tree of cause of nothing element to
        // check that RootRenderer.tryDisableKeepTogether catches that case and switches to enabling forced placement
        WrongParentTreeDiv parentWrongParentTreeDiv = new WrongParentTreeDiv();
        parentWrongParentTreeDiv.setKeepTogether(true);
        WrongParentTreeDiv wrongParentTreeDiv = new WrongParentTreeDiv();

        AnonymousInlineBox longParagraph = new AnonymousInlineBox();
        longParagraph.add("Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! "
                + "Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! Hello, iText! ");
        longParagraph.setFontSize(35);

        wrongParentTreeDiv.add(longParagraph);
        parentWrongParentTreeDiv.add(wrongParentTreeDiv);
        doc.add(parentWrongParentTreeDiv);


        doc.close();
        Assertions.assertNull(new CompareTool().compareByContent(outFile, cmpFileName, DESTINATION_FOLDER));
    }

    @Test
    public void absolutePositionedChildIsNotDroppedWhenParentSplitsTest() throws Exception {
        String cmpFileName = SOURCE_FOLDER + "cmp_absolutePositionedChildIsNotDroppedWhenParentSplits.pdf";
        String outFile = DESTINATION_FOLDER + "absolutePositionedChildIsNotDroppedWhenParentSplits.pdf";

        try (PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFile));
                Document doc = new Document(pdfDoc)) {
            Div tocEntry = new Div();
            tocEntry.setProperty(Property.POSITION, LayoutPosition.RELATIVE);

            Div counter = new Div().add(new Paragraph("1"));
            counter.setProperty(Property.FLOAT, FloatPropertyValue.LEFT);
            counter.setWidth(40);

            Div icons = new Div().add(new Paragraph("Page 27"));
            icons.setProperty(Property.POSITION, LayoutPosition.ABSOLUTE);
            icons.setProperty(Property.RIGHT, 6f);
            icons.setProperty(Property.TOP, 6f);

            String strToFill = "Very long agenda item title intended to force a split across pages. ";
            int iterations = 70;
            StringBuilder longText = new StringBuilder(iterations * strToFill.length());
            for (int i = 0; i < iterations; ++i) {
                longText.append(strToFill);
            }
            Paragraph title = new Paragraph(longText.toString());
            title.setMarginLeft(45);

            tocEntry.add(counter);
            tocEntry.add(title);
            tocEntry.add(icons);

            doc.add(tocEntry);

            // Add a control element after
            doc.add(new Paragraph("Control"));
        }
        Assertions.assertNull(new CompareTool().compareByContent(outFile, cmpFileName, DESTINATION_FOLDER));
    }

    @Test
    public void absolutePositionedChildIsAnchoredToFirstFragmentWhenFloatSplitsTest() throws Exception {
        String cmpFileName = SOURCE_FOLDER + "cmp_absolutePositionedChildIsAnchoredToFirstFragmentWhenFloatSplits.pdf";
        String outFile = DESTINATION_FOLDER + "absolutePositionedChildIsAnchoredToFirstFragmentWhenFloatSplits.pdf";

        try (PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFile));
                Document doc = new Document(pdfDoc)) {
            Div container = new Div();
            container.setProperty(Property.POSITION, LayoutPosition.RELATIVE);

            // Float that is taller than a page, so it is split and its remainder overflows to the next page
            StringBuilder floatText = new StringBuilder();
            for (int i = 0; i < 150; ++i) {
                floatText.append("Float line ").append(i).append(". ");
            }
            Div floatingDiv = new Div().add(new Paragraph(floatText.toString()));
            floatingDiv.setProperty(Property.FLOAT, FloatPropertyValue.LEFT);
            floatingDiv.setWidth(100);

            Div positioned = new Div().add(new Paragraph("PositionedMarker"));
            positioned.setProperty(Property.POSITION, LayoutPosition.ABSOLUTE);
            positioned.setProperty(Property.RIGHT, 6f);
            positioned.setProperty(Property.TOP, 6f);

            container.add(floatingDiv);
            container.add(new Paragraph("Short text next to the float"));
            container.add(positioned);

            doc.add(container);
        }

        Assertions.assertNull(new CompareTool().compareByContent(outFile, cmpFileName, DESTINATION_FOLDER));
    }

    @Test
    @LogMessages(messages = {@LogMessage(messageTemplate = IoLogMessageConstant.CLIP_ELEMENT)})
    public void splitFloatWithoutOverflowRendererKeepsPositionedChildTest() throws IOException, InterruptedException {
        String cmpFileName = SOURCE_FOLDER + "cmp_splitFloatWithoutOverflowRendererKeepsPositionedChild.pdf";
        String outFile = DESTINATION_FOLDER + "splitFloatWithoutOverflowRendererKeepsPositionedChild.pdf";

        try (PdfDocument pdfDoc = new PdfDocument(CompareTool.createTestPdfWriter(outFile));
                Document doc = new Document(pdfDoc)) {
            // The height is clipped by max-height, so overflowed floats are not processed and no overflow renderer
            // is created, yet the float is still split. Positioned children must not cause an NPE in this case.
            Div container = new Div();
            container.setProperty(Property.MAX_HEIGHT, UnitValue.createPointValue(50));
            // Relative position makes the container the anchor of the absolutely positioned child,
            // so the child ends up in the container's positionedRenderers
            container.setProperty(Property.POSITION, LayoutPosition.RELATIVE);

            StringBuilder floatText = new StringBuilder();
            for (int i = 0; i < 150; ++i) {
                floatText.append("Float line ").append(i).append(". ");
            }
            Div floatingDiv = new Div().add(new Paragraph(floatText.toString()));
            floatingDiv.setProperty(Property.FLOAT, FloatPropertyValue.LEFT);
            floatingDiv.setWidth(100);

            Div positioned = new Div().add(new Paragraph("PositionedMarker"));
            positioned.setProperty(Property.POSITION, LayoutPosition.ABSOLUTE);
            positioned.setProperty(Property.RIGHT, 6f);
            positioned.setProperty(Property.TOP, 6f);

            container.add(floatingDiv);
            container.add(positioned);

            doc.add(container);
        }

        Assertions.assertNull(new CompareTool().compareByContent(outFile, cmpFileName, DESTINATION_FOLDER));
    }

    public static class WrongParentTreeDivRenderer extends DivRenderer {
        public WrongParentTreeDivRenderer(Div modelElement) {
            super(modelElement);
        }

        @Override
        public IRenderer getNextRenderer() {
            return new WrongParentTreeDivRenderer((Div) modelElement);
        }

        @Override
        LayoutResult processNotFullChildResult(LayoutContext layoutContext,
                Map<Integer, IRenderer> waitingFloatsSplitRenderers, List<IRenderer> waitingOverflowFloatRenderers,
                boolean wasHeightClipped, List<Rectangle> floatRendererAreas, boolean marginsCollapsingEnabled,
                float clearHeightCorrection, Border[] borders, UnitValue[] paddings, List<Rectangle> areas,
                int currentAreaPos, Rectangle layoutBox, Set<Rectangle> nonChildFloatingRendererAreas,
                IRenderer causeOfNothing, boolean anythingPlaced, int childPos, LayoutResult result) {

            LayoutResult layoutResult = super.processNotFullChildResult(layoutContext, waitingFloatsSplitRenderers,
                    waitingOverflowFloatRenderers, wasHeightClipped, floatRendererAreas, marginsCollapsingEnabled,
                    clearHeightCorrection, borders, paddings, areas, currentAreaPos, layoutBox,
                    nonChildFloatingRendererAreas, causeOfNothing, anythingPlaced, childPos, result);

            boolean keepTogether = isKeepTogether(causeOfNothing);
            if (keepTogether && this.getParent() instanceof DocumentRenderer) {
                result.getCauseOfNothing().getParent().setParent(this);
            }

            return layoutResult;
        }
    }
}








