/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2027 Apryse Group NV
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

import com.itextpdf.kernel.exceptions.PdfException;
import com.itextpdf.test.ExtendedITextTest;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

@Tag("UnitTest")
public class XmlSaxProcessorTest extends ExtendedITextTest {
    private static final String SIGNED_XML = "<root><ds:Signature xmlns:ds=\"http://www.w3.org/2000/09/xmldsig#\">"
            + "<b>inside</b></ds:Signature><c>after</c></root>";

    @Test
    public void saxHandlerReceivesNamespaceAwareEventsTest() {
        final StringBuilder events = new StringBuilder();
        new XmlSaxProcessor().process(toStream(SIGNED_XML), new DefaultHandler() {
            @Override
            public void startElement(String uri, String localName, String qName, Attributes attributes) {
                events.append('{').append(uri).append('}').append(localName).append(';');
            }
        });

        Assertions.assertEquals("{}root;{http://www.w3.org/2000/09/xmldsig#}Signature;{}b;{}c;", events.toString());
    }

    @Test
    public void deprecatedProcessForwardsSignatureContentTest() {
        RecordingXmlHandler handler = new RecordingXmlHandler();
        new XmlSaxProcessor().process(toStream(SIGNED_XML), handler);

        Assertions.assertEquals("<root><Signature><b>inside</b></Signature><c>after</c></root>", handler.getEvents());
    }

    @Test
    public void cdataIsReportedAsCharactersTest() {
        // Canonicalization replaces CDATA sections with their text, so they are covered by the signature like text.
        RecordingXmlHandler handler = new RecordingXmlHandler();
        new XmlSaxProcessor().process(toStream("<root><a>plain <![CDATA[cdata]]> plain</a><b><![CDATA[only]]></b>"
                + "</root>"), new HandlerProxy(handler));

        Assertions.assertEquals("<root><a>plain cdata plain</a><b>only</b></root>", handler.getEvents());
    }

    @Test
    public void malformedXmlThrowsPdfExceptionTest() {
        Assertions.assertThrows(PdfException.class, () -> new XmlSaxProcessor().process(toStream("<root><a></root>"),
                new HandlerProxy(new RecordingXmlHandler())));
    }

    private static InputStream toStream(String xml) {
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }
}
