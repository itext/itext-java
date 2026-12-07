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

import com.itextpdf.io.font.FontProgram;
import com.itextpdf.io.font.otf.Glyph;
import com.itextpdf.io.font.otf.GlyphLine;
import com.itextpdf.kernel.font.PdfFont;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class TextPreprocessingUtil {

    // The single list of special whitespaces: ensp, emsp, thinsp and tab
    private static final Set<Integer> EMULATED_WHITESPACES = new HashSet<>(
            Arrays.asList((int) '\u2002', (int) '\u2003', (int) '\u2009', (int) '\t'));

    private TextPreprocessingUtil() {
    }


    /**
     * Replaces special whitespace glyphs to new whitespace '\u0020' glyph that has custom width.
     * Special whitespace glyphs are symbols such as '\u2002', '\u2003', '\u2009' and '\t'.
     *
     * @param line the string for preprocessing
     * @param font the font that will be used when displaying the string
     *
     * @return old line with new special whitespace glyphs
     */
    public static GlyphLine replaceSpecialWhitespaceGlyphs(GlyphLine line, PdfFont font) {
        if (null != line) {
            boolean isMonospaceFont = font.getFontProgram().getFontMetrics().isFixedPitch();
            Glyph space = font.getGlyph('\u0020');
            int spaceWidth = space.getWidth();
            int lineSize = line.size();
            for (int i = 0; i < lineSize; i++) {
                final Glyph glyph = line.get(i);
                // Only glyphs which are absent in the font (code <= 0) are replaced
                final boolean isSpecialWhitespaceGlyph = glyph.getCode() <= 0 && isEmulatedWhitespace(glyph.getUnicode());
                if (isSpecialWhitespaceGlyph) {
                    final int xAdvance = calculateXAdvancement(spaceWidth, isMonospaceFont, glyph.getUnicode());
                    Glyph newGlyph = new Glyph(space);
                    assert xAdvance <= Short.MAX_VALUE && xAdvance >= Short.MIN_VALUE;
                    newGlyph.setXAdvance((short) xAdvance);
                    line.set(i, newGlyph);
                }
            }
        }
        return line;
    }

    /**
     * Checks whether the symbol can be emulated by the regular whitespace '\u0020' glyph with custom width in case
     * the font doesn't contain a glyph for it.
     *
     * @param unicode the symbol to check
     *
     * @return {@code true} if the symbol is a whitespace to be emulated with a usual whitespace glyph,
     * {@code false} otherwise
     */
    public static boolean isEmulatedWhitespace(int unicode) {
        return EMULATED_WHITESPACES.contains(unicode);
    }

    static final int NON_MONO_SPACE_ENSP_WIDTH = 500;
    static final int NON_MONO_SPACE_THINSP_WIDTH = 200;
    static final int AMOUNT_OF_SPACE_IN_TAB = 3;

    private static int calculateXAdvancement(int spaceWidth, boolean isMonospaceFont, int unicode) {
        switch (unicode) {
            // ensp
            case '\u2002':
                return isMonospaceFont ? 0 : (NON_MONO_SPACE_ENSP_WIDTH - spaceWidth);
            // emsp
            case '\u2003':
                return isMonospaceFont ? 0 : (FontProgram.UNITS_NORMALIZATION - spaceWidth);
            // thinsp
            case '\u2009':
                return isMonospaceFont ? 0 : (NON_MONO_SPACE_THINSP_WIDTH - spaceWidth);
            case '\t':
                return AMOUNT_OF_SPACE_IN_TAB * spaceWidth;
            default:
                // Every symbol from EMULATED_WHITESPACES must be handled above
                throw new IllegalStateException("Unhandled special whitespace: " + unicode);
        }
    }

}
