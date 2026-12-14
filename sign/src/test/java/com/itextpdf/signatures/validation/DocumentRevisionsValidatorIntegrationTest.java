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
package com.itextpdf.signatures.validation;

import com.itextpdf.bouncycastleconnector.BouncyCastleFactoryCreator;
import com.itextpdf.commons.bouncycastle.IBouncyCastleFactory;
import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.forms.logs.FormsLogMessageConstants;
import com.itextpdf.kernel.pdf.PdfDictionary;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfName;
import com.itextpdf.kernel.pdf.PdfNumber;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.StampingProperties;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.signatures.AccessPermissions;
import com.itextpdf.signatures.validation.context.CertificateSource;
import com.itextpdf.signatures.validation.context.CertificateSources;
import com.itextpdf.signatures.validation.context.TimeBasedContext;
import com.itextpdf.signatures.validation.context.ValidationContext;
import com.itextpdf.signatures.validation.context.ValidatorContext;
import com.itextpdf.signatures.validation.context.ValidatorContexts;
import com.itextpdf.signatures.validation.report.ReportItem.ReportItemStatus;
import com.itextpdf.signatures.validation.report.ValidationReport;
import com.itextpdf.signatures.validation.report.ValidationReport.ValidationResult;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.TestUtil;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.security.Security;
import java.util.Arrays;

@Tag("BouncyCastleIntegrationTest")
public class DocumentRevisionsValidatorIntegrationTest extends ExtendedITextTest {
    private static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/signatures/validation/DocumentRevisionsValidatorIntegrationTest/";
    private static final String DESTINATION_FOLDER = TestUtil.getOutputPath() + "/signatures/validation/DocumentRevisionsValidatorIntegrationTest/";

    private static final IBouncyCastleFactory FACTORY = BouncyCastleFactoryCreator.getFactory();
    private ValidatorChainBuilder builder;
    private final ValidationContext validationContext = new ValidationContext(
            ValidatorContext.DOCUMENT_REVISIONS_VALIDATOR, CertificateSource.SIGNER_CERT, TimeBasedContext.PRESENT);

    @BeforeAll
    public static void before() {
        Security.addProvider(FACTORY.getProvider());
        createOrClearDestinationFolder(DESTINATION_FOLDER);
    }

    public void setUp(boolean continueValidationAfterFail) {
        builder = new ValidatorChainBuilder();
        builder.getProperties().setContinueAfterFailure(ValidatorContexts.all(), CertificateSources.all(), continueValidationAfterFail);
    }

