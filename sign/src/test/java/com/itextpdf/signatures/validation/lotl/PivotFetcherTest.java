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

import com.itextpdf.io.resolver.resource.IResourceRetriever;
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
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("BouncyCastleIntegrationTest")
public class PivotFetcherTest extends ExtendedITextTest {
    private static final String SOURCE_FOLDER =
            "./src/test/resources/com/itextpdf/signatures/validation/lotl/PivotFetcherTest/";
    private static final String CERTS_FOLDER = "./src/test/resources/com/itextpdf/signatures/certs/";
    private static final String PIVOT_URL = "https://ec.europa.eu/tools/lotl/eu-lotl-pivot-1.xml";

    @Test
    public void lotlSignedByLotlKeyFromPivotIsValidTest() throws IOException, CertificateException {
        PivotFetcher.Result result = downloadAndValidatePivotFiles("eu-lotl-signed-by-lotl-key.xml");

        AssertValidationReport.assertThat(result.getLocalReport(), a -> a
                .hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0));
    }

    @Test
    public void lotlSignedByCountryKeyFromPivotTest() throws IOException, CertificateException {
        // The pivot is trusted through the Official Journal certificate and lists the country certificate only as
        // the signer of the XX trusted list. It must not be accepted as a signer of the next pivot or of the Lotl.
        PivotFetcher.Result result = downloadAndValidatePivotFiles("eu-lotl-signed-by-country-key.xml");

        // TODO DEVSIX-10442: certificates from country pointers must not be trusted for the pivot chain,
        //  the expected status is INVALID.
        AssertValidationReport.assertThat(result.getLocalReport(), a -> a
                .hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0));
    }

    private static PivotFetcher.Result downloadAndValidatePivotFiles(String lotlFileName)
            throws IOException, CertificateException {
        // Stands in for the certificates published in the Official Journal.
        List<Certificate> officialJournalCertificates = Collections.singletonList(
                PemFileHelper.readFirstChain(CERTS_FOLDER + "signCertRsa01.pem")[0]);
        byte[] lotl = Files.readAllBytes(Paths.get(SOURCE_FOLDER + lotlFileName));

        try (EuropeanLotlService lotlService = new EuropeanLotlService(
                new LotlFetchingProperties(new RemoveOnFailingCountryData()))) {
            lotlService.withCustomResourceRetriever(new PivotRetriever());
            return new PivotFetcher(lotlService).downloadAndValidatePivotFiles(lotl, officialJournalCertificates);
        }
    }

    private static final class PivotRetriever implements IResourceRetriever {
        @Override
        public InputStream getInputStreamByUrl(URL url) {
            throw new UnsupportedOperationException();
        }

        @Override
        public byte[] getByteArrayByUrl(URL url) throws IOException {
            if (PIVOT_URL.equals(url.toString())) {
                return Files.readAllBytes(Paths.get(SOURCE_FOLDER + "eu-lotl-pivot-1.xml"));
            }
            return null;
        }
    }
}
