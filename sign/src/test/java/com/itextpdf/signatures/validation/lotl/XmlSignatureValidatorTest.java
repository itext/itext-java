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

import com.itextpdf.commons.utils.FileUtil;
import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.kernel.exceptions.PdfException;
import com.itextpdf.signatures.testutils.PemFileHelper;
import com.itextpdf.signatures.validation.AssertValidationReport;
import com.itextpdf.signatures.validation.TrustedCertificatesStore;
import com.itextpdf.signatures.validation.ValidatorChainBuilder;
import com.itextpdf.signatures.validation.context.CertificateSources;
import com.itextpdf.signatures.validation.context.ValidatorContext;
import com.itextpdf.signatures.validation.context.ValidatorContexts;
import com.itextpdf.signatures.validation.report.ValidationReport;
import com.itextpdf.signatures.validation.report.ValidationReport.ValidationResult;
import com.itextpdf.test.ExtendedITextTest;

import java.io.IOException;
import java.io.InputStream;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("BouncyCastleIntegrationTest")
public class XmlSignatureValidatorTest extends ExtendedITextTest {
    private static final String SRC = "./src/test/resources/com/itextpdf/signatures/validation/lotl/XmlSignatureValidatorTest/";
    private static final String CERTS_SRC = "./src/test/resources/com/itextpdf/signatures/certs/";

    @Test
    public void lotlXmlValidationTest() throws CertificateException, IOException {
        String chainName = SRC + "lotl_signing_cert.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "lotl.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void signedXmlContentModifiedTest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlContentModified.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION_FAILED)
                    ));
        }
    }

    @Test
    public void signedXmlSignatureModifiedTest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlSignatureModified.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION_FAILED)
                    ));
        }
    }

    @Test
    public void signedXmlSignedInfoModifiedTest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlSignedInfoModified.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION_FAILED)
                    ));
        }
    }

    @Test
    public void signedXmlWithBrokenCertTest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithBrokenCert.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION_EXCEPTION)
                    ));
        }
    }

    @Test
    public void signedXmlWithoutKeyInfoTest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithoutKeyInfo.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION_EXCEPTION)
                            .withExceptionCauseType(PdfException.class)
                    ));
        }
    }

    @Test
    public void xmlValidationRSATest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithRSA.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void xmlValidationDSATest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_dsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithDSA.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void xmlValidationECDSA_SHA1Test() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_ecdsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithECDSA_SHA1.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void xmlValidationECDSA_SHA256Test() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_ecdsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithECDSA_SHA256.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void xmlValidationECDSA_SHA384Test() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_ecdsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithECDSA_SHA384.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void xmlValidationECDSA_SHA512Test() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_ecdsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithECDSA_SHA512.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void xmlValidationRsaPssTest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa_pss.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithRsaPss.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
                    .hasNumberOfLogs(1)
                    .hasLogItem(la -> la
                            .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                            .withMessage(XmlSignatureValidator.CERTIFICATE_TRUSTED,
                                    l -> ((X509Certificate) certificateChain[0]).getSubjectX500Principal())
                            .withCertificate(((X509Certificate) certificateChain[0]))
                    ));
        }
    }

    @Test
    public void dataInsideSignatureElementIsNotTrustedTest() throws CertificateException, IOException {
        String chainName = SRC + "signing_cert_rsa.pem";
        Certificate[] certificateChain = PemFileHelper.readFirstChain(chainName);

        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Arrays.asList(certificateChain));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithDataInsideSignature.xml")) {
            ValidationReport report = validator.validate(inputStream);
            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0)
            );
        }

        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + "signedXmlWithDataInsideSignature.xml")) {
            List<Certificate> certificates = new XmlCertificateRetriever(
                    new XmlCountryCertificateHandler(Collections.<String>emptySet())).getCertificates(inputStream);
            Assertions.assertTrue(certificates.isEmpty());
        }
    }

    @Test
    public void rootElementReferencedByIdTest() throws CertificateException, IOException {
        ValidationReport report = validateSignedByIntermediate("signedXmlReferencingRootById.xml");
        AssertValidationReport.assertThat(report, a -> a
                .hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0)
        );
    }

    @Test
    public void childElementReferencedByIdTest() throws CertificateException, IOException {
        // Only SchemeInformation is signed, the provider list next to it was replaced after signing.
        ValidationReport report = validateSignedByIntermediate("signedXmlReferencingChildElement.xml");
        assertSignatureScopeFailure(report, XmlValidationUtils.DOCUMENT_ROOT_NOT_SIGNED);
    }

    @Test
    public void duplicatedRootIdTest() throws CertificateException, IOException {
        ValidationReport report = validateSignedByIntermediate("signedXmlWithDuplicatedRootId.xml");
        assertSignatureScopeFailure(report, MessageFormatUtil.format(XmlValidationUtils.DUPLICATED_ID, "tsl"));
    }

    @Test
    public void xPathTransformTest() throws CertificateException, IOException {
        // The XPath transform excludes the provider list from the digest, it was replaced after signing.
        ValidationReport report = validateSignedByIntermediate("signedXmlWithXPathTransform.xml");
        assertSignatureScopeFailure(report, MessageFormatUtil.format(XmlValidationUtils.UNSUPPORTED_TRANSFORM,
                "http://www.w3.org/TR/1999/REC-xpath-19991116"));
    }

    @Test
    public void inclusiveCanonicalizationTransformTest() throws CertificateException, IOException {
        // Not the exclusive canonicalization of ETSI TS 119 612 Annex B.1.0, but it doesn't exclude any content.
        ValidationReport report = validateSignedByIntermediate("signedXmlWithInclusiveCanonicalization.xml");
        AssertValidationReport.assertThat(report, a -> a
                .hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0)
        );
    }

    @Test
    public void externalReferenceTest() throws CertificateException, IOException {
        // The second reference was added by hand: it is rejected before the signature is verified, so nothing is
        // retrieved and the signature value, which no longer matches, is never checked.
        ValidationReport report = validateSignedByIntermediate("signedXmlWithExternalReference.xml");
        assertSignatureScopeFailure(report, MessageFormatUtil.format(XmlValidationUtils.NOT_SAME_DOCUMENT_REFERENCE,
                "https://example.com/external.xml"));
    }

    private static ValidationReport validateSignedByIntermediate(String fileName)
            throws CertificateException, IOException {
        Certificate[] certificateChain = PemFileHelper.readFirstChain(CERTS_SRC + "intermediateRsa.pem");
        TrustedCertificatesStore trustedStore = new TrustedCertificatesStore();
        trustedStore.addGenerallyTrustedCertificates(Collections.singletonList(certificateChain[0]));
        XmlSignatureValidator validator = new XmlSignatureValidator(trustedStore);
        try (InputStream inputStream = FileUtil.getInputStreamForFile(SRC + fileName)) {
            return validator.validate(inputStream);
        }
    }

    private static void assertSignatureScopeFailure(ValidationReport report, String expectedCauseMessage) {
        AssertValidationReport.assertThat(report, a -> a
                .hasStatus(ValidationResult.INVALID)
                .hasNumberOfFailures(1)
                .hasNumberOfLogs(1)
                .hasLogItem(la -> la
                        .withCheckName(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION)
                        .withMessage(XmlSignatureValidator.XML_SIGNATURE_VERIFICATION_EXCEPTION)
                        .withExceptionCauseType(PdfException.class)
                ));
        Assertions.assertEquals(expectedCauseMessage, report.getLogs().get(0).getExceptionCause().getMessage());
    }
}
