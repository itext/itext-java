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
package com.itextpdf.styledxmlparser.resolver.resource;

import com.itextpdf.commons.actions.NamespaceConstant;
import com.itextpdf.styledxmlparser.exceptions.StyledXMLParserException;
import com.itextpdf.test.ExtendedITextTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class UriEncodeUtilTest extends ExtendedITextTest {
    // U+1F310 GLOBE WITH MERIDIANS, encoded in UTF-16 as the surrogate pair D83C DF10
    private static final String GLOBE_EMOJI = "\uD83C\uDF10";

    @Test
    public void unreservedAndReservedCharactersAreNotEncodedTest() {
        String uri = "https://user@example.com:8080/a-b_c.d~e/f;g=h,i+j*k(l)m!n$o&p'q[r]?s=t#u";
        String encoded = UriEncodeUtil.encode(uri);
        Assertions.assertEquals(uri, encoded);
        // Nothing to change, so the original instance is returned
        Assertions.assertSame(uri, encoded);
    }

    @Test
    public void emptyStringTest() {
        Assertions.assertEquals("", UriEncodeUtil.encode(""));
    }

    @Test
    public void backslashIsReplacedWithSlashTest() {
        Assertions.assertEquals("C:/folder/file.png", UriEncodeUtil.encode("C:\\folder\\file.png"));
    }

    @Test
    public void spaceIsEncodedTest() {
        Assertions.assertEquals("my%20file.png", UriEncodeUtil.encode("my file.png"));
    }

    @Test
    public void alreadyEncodedSequenceIsPreservedTest() {
        Assertions.assertEquals("my%20file%2Fname.png", UriEncodeUtil.encode("my%20file%2Fname.png"));
    }

    @Test
    public void percentNotFollowedByHexIsEncodedTest() {
        Assertions.assertEquals("100%25zz", UriEncodeUtil.encode("100%zz"));
    }

    @Test
    public void trailingPercentIsEncodedTest() {
        Assertions.assertEquals("100%25", UriEncodeUtil.encode("100%"));
        Assertions.assertEquals("a%254", UriEncodeUtil.encode("a%4"));
    }

    @Test
    public void onlyFirstHashIsKeptTest() {
        Assertions.assertEquals("page.html#a%23b%23c", UriEncodeUtil.encode("page.html#a#b#c"));
    }

    @Test
    public void latinSupplementCharacterIsEncodedAsUtf8Test() {
        Assertions.assertEquals("caf%C3%A9.png", UriEncodeUtil.encode("caf\u00e9.png"));
    }

    @Test
    public void cjkCharactersAreEncodedAsUtf8Test() {
        // 在线阅读
        Assertions.assertEquals("%E5%9C%A8%E7%BA%BF%E9%98%85%E8%AF%BB",
                UriEncodeUtil.encode("\u5728\u7EBF\u9605\u8BFB"));
    }

    @Test
    public void surrogatePairIsEncodedAsSingleCodePointTest() {
        Assertions.assertEquals("%F0%9F%8C%90", UriEncodeUtil.encode(GLOBE_EMOJI));
    }

    @Test
    public void severalSurrogatePairsInRowTest() {
        Assertions.assertEquals("%F0%9F%8C%90%F0%9F%8C%90", UriEncodeUtil.encode(GLOBE_EMOJI + GLOBE_EMOJI));
    }

    @Test
    public void urlWithEmojiAndCjkTest() {
        String url = "https://example.com/images/" + GLOBE_EMOJI + "_\u5728\u7EBF-image.svg?style=flat";
        Assertions.assertEquals("https://example.com/images/%F0%9F%8C%90_%E5%9C%A8%E7%BA%BF-image.svg?style=flat",
                UriEncodeUtil.encode(url));
    }

    @Test
    public void encodedRunsDoNotLeakIntoEachOtherTest() {
        // A long run of characters to encode followed by a shorter one: the shorter run
        // must not contain leftovers of the previous one
        String s = "a" + GLOBE_EMOJI + "\u5728\u7EBF b\u00e9c";
        Assertions.assertEquals("a%F0%9F%8C%90%E5%9C%A8%E7%BA%BF%20b%C3%A9c", UriEncodeUtil.encode(s));
    }

    @Test
    public void loneHighSurrogateDoesNotThrowTest() {
        // Malformed UTF-16 is replaced with '?' (%3F) in Java and with U+FFFD (%EF%BF%BD) in .NET
        boolean isJava = "com.itextpdf".equals(NamespaceConstant.ITEXT);
        String expected = isJava ? "%3Fa" : "%EF%BF%BDa";
        Assertions.assertEquals(expected, UriEncodeUtil.encode("\uD83Ca"));
    }

    @Test
    public void loneHighSurrogateAtEndDoesNotThrowTest() {
        // Malformed UTF-16 is replaced with '?' (%3F) in Java and with U+FFFD (%EF%BF%BD) in .NET
        boolean isJava = "com.itextpdf".equals(NamespaceConstant.ITEXT);
        String expected = isJava ? "a%3F" : "a%EF%BF%BD";
        Assertions.assertEquals(expected, UriEncodeUtil.encode("a\uD83C"));
    }

    @Test
    public void loneLowSurrogateDoesNotThrowTest() {
        // Malformed UTF-16 is replaced with '?' (%3F) in Java and with U+FFFD (%EF%BF%BD) in .NET
        boolean isJava = "com.itextpdf".equals(NamespaceConstant.ITEXT);
        String expected = isJava ? "a%3F" : "a%EF%BF%BD";
        Assertions.assertEquals(expected, UriEncodeUtil.encode("a\uDF10"));
    }

    @Test
    public void customEncodingTest() {
        Assertions.assertEquals("caf%E9.png", UriEncodeUtil.encode("caf\u00e9.png", "ISO-8859-1"));
    }

    @Test
    public void nullEncodingThrowsTest() {
        Assertions.assertThrows(StyledXMLParserException.class, () -> UriEncodeUtil.encode("a b", null));
    }
}