    public static Iterable<Object[]> createParameters() {
        return Arrays.asList(new Object[]{false}, new Object[]{true});
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void noSignaturesDocTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "noSignaturesDoc.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.DOCUMENT_WITHOUT_SIGNATURES)
                            .withStatus(ReportItemStatus.INFO)));

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void linearizedDocTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "linearizedDoc.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0).hasNumberOfLogs(0));

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @Test
    public void fakeLinearizedMarkerInjectedBeforeSigningTest() throws IOException {
        setUp(false);
        try (PdfDocument pdfDoc = new PdfDocument(
                new PdfReader(SOURCE_FOLDER + "linearizedInjectedBeforeSigning.pdf"),
                new PdfWriter(DESTINATION_FOLDER + "fakelinearizedInjectedBeforeSigning.pdf"),
                new StampingProperties().useAppendMode());
                Document doc = new Document(pdfDoc)) {
            doc.add(new Paragraph("Extra content to make the signature invalid."));
        }

        try (PdfDocument document = new PdfDocument(
                new PdfReader(DESTINATION_FOLDER + "fakelinearizedInjectedBeforeSigning.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    public void fakeLinearizedMarkerInjectedAfterSigningTest() throws IOException {
        setUp(false);
        try (PdfDocument pdfDoc = new PdfDocument(
                new PdfReader(SOURCE_FOLDER + "signedDocNoModifications.pdf"),
                new PdfWriter(DESTINATION_FOLDER + "fakeLinearizedMarkerInjectedAfterSigning.pdf"),
                new StampingProperties().useAppendMode());
                Document doc = new Document(pdfDoc)) {
            PdfDictionary marker = new PdfDictionary();
            marker.put(PdfName.Linearized, new PdfNumber(1));
            marker.makeIndirect(pdfDoc);

            doc.add(new Paragraph("Extra content to make the signature invalid."));
        }

        try (PdfDocument document = new PdfDocument(
                new PdfReader(DESTINATION_FOLDER + "fakeLinearizedMarkerInjectedAfterSigning.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void multipleRevisionsDocumentWithoutPermissionsTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "multipleRevisionsDocumentWithoutPermissions.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void multipleRevisionsDocumentWithPermissionsTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "multipleRevisionsDocumentWithPermissions.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));

            Assertions.assertEquals(AccessPermissions.FORM_FIELDS_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void eolNotIncludedIntoByteRangeTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "eolNotIncludedIntoByteRange.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void twoCertificationSignaturesTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "twoCertificationSignatures.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (continueValidationAfterFail) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2).hasNumberOfLogs(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.PERMISSION_REMOVED, i -> PdfName.DocMDP)
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.TOO_MANY_CERTIFICATION_SIGNATURES)
                                .withStatus(ReportItemStatus.INDETERMINATE)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(1).hasNumberOfLogs(1)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.PERMISSION_REMOVED, i -> PdfName.DocMDP)
                                .withStatus(ReportItemStatus.INVALID)));
            }

            Assertions.assertEquals(AccessPermissions.FORM_FIELDS_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void signatureNotFoundTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureNotFound.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.SIGNATURE_REVISION_NOT_FOUND)
                            .withStatus(ReportItemStatus.INVALID)));

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void differentFieldLockLevelsTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "differentFieldLockLevels.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(2).hasNumberOfLogs(2)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.UNEXPECTED_FORM_FIELD, i -> "Signature4")
                            .withStatus(ReportItemStatus.INVALID))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                            .withStatus(ReportItemStatus.INVALID)));

            Assertions.assertEquals(AccessPermissions.NO_CHANGES_PERMITTED, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockLevelIncreaseTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockLevelIncrease.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INDETERMINATE)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.ACCESS_PERMISSIONS_ADDED, i -> "Signature3")
                            .withStatus(ReportItemStatus.INDETERMINATE)));

            Assertions.assertEquals(AccessPermissions.FORM_FIELDS_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void certificationSignatureAfterApprovalTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "certificationSignatureAfterApproval.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a
                    .hasStatus(ValidationResult.INDETERMINATE)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l
                            .withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_CERTIFICATION_SIGNATURE)
                            .withStatus(ReportItemStatus.INDETERMINATE)));

            Assertions.assertEquals(AccessPermissions.FORM_FIELDS_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockChildModificationAllowedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockChildModificationAllowed.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockChildModificationNotAllowedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockChildModificationNotAllowed.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "rootField.childTextField")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockRootModificationAllowedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockRootModificationAllowed.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockRootModificationNotAllowedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockRootModificationNotAllowed.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "childTextField")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockSequentialExcludeValuesTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockSequentialExcludeValues.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "rootField.childTextField")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockSequentialIncludeValuesTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockSequentialIncludeValues.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (continueValidationAfterFail) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2).hasNumberOfLogs(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED,
                                        i -> "rootField.childTextField")
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "childTextField")
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(1).hasNumberOfLogs(1)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED,
                                        i -> "rootField.childTextField")
                                .withStatus(ReportItemStatus.INVALID)));
            }
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fieldLockKidsRemovedAndAddedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fieldLockKidsRemovedAndAdded.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (continueValidationAfterFail) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2).hasNumberOfLogs(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_KIDS_REMOVED, i -> "rootField")
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_KIDS_ADDED, i -> "rootField")
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(1).hasNumberOfLogs(1)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_KIDS_REMOVED, i -> "rootField")
                                .withStatus(ReportItemStatus.INVALID)));
            }
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void pageAndParentIndirectReferenceModifiedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "pageAndParentIndirectReferenceModified.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "rootField.childTextField2")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void lockedSignatureFieldModifiedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "lockedSignatureFieldModified.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "Signature2")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void lockedFieldRemoveAddKidsEntryTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "lockedFieldRemoveAddKidsEntry.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (continueValidationAfterFail) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2).hasNumberOfLogs(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_KIDS_REMOVED, i -> "rootField")
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_KIDS_ADDED, i -> "rootField")
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(1).hasNumberOfLogs(1)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_KIDS_REMOVED, i -> "rootField")
                                .withStatus(ReportItemStatus.INVALID)));
            }
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void removedLockedFieldTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "removedLockedField.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_REMOVED, i -> "textField")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void danglingWidgetAnnotationTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "danglingWidgetAnnotation.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            // New widget annotation not included into the acroform was added to the 1st page.
            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.PAGE_ANNOTATIONS_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));

            Assertions.assertEquals(AccessPermissions.FORM_FIELDS_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void removeAllThePageAnnotationsTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "removeAllAnnots.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            // All the annotations on the 2nd page were removed.
            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void removeAllTheFieldAnnotationsTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "removeFieldAnnots.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            // All the annotations of the text field were removed. Note that Acrobat considers it invalid.
            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @Test
    public void twoSignaturesWithAppearancesTest() throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(true);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "simpleTaggedDoc.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.TOO_MANY_SIGNATURES_WITH_APPEARANCES)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    public void twoSignaturesWith1AppearanceTest() throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(true);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "2signatures1Appearance.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void continueAfterStrictModeValidationFailureTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        builder.getProperties().setStrictDocumentRevisionsValidation(true);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocRemoveStructTreeElement.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (continueValidationAfterFail) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.TOO_MANY_SIGNATURES_WITH_APPEARANCES)
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.STRUCT_TREE_ROOT_MODIFIED)
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(1)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.TOO_MANY_SIGNATURES_WITH_APPEARANCES)
                                .withStatus(ReportItemStatus.INVALID)));
            }
        }
    }

    @ParameterizedTest(name = "Strict validation mode: {0}")
    @MethodSource("createParameters")
    public void signatureAppearanceModifiedLevel2Test(boolean strictDocumentRevisionsValidation) throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(strictDocumentRevisionsValidation);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceModifiedLevel2.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (strictDocumentRevisionsValidation) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED,
                                        "Signature1"))
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
            }
        }
    }

    @ParameterizedTest(name = "Strict validation mode: {0}")
    @MethodSource("createParameters")
    public void signatureAppearanceModifiedLevel3Test(boolean strictDocumentRevisionsValidation) throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(strictDocumentRevisionsValidation);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceModifiedLevel3.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (strictDocumentRevisionsValidation) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED,
                                        "Signature1"))
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
            }
        }
    }

    @ParameterizedTest(name = "Strict validation mode: {0}")
    @MethodSource("createParameters")
    public void signatureAppearanceModifiedSplitFieldLevel2Test(boolean strictDocumentRevisionsValidation) throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(strictDocumentRevisionsValidation);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceModifiedSplitFieldLevel2.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (strictDocumentRevisionsValidation) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(3)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.ANNOTATIONS_MODIFIED)
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED,
                                        "Signature1"))
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
            }
        }
    }

    @ParameterizedTest(name = "Strict validation mode: {0}")
    @MethodSource("createParameters")
    public void signatureAppearanceModifiedSplitFieldLevel3Test(boolean strictDocumentRevisionsValidation) throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(strictDocumentRevisionsValidation);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceModifiedSplitFieldLevel3.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (strictDocumentRevisionsValidation) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(3)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.STRICT_ANNOTATIONS_MODIFIED)
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED,
                                        "Signature1"))
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
            }
        }
    }

    @Test
    public void signatureAppearanceModifiedForSigningLevel2Test() throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(true);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceModifiedForSigningLevel2.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @Test
    public void signatureAppearanceModifiedForSigningLevel3Test() throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(true);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceModifiedForSigningLevel3.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @ParameterizedTest(name = "Strict validation mode: {0}")
    @MethodSource("createParameters")
    public void signatureAppearanceAddedAsKidLevel2Test(boolean strictDocumentRevisionsValidation) throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(strictDocumentRevisionsValidation);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceAddedAsKidLevel2.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            // We do not allow adding a new annotation as a kid of an existing signature field even in not strict mode.
            // Though Acrobat allows.
            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(3)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.ANNOTATIONS_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED,
                                    "Signature1"))
                            .withStatus(ReportItemStatus.INVALID))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Strict validation mode: {0}")
    @MethodSource("createParameters")
    public void signatureAppearanceAddedAsKidLevel3Test(boolean strictDocumentRevisionsValidation) throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(strictDocumentRevisionsValidation);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceAddedAsKidLevel3.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (strictDocumentRevisionsValidation) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(3)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.STRICT_ANNOTATIONS_MODIFIED)
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED,
                                        "Signature1"))
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
            }
        }
    }

    @ParameterizedTest(name = "Strict validation mode: {0}")
    @MethodSource("createParameters")
    public void signatureAppearanceAddedAsKidToMergedFieldLevel3Test(boolean strictDocumentRevisionsValidation) throws IOException {
        setUp(false);
        builder.getProperties().setStrictDocumentRevisionsValidation(strictDocumentRevisionsValidation);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "signatureAppearanceAddedAsKidToMergedFieldLevel3.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            if (strictDocumentRevisionsValidation) {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                        .hasNumberOfFailures(2)
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED,
                                        "Signature1"))
                                .withStatus(ReportItemStatus.INVALID))
                        .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                                .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                                .withStatus(ReportItemStatus.INVALID)));
            } else {
                AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
            }
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void simpleTaggedDocTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "simpleTaggedDoc.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void taggedDocAddAndRemoveAnnotationsTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocAddAndRemoveAnnotations.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            // Annotations were removed, but were also considered modified objects and therefore are added to xref table.
            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID).hasNumberOfLogs(2)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.UNEXPECTED_ENTRY_IN_XREF, m -> "18")
                            .withStatus(ReportItemStatus.INFO))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.UNEXPECTED_ENTRY_IN_XREF, m -> "50")
                            .withStatus(ReportItemStatus.INFO)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void taggedDocRemoveStructTreeElementTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocRemoveStructTreeElement.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.STRUCT_TREE_ROOT_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void annotationModificationAllowedTabsChangesTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "annotationModificationAllowedTabsChangesTest.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void annotationModificationNotAllowedTabsChangesTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "annotationModificationNotAllowedTabsChangesTest.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.TABS_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void annotationModificationNotAllowedTabsSetToDefaultTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "annotationModificationNotAllowedTabsSetToDefaultTest.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void outlinesNotModifiedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "outlinesNotModified.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void outlinesModifiedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "outlinesModified.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_CATALOG_CHANGES)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void taggedDocRemoveStructTreeAnnotationTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocRemoveStructTreeAnnotation.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.STRUCT_TREE_ROOT_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void taggedDocModifyAnnotationTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocModifyAnnotation.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void taggedDocModifyAnnotationAndStructElementTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocModifyAnnotationAndStructElement.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(2)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.STRUCT_TREE_ROOT_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.STRUCT_TREE_ELEMENT_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void taggedDocModifyAnnotationAndStructContentTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocModifyAnnotationAndStructContent.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void taggedDocModifyStructElementTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "taggedDocModifyStructElement.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(2)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.STRUCT_TREE_ROOT_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.STRUCT_TREE_ELEMENT_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void removeUnnamedFieldTest(boolean continueValidationAfterFail) throws Exception {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "removeUnnamedField.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            // Child field was removed, so parent field was modified. Both fields are unnamed.
            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(3).hasNumberOfLogs(3)
                    .hasLogItems(2, 2, l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(MessageFormatUtil.format(DocumentRevisionsValidator.FIELD_REMOVED, ""))
                            .withStatus(ReportItemStatus.INVALID))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.NOT_ALLOWED_ACROFORM_CHANGES)
                            .withStatus(ReportItemStatus.INVALID)));

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fullCompressionModeLevel1Test(boolean continueValidationAfterFail) throws Exception {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fullCompressionModeLevel1.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            Assertions.assertEquals(AccessPermissions.NO_CHANGES_PERMITTED, validator.getAccessPermissions());

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fullCompressionModeLevel2Test(boolean continueValidationAfterFail) throws Exception {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fullCompressionModeLevel2.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            Assertions.assertEquals(AccessPermissions.FORM_FIELDS_MODIFICATION, validator.getAccessPermissions());

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void fullCompressionModeLevel3Test(boolean continueValidationAfterFail) throws Exception {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "fullCompressionModeLevel3.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            Assertions.assertEquals(AccessPermissions.ANNOTATION_MODIFICATION, validator.getAccessPermissions());

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0).hasNumberOfLogs(0));
        }
    }

    @ParameterizedTest(name = "Continue validation after failure: {0}")
    @MethodSource("createParameters")
    public void pdfVersionAddedTest(boolean continueValidationAfterFail) throws IOException {
        setUp(continueValidationAfterFail);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "pdfVersionAdded.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @Test
    public void eofInTrailerTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "eofTrailer.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    public void validEofInTrailerTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "validEofInTrailer.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @Test
    public void eofInCommentTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "eofComment.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    public void startxrefInTrailerTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "startxrefTrailer.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    public void noStartXrefInLastRevisionTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "noStartxref.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.DATA_AFTER_LAST_REVISION)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    public void whitespacesAfterEofTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "whitespacesAfterEof.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @Test
    public void fieldLockParentInheritedValueChangedTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(
                new PdfReader(SOURCE_FOLDER + "fieldLockParentInheritedValueChanged.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "group.child")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    public void fieldLockParentDAChangedTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(
                new PdfReader(SOURCE_FOLDER + "fieldLockParentDAChanged.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(1).hasNumberOfLogs(1)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.FIELD_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.LOCKED_FIELD_MODIFIED, i -> "group.child")
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }

    @Test
    @LogMessages(messages = @LogMessage(
            messageTemplate = FormsLogMessageConstants.FORM_FIELD_HAS_CYCLED_PARENT_STRUCTURE, count = 3))
    public void parentRecursionTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + "parentRecursion.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID));
        }
    }

    @Test
    public void linearizedMainRevisionSignedTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(
                new PdfReader(SOURCE_FOLDER + "linearizedMainRevisionSigned.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.VALID)
                    .hasNumberOfFailures(0).hasNumberOfLogs(0));
        }
    }

    @Test
    public void hiddenSignatureInFakeLinearizedRevisionTest() throws IOException {
        setUp(false);
        try (PdfDocument document = new PdfDocument(
                new PdfReader(SOURCE_FOLDER + "hiddenSignatureInFakeLinearizedRevision.pdf"))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            ValidationReport report = validator.validateAllDocumentRevisions(validationContext, document);

            // The idea of this test is to check that the validator does not merge revisions when the signature is
            // in the first page linearized revision but absent in its xref table. It does not merge.
            // But later iText is not able to read the first page revision and throws an exception
            // (REVISIONS_READING_EXCEPTION). So that the validator can't determine the revision of the signature
            // instead of reporting PAGE_MODIFIED.
            // If the validator merged revisions, it would report only SIGNATURE_REVISION_NOT_FOUND
            // and not REVISIONS_READING_EXCEPTION.
            AssertValidationReport.assertThat(report, a -> a.hasStatus(ValidationResult.INVALID)
                    .hasNumberOfFailures(2).hasNumberOfLogs(2)
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.REVISIONS_READING_EXCEPTION)
                            .withStatus(ReportItemStatus.INDETERMINATE))
                    .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                            .withMessage(DocumentRevisionsValidator.SIGNATURE_REVISION_NOT_FOUND)
                            .withStatus(ReportItemStatus.INVALID)));
        }
    }
}
