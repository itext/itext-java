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

import com.itextpdf.test.ExtendedITextTest;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;


@Tag("IntegrationTest")
public class XmlCountryRetrieverTest extends ExtendedITextTest {

    private static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/signatures/validation/lotl" +
            "/XmlCertificateRetrieverTest/";
    private static final String INJECTED_TSL_LOCATION = "attacker.example/tl.xml";
    private static final String OTHER_TSL_POINTER = "<OtherTSLPointer>"
            + "<TSLLocation>" + INJECTED_TSL_LOCATION + "</TSLLocation>"
            + "<AdditionalInformation>"
            + "<OtherInformation><SchemeTerritory>XX</SchemeTerritory></OtherInformation>"
            + "<OtherInformation><MimeType>application/vnd.etsi.tsl+xml</MimeType></OtherInformation>"
            + "</AdditionalInformation>"
            + "</OtherTSLPointer>";


    @Test
    public void readLotlCertificatesTest() throws IOException {
        String xmlPath = SOURCE_FOLDER + "eu-lotl.xml";
        XmlCountryRetriever xmlCountryRetriever = new XmlCountryRetriever();
        List<CountrySpecificLotl> otherCountryList =
                xmlCountryRetriever.getAllCountriesLotlFilesLocation(
                        Files.newInputStream(Paths.get(xmlPath)),
                        new LotlFetchingProperties(new ThrowExceptionOnFailingCountryData()));

        Assertions.assertEquals(32, otherCountryList.size());

        for (CountrySpecificLotl countrySpecificLotl : otherCountryList) {
            Assertions.assertNotNull(countrySpecificLotl.getSchemeTerritory(),
                    "Scheme territory should not be null for country: " +
                            countrySpecificLotl.getTslLocation());
            Assertions.assertNotNull(countrySpecificLotl.getTslLocation(),
                    "TSL location should not be null for country: " +
                            countrySpecificLotl.getSchemeTerritory());
        }
    }

    @Test
    public void tslPointerOutsideSignatureIsReadTest() {
        List<CountrySpecificLotl> otherCountryList = new XmlCountryRetriever().getAllCountriesLotlFilesLocation(
                createLotl(OTHER_TSL_POINTER, ""),
                new LotlFetchingProperties(new ThrowExceptionOnFailingCountryData()));

        Assertions.assertEquals(1, otherCountryList.size());
        Assertions.assertEquals("XX", otherCountryList.get(0).getSchemeTerritory());
        Assertions.assertEquals(INJECTED_TSL_LOCATION, otherCountryList.get(0).getTslLocation());
    }

    @Test
    public void tslPointerInsideSignatureIsIgnoredTest() {
        List<CountrySpecificLotl> otherCountryList = new XmlCountryRetriever().getAllCountriesLotlFilesLocation(
                createLotl("", OTHER_TSL_POINTER),
                new LotlFetchingProperties(new ThrowExceptionOnFailingCountryData()));

        Assertions.assertTrue(otherCountryList.isEmpty());
    }

    private static InputStream createLotl(String pointersContent, String signatureObjectContent) {
        String xml = "<TrustServiceStatusList xmlns=\"http://uri.etsi.org/02231/v2#\">"
                + "<SchemeInformation><PointersToOtherTSL>" + pointersContent + "</PointersToOtherTSL>"
                + "</SchemeInformation>"
                + "<ds:Signature xmlns:ds=\"http://www.w3.org/2000/09/xmldsig#\">"
                + "<ds:Object>" + signatureObjectContent + "</ds:Object>"
                + "</ds:Signature>"
                + "</TrustServiceStatusList>";
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }
}
