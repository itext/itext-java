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
import com.itextpdf.io.font.otf.GlyphLine;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.layout.font.selectorstrategy.BestMatchFontSelectorStrategy.BestMatchFontSelectorStrategyFactory;
import com.itextpdf.test.ExtendedITextTest;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

@Tag("UnitTest")
public class BestMatchFontSelectorStrategyTest extends ExtendedITextTest {
    @Test
    public void twoDiacriticsInRowTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithFreeSansAndTNR(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                "L with accent: \u004f\u0301\u0302 abc");
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals("L with accent: ", result.get(0).getFirst().toString());
        Assertions.assertEquals("\u004f\u0301\u0302", result.get(1).getFirst().toString());
        Assertions.assertEquals(" abc", result.get(2).getFirst().toString());
        // Diacritics and symbol were separated, but the font is the same
        Assertions.assertEquals(result.get(0).getSecond(), result.get(2).getSecond());
    }

    @Test
    public void oneDiacriticTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithFreeSansAndTNR(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                "L with accent: \u004f\u0302 abc");
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals("L with accent: ", result.get(0).getFirst().toString());
        Assertions.assertEquals("\u004f\u0302", result.get(1).getFirst().toString());
        Assertions.assertEquals(" abc", result.get(2).getFirst().toString());
        Assertions.assertNotEquals(result.get(0).getSecond(), result.get(1).getSecond());
    }

    @Test
    public void oneDiacriticWithUnsupportedFontTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithTNR(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                "L with accent: \u004f\u0302 abc");
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("L with accent: \u004f abc", result.get(0).getFirst().toString());
    }

    @Test
    public void diacriticFontDoesnotContainPreviousSymbolTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithNotoSans(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                "Ми\u0301ръ (mírə)");
        Assertions.assertEquals(5, result.size());
        Assertions.assertEquals("Ми", result.get(0).getFirst().toString());
        Assertions.assertEquals("\u0301", result.get(1).getFirst().toString());
        Assertions.assertEquals("ръ (mír", result.get(2).getFirst().toString());
        Assertions.assertEquals("ə", result.get(3).getFirst().toString());
        Assertions.assertEquals(")", result.get(4).getFirst().toString());
        Assertions.assertEquals(result.get(0).getSecond(), result.get(2).getSecond());
    }


    @Test
    public void oneDiacriticWithOneSupportedFontTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithFreeSans(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                "L with accent: \u004f\u0302 abc");
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("L with accent: \u004f\u0302 abc", result.get(0).getFirst().toString());
    }

    @Test
    public void surrogatePairsTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithOldItalic(new BestMatchFontSelectorStrategyFactory());

        // this text contains three successive surrogate pairs
        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                "text \uD800\uDF10\uD800\uDF00\uD800\uDF11 text");
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals("text", result.get(0).getFirst().toString());
        Assertions.assertEquals(" \uD800\uDF10\uD800\uDF00\uD800\uDF11 ", result.get(1).getFirst().toString());
        Assertions.assertEquals("text", result.get(2).getFirst().toString());
        Assertions.assertEquals(result.get(0).getSecond(), result.get(2).getSecond());
    }

    @Test
    public void simpleThreeFontTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithLimitedThreeFonts(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines("abcdefxyz");
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals("abc", result.get(0).getFirst().toString());
        Assertions.assertEquals("def", result.get(1).getFirst().toString());
        Assertions.assertEquals("xyz", result.get(2).getFirst().toString());
    }

    @Test
    public void threeFontWithSpacesTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithLimitedThreeFonts(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(" axadefa ");
        Assertions.assertEquals(5, result.size());
        Assertions.assertEquals(" a", result.get(0).getFirst().toString());
        Assertions.assertEquals("x", result.get(1).getFirst().toString());
        Assertions.assertEquals("a", result.get(2).getFirst().toString());
        Assertions.assertEquals("def", result.get(3).getFirst().toString());
        Assertions.assertEquals("a ", result.get(4).getFirst().toString());
    }

    @Test
    public void windowsLineEndingsTest() {
        IFontSelectorStrategy strategy =
                FontSelectorTestsUtil.createStrategyWithFreeSans(new BestMatchFontSelectorStrategyFactory());

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines("Hello\r\n   World!\r\n ");
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("Hello\r\n   World!\r\n ", result.get(0).getFirst().toString());
    }

    @Test
    public void windowsLineEndings2Test() {
        final String text = "Hello\r\n   World!\r\n ";
        for (IFontSelectorStrategy strategy : createFreeSansAndCjkStrategies()) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(text);
            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals(text, result.get(0).getFirst().toString());
        }
    }

    @Test
    public void chineseNotSymbolTest() {
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithSymbolFont(
                new BestMatchFontSelectorStrategyFactory());
        final String chinese = "佗";

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(chinese);
        Assertions.assertEquals(1, result.size());

        final String resultedString = result.get(0).getFirst().toString();
        Assertions.assertNotEquals(chinese, resultedString);
        Assertions.assertEquals("", resultedString);
    }

    @Test
    public void nonSignificantRequiresFontChangeToRightTest() {
        List<IFontSelectorStrategy> strategies = createFreeSansAndCjkStrategies();
        for (int i = 0; i < strategies.size(); i++) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategies.get(i).getGlyphLines(
                    // u3000 is ideographicSpace from CJK, the same as u5F53 and u65B9
                    "EC50:\u3000\u5F53\u65B9");

            if (i == 0) {
                Assertions.assertEquals(2, result.size());
                Assertions.assertEquals("EC50:", result.get(0).getFirst().toString());
                Assertions.assertEquals("\u3000\u5F53\u65B9", result.get(1).getFirst().toString());
            } else {
                Assertions.assertEquals(1, result.size());
                Assertions.assertEquals("EC50:\u3000\u5F53\u65B9", result.get(0).getFirst().toString());
            }
        }
    }

    @Test
    public void nonSignificantRequiresFontChangeToLeftTest() {
        List<IFontSelectorStrategy> strategies = createFreeSansAndCjkStrategies();
        for (int i = 0; i < strategies.size(); i++) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategies.get(i).getGlyphLines(
                    // u3000 is ideographicSpace from CJK, the same as u5F53 and u65B9
                    "\u5F53\u65B9\u3000:EC50");

            if (i == 0) {
                Assertions.assertEquals(2, result.size());
                Assertions.assertEquals("\u5F53\u65B9\u3000", result.get(0).getFirst().toString());
                Assertions.assertEquals(":EC50", result.get(1).getFirst().toString());
            } else {
                Assertions.assertEquals(1, result.size());
                Assertions.assertEquals("\u5F53\u65B9\u3000:EC50", result.get(0).getFirst().toString());
            }
        }
    }

    @Test
    public void nonSignificantRequiresFontChangeBetweenSameFontsTest() {
        List<IFontSelectorStrategy> strategies = createFreeSansAndCjkStrategies();
        for (int i = 0; i < strategies.size(); i++) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategies.get(i).getGlyphLines(
                    // u3000 is ideographicSpace from CJK
                    "EC50:\u3000:EC50");

            if (i == 0) {
                Assertions.assertEquals(3, result.size());
                Assertions.assertEquals("EC50:", result.get(0).getFirst().toString());
                Assertions.assertEquals("\u3000", result.get(1).getFirst().toString());
                Assertions.assertEquals(":EC50", result.get(2).getFirst().toString());
            } else {
                Assertions.assertEquals(1, result.size());
                Assertions.assertEquals("EC50:\u3000:EC50", result.get(0).getFirst().toString());
            }
        }
    }

    @Test
    public void nonSignificantAtStartRequiresFontChangeTest() {
        List<IFontSelectorStrategy> strategies = createFreeSansAndCjkStrategies();
        for (int i = 0; i < strategies.size(); i++) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategies.get(i).getGlyphLines(
                    // u3000 is ideographicSpace from CJK
                    "\u3000\u3000:EC50");

            if (i == 0) {
                Assertions.assertEquals(2, result.size());
                Assertions.assertEquals("\u3000\u3000", result.get(0).getFirst().toString());
                Assertions.assertEquals(":EC50", result.get(1).getFirst().toString());
            } else {
                Assertions.assertEquals(1, result.size());
                Assertions.assertEquals("\u3000\u3000:EC50", result.get(0).getFirst().toString());
            }
        }
    }

    @Test
    public void lineEndDoesNotRequireFontChangeBetweenSameFontsTest() {
        for (IFontSelectorStrategy strategy : createFreeSansAndCjkStrategies()) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                    "EC50:\n:EC50");

            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("EC50:\n:EC50", result.get(0).getFirst().toString());
        }
    }

    @Test
    public void zeroWidthJoinerDoesNotRequireFontChangeTest() {
        IFontSelectorStrategy strategy =
                FontSelectorTestsUtil.createStrategyWithTNRAndNotoSans(new BestMatchFontSelectorStrategyFactory());
        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                // u200D (zero width joiner) is invisible, so no other font is required for it
                "EC50:\u200D:EC50");

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("EC50:\u200D:EC50", result.get(0).getFirst().toString());
    }

    @Test
    public void emulatedSpaceDoesNotRequireFontChangeTest() {
        List<IFontSelectorStrategy> strategies = createFreeSansAndCjkStrategies();
        for (int i = 0; i < strategies.size(); i++) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategies.get(i).getGlyphLines(
                    // u2002 (en space) is absent in FreeSans, but present in CJK. It is emulated by the regular space
                    // glyph, so no font change is required
                    "EC50:\u2002:EC50");

            Assertions.assertEquals(1, result.size());
            if (i == 0) {
                Assertions.assertEquals("EC50: :EC50", result.get(0).getFirst().toString());
            } else {
                Assertions.assertEquals("EC50:\u2002:EC50", result.get(0).getFirst().toString());
            }
        }
    }

    @Test
    public void nonSignificantScriptAtStartDoesNotSplitTextTest() {
        for (IFontSelectorStrategy strategy : createFreeSansAndCjkStrategies()) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                    // u1680 (ogham space mark) is whitespace, its script must not split the text
                    "\u1680EC50 here");

            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("\u1680EC50 here", result.get(0).getFirst().toString());
        }
    }

    @Test
    public void nonSignificantRequiresFontChangeToNullFontTest() {
        for (IFontSelectorStrategy strategy : createFreeSansAndCjkStrategies()) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(
                    // u3000 is ideographicSpace from CJK, uD800 + uDF10 is surrogate pair with no font
                    "EC50:\u3000\uD800\uDF10");

            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("EC50:\u3000\uD800\uDF10", result.get(0).getFirst().toString());
        }
    }

    @Test
    public void leadingSpaceBeforeIdeographicSpaceIsWrittenByNextFontTest() {
        // CJK is the first font (contains the space and u3000), FreeSans (hebrew) doesn't contain u3000
        IFontSelectorStrategy strategy = FontSelectorTestsUtil.createStrategyWithNotoSansCJKAndFreeSans(
                new BestMatchFontSelectorStrategyFactory());
        // u05D0 is hebrew letter, u3000 is ideographicSpace from CJK
        final String text = "\u05D0 \u3000\u05D0";

        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines(text);

        final StringBuilder resultText = new StringBuilder();
        for (Tuple2<GlyphLine, PdfFont> line : result) {
            resultText.append(line.getFirst().toString());
        }

        Assertions.assertEquals(text, resultText.toString());
        // The space and u3000 must be written by the font which contains them
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals("\u05D0", result.get(0).getFirst().toString());
        Assertions.assertEquals(" \u3000", result.get(1).getFirst().toString());
        Assertions.assertEquals("\u05D0", result.get(2).getFirst().toString());
        Assertions.assertNotEquals(result.get(0).getSecond(), result.get(1).getSecond());
        Assertions.assertEquals(result.get(0).getSecond(), result.get(2).getSecond());
    }

    @Test
    public void ideographicSpaceAtTextEndRequiresFontChangeTest() {
        // FreeSans is the best match font, but it doesn't contain u3000 (ideographicSpace from CJK)
        IFontSelectorStrategy strategy =
                FontSelectorTestsUtil.createStrategyWithFreeSansAndNotoSansCJK(new BestMatchFontSelectorStrategyFactory());
        final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines("EC50:\u3000");

        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("EC50:", result.get(0).getFirst().toString());
        Assertions.assertEquals("\u3000", result.get(1).getFirst().toString());
        Assertions.assertNotEquals(result.get(0).getSecond(), result.get(1).getSecond());
        Assertions.assertTrue(result.get(1).getSecond().containsGlyph(0x3000));
    }

    @Test
    public void onlyIdeographicSpaceRequiresFontChangeTest() {
        for (IFontSelectorStrategy strategy : createFreeSansAndCjkStrategies()) {
            final List<Tuple2<GlyphLine, PdfFont>> result = strategy.getGlyphLines("\u3000");

            Assertions.assertEquals(1, result.size());
            Assertions.assertEquals("\u3000", result.get(0).getFirst().toString());
            Assertions.assertTrue(result.get(0).getSecond().containsGlyph(0x3000));
        }
    }

    private static List<IFontSelectorStrategy> createFreeSansAndCjkStrategies() {
        final List<IFontSelectorStrategy> strategies = new ArrayList<>();
        strategies.add(FontSelectorTestsUtil.createStrategyWithFreeSansAndNotoSansCJK(
                new BestMatchFontSelectorStrategyFactory()));
        strategies.add(FontSelectorTestsUtil.createStrategyWithNotoSansCJKAndFreeSans(
                new BestMatchFontSelectorStrategyFactory()));
        return strategies;
    }
}
