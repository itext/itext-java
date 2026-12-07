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
package com.itextpdf.layout.font.selectorstrategy;

import com.itextpdf.commons.datastructures.Tuple2;
import com.itextpdf.io.font.otf.Glyph;
import com.itextpdf.io.font.otf.GlyphLine;
import com.itextpdf.io.util.TextUtil;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.layout.font.FontInfo;
import com.itextpdf.layout.font.FontProvider;
import com.itextpdf.layout.font.FontSelector;
import com.itextpdf.layout.font.FontSet;
import com.itextpdf.layout.renderer.TextPreprocessingUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * The class defines complex implementation of {@link IFontSelectorStrategy} which based on the following algorithm:
 * 1. Find first significant symbol (not whitespace or special). Though, a visible whitespace (e.g. u3000) is considered
 * significant if it is not contained in the current font.
 * 2. Find font which matches symbol according to passed {@link FontSelector}.
 * 3. Try to append as many symbols as possible using the current font.
 * 4. If symbol is not matched to the current font, go to step 1.
 * <p>
 * Algorithm takes care of the case when there is no matched font for symbol or when diacritic
 * from another font is used (previous symbol will be processed by diacritic's font).
 */
public abstract class AbstractFontSelectorStrategy implements IFontSelectorStrategy {
    private final FontProvider fontProvider;
    private final FontSet additionalFonts;
    private final FontSelector fontSelector;

    /**
     * Creates a new instance of {@link AbstractFontSelectorStrategy}.
     *
     * @param fontProvider the font provider
     * @param fontSelector the font selector
     * @param additionalFonts the set of fonts to be used additionally to the fonts added to font provider.
     */
    public AbstractFontSelectorStrategy(FontProvider fontProvider, FontSelector fontSelector,
            FontSet additionalFonts) {

        this.fontProvider = fontProvider;
        this.additionalFonts = additionalFonts;
        this.fontSelector = fontSelector;
    }

    /**
     * If it is necessary to provide a check that the best font for passed symbol equals to the current font.
     * Result of checking is used to split text into parts in case if inequality.
     *
     * @return {@code true} if check is needed, otherwise {@code false}
     */
    protected abstract boolean isCurrentFontCheckRequired();

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Tuple2<GlyphLine, PdfFont>> getGlyphLines(String text) {
        List<Tuple2<GlyphLine, PdfFont>> result = new ArrayList<>();
        int index = 0;
        int indexDiacritic = -1;

        while (index < text.length()) {
            // Find the best font for first significant symbol
            PdfFont currentFont = null;
            int indexSignificant = nextSignificantIndex(index, text, null);
            if (indexSignificant == text.length()) {
                // Only non-significant symbols are left. A visible one (e.g. u3000) may still require a font
                // which contains it, so check them against the font which is used as a fallback.
                indexSignificant = nextSignificantIndex(index, text,
                        getPdfFont(fontSelector.bestMatch(), fontProvider, additionalFonts));
            }
            if (indexSignificant < text.length()) {
                int codePoint = extractCodePoint(text, indexDiacritic == -1 ? indexSignificant : indexDiacritic);
                currentFont = matchFont(codePoint, fontSelector, fontProvider, additionalFonts);
            }

            List<Glyph> resolvedGlyphs = new ArrayList<>();
            // Try to append as many symbols as possible to the current font
            if (currentFont != null) {
                Character.UnicodeScript firstScript = null;
                int to = index;
                boolean breakRequested = false;
                for (int i = index; i < text.length(); i++) {
                    int codePoint = extractCodePoint(text, i);
                    if (codePoint > 0xFFFF) {
                        i++;
                    }
                    if (isCurrentFontCheckRequired() && (i != indexDiacritic - 1)) {
                        PdfFont pdfFont = matchFont(codePoint, fontSelector, fontProvider, additionalFonts);
                        int nextSignificant = nextSignificantIndex(i, text, currentFont);
                        // if below describes the case when non-significant (e.g. whitespace, soft-hyphen)
                        // symbol is surrounded by significant symbols
                        if (nextSignificant != i && nextSignificant < text.length()) {
                            PdfFont nextFont = matchFont(extractCodePoint(text, nextSignificant), fontSelector, fontProvider, additionalFonts);
                            // currentFont - font to the left of current non-significant symbol
                            // pdfFont - font of the non-significant symbol
                            // nextFont - font to the right of current non-significant symbol
                            if (currentFont != pdfFont && nextFont != currentFont) {
                                if (i == index && nextFont != null) {
                                    // The very first symbol is non-significant for the font selected for
                                    // the next significant symbol, so it will be written by nextFont.
                                    currentFont = nextFont;
                                } else {
                                    // In this case it means that non-significant symbol will be written by nextFont
                                    // (after break currentFont will be selected based on
                                    // nextSignificantIndex(index, text, currentFont))
                                    breakRequested = true;
                                }
                            }
                        } else if (pdfFont != null && currentFont != pdfFont) {
                            if (i == index) {
                                // The very first symbol is not contained in the font selected for
                                // the next significant symbol, so choose the font which contains it
                                currentFont = pdfFont;
                            } else {
                                breakRequested = true;
                            }
                        }
                    }

                    if (i > indexDiacritic) {
                        if (TextUtil.isDiacritic(codePoint)) {
                            final PdfFont diacriticFont = matchFont(codePoint, fontSelector, fontProvider, additionalFonts);
                            // Diacritic font must contain previous symbol, if not, don't
                            // enable special logic for diacritic and process it as usual symbol
                            boolean isPreviousMatchFont =
                                    i == 0 || diacriticFont == null || diacriticFont.containsGlyph(extractCodePoint(text, i - 1));
                            // If diacritic font equals to the current font or null, don't
                            // enable special logic for diacritic and process it as usual symbol
                            if (diacriticFont != null && diacriticFont != currentFont && isPreviousMatchFont) {
                                // If it's the first diacritic in a row, we want to break to try to find a better font for
                                // the previous letter during the next iteration
                                if (indexDiacritic != i - 1) {
                                    breakRequested = true;
                                }
                                indexDiacritic = i;
                                if (breakRequested) {
                                    to = i - 2;
                                }
                            }
                        } else {
                            indexDiacritic = -1;
                        }
                    }

                    Character.UnicodeScript currScript = Character.UnicodeScript.of(codePoint);
                    // Leading non-significant symbols must not affect the script based splitting
                    if (i >= indexSignificant && isSignificantUnicodeScript(currScript)) {
                        if (firstScript == null) {
                            firstScript = currScript;
                        } else if (firstScript != currScript) {
                            breakRequested = true;
                        }
                    }

                    if (breakRequested) {
                        break;
                    }

                    to = i;
                }

                if (to < index) {
                    continue;
                }

                int numOfAppendedGlyphs = currentFont.appendGlyphs(text, index, to, resolvedGlyphs);
                index += numOfAppendedGlyphs;
            }
            // If no symbols were appended, try to append any symbols
            if (resolvedGlyphs.isEmpty()) {
                currentFont = getPdfFont(fontSelector.bestMatch(), fontProvider, additionalFonts);
                if (index != indexSignificant) {
                    index += currentFont.appendGlyphs(text, index, indexSignificant - 1, resolvedGlyphs);
                }
                while (index <= indexSignificant && index < text.length()) {
                    index += currentFont.appendAnyGlyph(text, index, resolvedGlyphs);
                }
            }

            GlyphLine tempGlyphLine = new GlyphLine(resolvedGlyphs);
            GlyphLine finalGlyphLine = TextPreprocessingUtil.replaceSpecialWhitespaceGlyphs(tempGlyphLine, currentFont);

            // Unite runs with the same font to avoid unnecessary font switches
            if (result.size() > 0 && result.get(result.size() - 1).getSecond() == currentFont) {
                GlyphLine previousGlyphLine = result.get(result.size() - 1).getFirst();
                previousGlyphLine.add(finalGlyphLine);
                previousGlyphLine.setEnd(previousGlyphLine.size());
            } else {
                result.add(new Tuple2<>(finalGlyphLine, currentFont));
            }
        }

        return result;
    }

    /**
     * Finds the best font which matches passed symbol.
     *
     * @param codePoint the symbol to match
     * @param fontSelector the font selector
     * @param fontProvider the font provider
     * @param additionalFonts the addition fonts
     * @return font which matches the symbol
     */
    protected PdfFont matchFont(int codePoint, FontSelector fontSelector, FontProvider fontProvider, FontSet additionalFonts) {
        PdfFont matchedFont = null;
        for (FontInfo fontInfo : fontSelector.getFonts()) {
            if (fontInfo.getFontUnicodeRange().contains(codePoint)) {
                PdfFont temptFont = getPdfFont(fontInfo, fontProvider, additionalFonts);
                if (temptFont.containsGlyph(codePoint)) {
                    matchedFont = temptFont;
                    break;
                }
            }
        }
        return matchedFont;
    }

    private int nextSignificantIndex(int startIndex, String text, PdfFont currentFont) {
        int nextValidChar = startIndex;
        for (; nextValidChar < text.length(); nextValidChar++) {
            final char ch = text.charAt(nextValidChar);
            if (!TextUtil.isWhitespaceOrNonPrintable(ch) ||
                    // Only visible spaces (e.g. u3000) require a font which contains them. Control and format
                    // symbols (line breaks, zero width joiner, etc.) have no visible glyph, so they never
                    // require a font change.
                    // Special spaces (u2002, u2003, u2009, etc.) are emulated by the regular space glyph
                    // (see TextPreprocessingUtil), so they don't require a font change either.
                    (currentFont != null && isVisibleWhitespace(ch)
                        && !TextPreprocessingUtil.isEmulatedWhitespace(ch) && !currentFont.containsGlyph(ch)
                        && matchFont(ch, fontSelector, fontProvider, additionalFonts) != null)) {
                break;
            }
        }
        return nextValidChar;
    }

    private static boolean isVisibleWhitespace(char ch) {
        return Character.getType(ch) == Character.SPACE_SEPARATOR;
    }

    private static boolean isSignificantUnicodeScript(Character.UnicodeScript unicodeScript) {
        // Character.UnicodeScript.UNKNOWN will be handled as significant unicode script
        return unicodeScript != Character.UnicodeScript.COMMON && unicodeScript != Character.UnicodeScript.INHERITED;
    }

    private static int extractCodePoint(String text, int idx) {
        return TextUtil.isSurrogatePair(text, idx) ? TextUtil.convertToUtf32(text, idx) : (int) text.charAt(idx);
    }

    /**
     * Utility method to create PdfFont.
     *
     * @param fontInfo instance of FontInfo
     *
     * @return cached or just created PdfFont on success, otherwise null
     *
     * @see FontProvider#getPdfFont(FontInfo, FontSet)
     */
    private static PdfFont getPdfFont(FontInfo fontInfo, FontProvider fontProvider, FontSet additionalFonts) {
        return fontProvider.getPdfFont(fontInfo, additionalFonts);
    }
}
