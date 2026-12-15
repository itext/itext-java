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
package com.itextpdf.signatures.validation.lotl.xml;

import com.itextpdf.test.ExtendedITextTest;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class HandlerProxyTest extends ExtendedITextTest {
    @Test
    public void allEventsAreForwardedTest() {
        String events = process("<root><a id=\"1\" xml:lang=\"en\">text</a><b/></root>");

        Assertions.assertEquals("<root><a id=\"1\" xml:lang=\"en\">text</a><b></b></root>", events);
    }

    @Test
    public void signatureContentIsForwardedTest() {
        String events = process("<root><ds:Signature xmlns:ds=\"http://www.w3.org/2000/09/xmldsig#\">"
                + "<ds:Object><b>inside</b></ds:Object></ds:Signature><c>after</c></root>");

        Assertions.assertEquals("<root><Signature><Object><b>inside</b></Object></Signature><c>after</c></root>",
                events);
    }

    private static String process(String xml) {
        RecordingXmlHandler handler = new RecordingXmlHandler();
        new XmlSaxProcessor().process(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),
                new HandlerProxy(handler));
        return handler.getEvents();
    }
}
