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
public class SignatureSkippingHandlerProxyTest extends ExtendedITextTest {
    private static final String XMLDSIG_NAMESPACE = "http://www.w3.org/2000/09/xmldsig#";

    @Test
    public void prefixedSignatureIsSkippedTest() {
        String events = process("<root><a>before</a>"
                + "<ds:Signature xmlns:ds=\"" + XMLDSIG_NAMESPACE + "\"><ds:Object><b>inside</b></ds:Object>"
                + "</ds:Signature><c>after</c></root>");

        Assertions.assertEquals("<root><a>before</a><c>after</c></root>", events);
    }

    @Test
    public void defaultNamespaceSignatureIsSkippedTest() {
        String events = process("<root><Signature xmlns=\"" + XMLDSIG_NAMESPACE + "\"><Object><b>inside</b></Object>"
                + "</Signature><c>after</c></root>");

        Assertions.assertEquals("<root><c>after</c></root>", events);
    }

    @Test
    public void unusualPrefixSignatureIsSkippedTest() {
        String events = process("<root><x:Signature xmlns:x=\"" + XMLDSIG_NAMESPACE + "\"><b>inside</b>"
                + "</x:Signature><c>after</c></root>");

        Assertions.assertEquals("<root><c>after</c></root>", events);
    }

    @Test
    public void nestedSignatureIsSkippedUntilOuterEndTest() {
        String events = process("<root><ds:Signature xmlns:ds=\"" + XMLDSIG_NAMESPACE + "\"><ds:Object>"
                + "<ds:Signature><b>nested</b></ds:Signature><b>inside</b></ds:Object></ds:Signature>"
                + "<c>after</c></root>");

        Assertions.assertEquals("<root><c>after</c></root>", events);
    }

    @Test
    public void signatureFromOtherNamespaceIsReportedTest() {
        // Such element is not removed by the enveloped-signature transform, so it is covered by the digest.
        String events = process("<root><ds:Signature xmlns:ds=\"http://example.com/other\"><b>inside</b>"
                + "</ds:Signature></root>");

        Assertions.assertEquals("<root><Signature><b>inside</b></Signature></root>", events);
    }

    @Test
    public void unprefixedSignatureWithoutNamespaceIsReportedTest() {
        String events = process("<root><Signature><b>inside</b></Signature></root>");

        Assertions.assertEquals("<root><Signature><b>inside</b></Signature></root>", events);
    }

    private static String process(String xml) {
        RecordingXmlHandler handler = new RecordingXmlHandler();
        new XmlSaxProcessor().process(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),
                new SignatureSkippingHandlerProxy(handler));
        return handler.getEvents();
    }
}
