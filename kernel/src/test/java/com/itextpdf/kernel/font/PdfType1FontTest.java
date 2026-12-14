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
package com.itextpdf.kernel.font;

import com.itextpdf.commons.utils.FileUtil;
import com.itextpdf.io.font.FontEncoding;
import com.itextpdf.io.font.FontProgram;
import com.itextpdf.io.font.FontProgramFactory;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.io.util.UrlUtil;
import com.itextpdf.kernel.pdf.PdfArray;
import com.itextpdf.kernel.pdf.PdfDictionary;
import com.itextpdf.kernel.pdf.PdfName;
import com.itextpdf.kernel.pdf.PdfNumber;
import com.itextpdf.kernel.pdf.PdfResources;
import com.itextpdf.kernel.pdf.canvas.parser.EventType;
import com.itextpdf.kernel.pdf.canvas.parser.PdfCanvasProcessor;
import com.itextpdf.kernel.pdf.canvas.parser.data.IEventData;
import com.itextpdf.kernel.pdf.canvas.parser.data.TextRenderInfo;
import com.itextpdf.kernel.pdf.canvas.parser.listener.IEventListener;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class PdfType1FontTest extends ExtendedITextTest {
    private static final String FONTS_FOLDER = "./src/test/resources/com/itextpdf/kernel/fonts/";

    @Test
    public void standardFontWithoutFontDescriptorTest() {
        PdfFont font = PdfFontFactory.createFont(createFontDictionary(PdfName.Type1, StandardFonts.HELVETICA));

        Assertions.assertTrue(font instanceof PdfType1Font);
        Assertions.assertTrue(((PdfType1Font) font).isBuiltInFont());
        Assertions.assertFalse(font.getFontProgram() instanceof DocType1Font);
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = IoLogMessageConstant.FONT_DICTIONARY_WITH_NO_FONT_DESCRIPTOR),
            @LogMessage(messageTemplate = IoLogMessageConstant.FONT_DICTIONARY_WITH_NO_WIDTHS)
    })
    public void afmPathAsBaseFontIsNotOpenedTest() throws IOException {
        String afmPath = getLoadableFontPath("cmr10.afm");

        assertFontProgramIsNotLoadedFrom(PdfName.Type1, afmPath);
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = IoLogMessageConstant.FONT_DICTIONARY_WITH_NO_FONT_DESCRIPTOR),
            @LogMessage(messageTemplate = IoLogMessageConstant.FONT_DICTIONARY_WITH_NO_WIDTHS)
    })
    public void pfmFileUrlAsBaseFontIsNotOpenedTest() throws IOException {
        String pfmUrl = UrlUtil.getFileUriString(getLoadableFontPath("cmr10.pfm"));
        assertLoadableFontProgram(pfmUrl);

        assertFontProgramIsNotLoadedFrom(PdfName.Type1, pfmUrl);
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = IoLogMessageConstant.FONT_DICTIONARY_WITH_NO_FONT_DESCRIPTOR),
            @LogMessage(messageTemplate = IoLogMessageConstant.FONT_DICTIONARY_WITH_NO_WIDTHS)
    })
    public void mmType1FontWithAfmPathAsBaseFontIsNotOpenedTest() throws IOException {
        // MMType1 font dictionaries are handled by PdfType1Font as well
        String afmPath = getLoadableFontPath("cmr10.afm");

        assertFontProgramIsNotLoadedFrom(PdfName.MMType1, afmPath);
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = IoLogMessageConstant.FONT_DICTIONARY_WITH_NO_FONT_DESCRIPTOR)
    })
    public void afmPathAsBaseFontIsNotOpenedOnContentProcessingTest() throws IOException {
        String afmPath = getLoadableFontPath("cmr10.afm");
        PdfDictionary fontDictionary = createFontDictionary(PdfName.Type1, afmPath);
        // cmr10.afm defines width 500 for 'a', the document defines a different one
        final int documentWidth = 777;
        fontDictionary.put(PdfName.FirstChar, new PdfNumber('a'));
        fontDictionary.put(PdfName.LastChar, new PdfNumber('a'));
        fontDictionary.put(PdfName.Widths, new PdfArray(new int[] {documentWidth}));

        PdfDictionary fonts = new PdfDictionary();
        fonts.put(new PdfName("F1"), fontDictionary);
        PdfDictionary resourcesDictionary = new PdfDictionary();
        resourcesDictionary.put(PdfName.Font, fonts);

        FontCollectingListener listener = new FontCollectingListener();
        new PdfCanvasProcessor(listener).processContent(
                "BT /F1 12 Tf (a) Tj ET".getBytes(StandardCharsets.ISO_8859_1),
                new PdfResources(resourcesDictionary));

        Assertions.assertEquals(1, listener.getFonts().size());
        FontProgram fontProgram = listener.getFonts().get(0).getFontProgram();
        Assertions.assertTrue(fontProgram instanceof DocType1Font);
        Assertions.assertEquals(documentWidth, fontProgram.getGlyphByCode('a').getWidth());
    }

    @Test
    public void getType1FontReturnsNullForNonStandardNameTest() throws IOException {
        // The helper itself must not open a file, regardless of checks done by its callers
        String afmPath = getLoadableFontPath("cmr10.afm");

        Assertions.assertNull(DocType1Font.getType1Font(afmPath,
                FontEncoding.createFontEncoding(PdfEncodings.WINANSI)));
    }

    /**
     * Asserts that a font dictionary without a font descriptor and with the given name as BaseFont
     * gets a font program built from the dictionary only, i.e. the name was not used to load a font program.
     */
    private static void assertFontProgramIsNotLoadedFrom(PdfName subtype, String baseFont) {
        PdfFont font = PdfFontFactory.createFont(createFontDictionary(subtype, baseFont));

        Assertions.assertTrue(font instanceof PdfType1Font);
        Assertions.assertTrue(font.getFontProgram() instanceof DocType1Font);
        Assertions.assertFalse(((PdfType1Font) font).isBuiltInFont());
        Assertions.assertEquals(baseFont, font.getFontProgram().getFontNames().getFontName());
        // cmr10 metrics would give a non-zero width, a font without widths and descriptor has none
        Assertions.assertEquals(0, font.getFontProgram().getGlyphByCode('a').getWidth());
    }

    /**
     * Returns an absolute path of a test font and checks that it can be loaded as a font program,
     * so that tests can't pass just because the file wasn't found.
     */
    private static String getLoadableFontPath(String fileName) throws IOException {
        String path = new File(FONTS_FOLDER + fileName).getAbsolutePath();
        Assertions.assertTrue(FileUtil.fileExists(path), "Test font is not found: " + path);
        assertLoadableFontProgram(path);
        return path;
    }

    private static void assertLoadableFontProgram(String fontPath) throws IOException {
        Assertions.assertNotNull(FontProgramFactory.createFont(fontPath, false));
    }

    private static PdfDictionary createFontDictionary(PdfName subtype, String baseFont) {
        PdfDictionary fontDictionary = new PdfDictionary();
        fontDictionary.put(PdfName.Type, PdfName.Font);
        fontDictionary.put(PdfName.Subtype, subtype);
        fontDictionary.put(PdfName.BaseFont, new PdfName(baseFont));
        return fontDictionary;
    }

    private static class FontCollectingListener implements IEventListener {
        private final List<PdfFont> fonts = new ArrayList<>();

        @Override
        public void eventOccurred(IEventData data, EventType type) {
            if (type == EventType.RENDER_TEXT) {
                fonts.add(((TextRenderInfo) data).getFont());
            }
        }

        @Override
        public Set<EventType> getSupportedEvents() {
            return Collections.singleton(EventType.RENDER_TEXT);
        }

        List<PdfFont> getFonts() {
            return fonts;
        }
    }
}
