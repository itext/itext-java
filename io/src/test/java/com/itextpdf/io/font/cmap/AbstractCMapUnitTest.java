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
package com.itextpdf.io.font.cmap;

import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.test.ExtendedITextTest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class AbstractCMapUnitTest extends ExtendedITextTest {

    @Test
    public void rangeOfMaxSizeIsAllowedTest() {
        TestDummyCMap cmap = new TestDummyCMap();

        // 3-byte codes: the limit is on the number of codes in the range, not on the code length
        cmap.addRange(str(0x00, 0x00, 0x00), str(0x00, 0xFF, 0xFF), new CMapObject(CMapObject.NUMBER, 0));

        Assertions.assertEquals(65536, cmap.marks.size());
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = IoLogMessageConstant.CMAP_RANGE_IS_TOO_LARGE))
    public void rangeOverMaxSizeIsRejectedTest() {
        TestDummyCMap cmap = new TestDummyCMap();
        CMapObject code = new CMapObject(CMapObject.NUMBER, 0);

        cmap.addRange(str(0x00, 0x00, 0x00), str(0x01, 0x00, 0x00), code);

        Assertions.assertTrue(cmap.marks.isEmpty());
    }

    @Test
    public void narrowFourByteRangeCrossingSignBoundaryTest() {
        TestDummyCMap cmap = new TestDummyCMap();

        // The range is tiny, but start is positive and end is negative if interpreted as a signed int
        cmap.addRange(str(0x7F, 0xFF, 0xFF, 0xFF), str(0x80, 0x00, 0x00, 0x00), new CMapObject(CMapObject.NUMBER, 0));

        Assertions.assertEquals(Arrays.asList(str(0x7F, 0xFF, 0xFF, 0xFF), str(0x80, 0x00, 0x00, 0x00)), cmap.marks);
    }

    /**
     * Converts unsigned byte values to a string with one char per byte, which is how codes are passed around in CMaps.
     */
    private static String str(int... unsignedBytes) {
        StringBuilder sb = new StringBuilder();
        for (int b : unsignedBytes) {
            sb.append((char) b);
        }
        return sb.toString();
    }

    /**
     * Minimalistic {@link AbstractCMap} that only records the chars passed to {@link #addChar}.
     */
    private static class TestDummyCMap extends AbstractCMap {
        final List<String> marks = new ArrayList<>();

        @Override
        void addChar(String passedChar, CMapObject code) {
            marks.add(passedChar);
        }
    }
}
