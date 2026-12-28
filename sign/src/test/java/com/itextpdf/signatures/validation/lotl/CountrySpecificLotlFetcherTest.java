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
package com.itextpdf.signatures.validation.lotl;

import com.itextpdf.io.resolver.resource.IResourceRetriever;
import com.itextpdf.kernel.exceptions.PdfException;
import com.itextpdf.signatures.testutils.PemFileHelper;
import com.itextpdf.signatures.validation.AssertValidationReport;
import com.itextpdf.signatures.validation.report.ValidationReport.ValidationResult;
import com.itextpdf.test.ExtendedITextTest;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("BouncyCastleIntegrationTest")
public class CountrySpecificLotlFetcherTest extends ExtendedITextTest {
    private static final String SOURCE_FOLDER =
            "./src/test/resources/com/itextpdf/signatures/validation/lotl/CountrySpecificLotlFetcherTest/";
    private static final String CERTS_FOLDER = "./src/test/resources/com/itextpdf/signatures/certs/";
    private static final String TSL_LOCATION = "https://example.com/xx-trusted-list.xml";

    @Test
    public void countryListSignedByIdIsReadTest() throws IOException, CertificateException {
        CountrySpecificLotlFetcher.Result result = fetchCountryList("xx-tl-signed-by-id.xml");

        AssertValidationReport.assertThat(result.getLocalReport(), a -> a
                .hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0));
        Assertions.assertEquals(Collections.singletonList(readCertificate("rootRsa.pem")),
                getCertificates(result));
    }

    @Test
    public void signedValuesInCdataAreReadTest() throws IOException, CertificateException {
        // The signed values of xx-tl-signed-by-id.xml were wrapped in CDATA sections after signing. Canonicalization
        // replaces them with their text, so the signature stays valid and the values must be read as usual.
        CountrySpecificLotlFetcher.Result result = fetchCountryList("xx-tl-signed-by-id-cdata.xml");

        AssertValidationReport.assertThat(result.getLocalReport(), a -> a
                .hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0));
        Assertions.assertEquals(Collections.singletonList(readCertificate("rootRsa.pem")),
                getCertificates(result));
        Assertions.assertEquals(1, result.getContexts().size());
        CountryServiceContext context = (CountryServiceContext) result.getContexts().get(0);
        Assertions.assertEquals("http://uri.etsi.org/TrstSvc/Svctype/CA/QC", context.getServiceType());
        ServiceChronologicalInfo info = context.getCurrentChronologicalInfo();
        Assertions.assertEquals("http://uri.etsi.org/TrstSvc/TrustedList/Svcstatus/granted", info.getServiceStatus());
        Assertions.assertEquals(LocalDateTime.of(2020, 1, 1, 0, 0), info.getServiceStatusStartingTime());
    }

    @Test
    public void unsignedContentAroundSignedCountryListTest() throws IOException, CertificateException {
        CountrySpecificLotlFetcher.Result result = fetchCountryList("xx-tl-signed-by-id-wrapped.xml");

        // The signature only covers the inner TrustServiceStatusList, not the document root, so the list is rejected
        // and nothing from it, neither the signed nor the unsigned services, is collected.
        AssertValidationReport.assertThat(result.getLocalReport(), a -> a
                .hasStatus(ValidationResult.INVALID)
                .hasLogItem(la -> la
                        .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                        .withMessage(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION_EXCEPTION)
                        .withExceptionCauseType(PdfException.class)
                ));
        Assertions.assertEquals(XmlValidationUtils.DOCUMENT_ROOT_NOT_SIGNED,
                result.getLocalReport().getFailures().get(0).getExceptionCause().getMessage());
        Assertions.assertTrue(result.getContexts().isEmpty());
    }

    private static CountrySpecificLotlFetcher.Result fetchCountryList(String fileName)
            throws IOException, CertificateException {
        // Stands in for the XX pointer's certificate taken from the Lotl.
        List<Certificate> lotlCertificates = Collections.singletonList(readCertificate("intermediateRsa.pem"));
        CountrySpecificLotl countrySpecificLotl = new CountrySpecificLotl("XX", TSL_LOCATION,
                "application/vnd.etsi.tsl+xml");

        try (EuropeanLotlService lotlService = new EuropeanLotlService(
                new LotlFetchingProperties(new RemoveOnFailingCountryData()))) {
            lotlService.withCustomResourceRetriever(new SingleFileRetriever(SOURCE_FOLDER + fileName));
            Map<String, CountrySpecificLotlFetcher.Result> results = new CountrySpecificLotlFetcher(lotlService)
                    .validateCountrySpecificFiles(lotlCertificates, Collections.singletonList(countrySpecificLotl),
                            lotlService);
            Assertions.assertEquals(1, results.size());
            return new ArrayList<>(results.values()).get(0);
        }
    }

    private static List<Certificate> getCertificates(CountrySpecificLotlFetcher.Result result) {
        List<Certificate> certificates = new ArrayList<>();
        for (IServiceContext context : result.getContexts()) {
            certificates.addAll(context.getCertificates());
        }
        return certificates;
    }

    private static Certificate readCertificate(String fileName) throws IOException, CertificateException {
        return PemFileHelper.readFirstChain(CERTS_FOLDER + fileName)[0];
    }

    private static final class SingleFileRetriever implements IResourceRetriever {
        private final String filePath;

        SingleFileRetriever(String filePath) {
            this.filePath = filePath;
        }

        @Override
        public InputStream getInputStreamByUrl(URL url) {
            throw new UnsupportedOperationException();
        }

        @Override
        public byte[] getByteArrayByUrl(URL url) throws IOException {
            return TSL_LOCATION.equals(url.toString()) ? Files.readAllBytes(Paths.get(filePath)) : null;
        }
    }
}
