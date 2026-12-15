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
package com.itextpdf.signatures.validation.lotl;

import com.itextpdf.signatures.validation.lotl.xml.SignatureSkippingHandlerProxy;
import com.itextpdf.signatures.validation.lotl.xml.XmlSaxProcessor;
import com.itextpdf.test.ExtendedITextTest;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class XmlPivotsHandlerTest extends ExtendedITextTest {
    private static final String INJECTED_PIVOT = "attacker.example/eu-lotl-pivot-999.xml";
    private static final String SCHEME_INFORMATION_URI = "<SchemeInformationURI>"
            + "<URI xml:lang=\"en\">" + INJECTED_PIVOT + "</URI>"
            + "</SchemeInformationURI>";

    @Test
    public void pivotOutsideSignatureIsReadTest() {
        List<String> pivots = getPivots(createLotl(SCHEME_INFORMATION_URI, ""));

        Assertions.assertEquals(1, pivots.size());
        Assertions.assertEquals(INJECTED_PIVOT, pivots.get(0));
    }

    @Test
    public void pivotInsideSignatureIsIgnoredTest() {
        List<String> pivots = getPivots(createLotl("", SCHEME_INFORMATION_URI));

        Assertions.assertTrue(pivots.isEmpty());
    }

    private static List<String> getPivots(InputStream lotl) {
        XmlPivotsHandler pivotsHandler = new XmlPivotsHandler();
        new XmlSaxProcessor().process(lotl, new SignatureSkippingHandlerProxy(pivotsHandler));
        return pivotsHandler.getPivots();
    }

    private static InputStream createLotl(String schemeInformationContent, String signatureObjectContent) {
        String xml = "<TrustServiceStatusList xmlns=\"http://uri.etsi.org/02231/v2#\">"
                + "<SchemeInformation>" + schemeInformationContent + "</SchemeInformation>"
                + "<ds:Signature xmlns:ds=\"http://www.w3.org/2000/09/xmldsig#\">"
                + "<ds:Object>" + signatureObjectContent + "</ds:Object>"
                + "</ds:Signature>"
                + "</TrustServiceStatusList>";
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }
}
