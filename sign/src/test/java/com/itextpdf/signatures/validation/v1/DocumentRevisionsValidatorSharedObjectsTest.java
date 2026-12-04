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
package com.itextpdf.signatures.validation.v1;

import com.itextpdf.bouncycastleconnector.BouncyCastleFactoryCreator;
import com.itextpdf.commons.bouncycastle.IBouncyCastleFactory;
import com.itextpdf.kernel.pdf.DocumentRevision;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfRevisionsReader;
import com.itextpdf.signatures.AccessPermissions;
import com.itextpdf.signatures.validation.v1.context.CertificateSource;
import com.itextpdf.signatures.validation.v1.context.TimeBasedContext;
import com.itextpdf.signatures.validation.v1.context.ValidationContext;
import com.itextpdf.signatures.validation.v1.context.ValidatorContext;
import com.itextpdf.signatures.validation.v1.report.ReportItem.ReportItemStatus;
import com.itextpdf.signatures.validation.v1.report.ValidationReport;
import com.itextpdf.signatures.validation.v1.report.ValidationReport.ValidationResult;
import com.itextpdf.test.ExtendedITextTest;

import java.io.IOException;
import java.security.Security;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class DocumentRevisionsValidatorSharedObjectsTest extends ExtendedITextTest {
    private static final String SOURCE_FOLDER =
            "./src/test/resources/com/itextpdf/signatures/validation/v1/DocumentRevisionsValidatorSharedObjectsTest/";
    private ValidatorChainBuilder builder;
    private final ValidationContext validationContext = new ValidationContext(
            ValidatorContext.DOCUMENT_REVISIONS_VALIDATOR, CertificateSource.SIGNER_CERT, TimeBasedContext.PRESENT);

    @BeforeEach
    public void setUp() {
        builder = new ValidatorChainBuilder();
    }

    @Test
    public void pageResourcesSharedWithStructElementModifiedTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("pageResourcesSharedWithStructElementModifiedTest.pdf");

        // The page resources dictionary is also a structure element. Replacing the only annotation tagged by it
        // must not make the image drawn on the page modifiable.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.INVALID)
                .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                        .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                        .withStatus(ReportItemStatus.INVALID)));
    }

    @Test
    public void pageResourcesSharedWithStructElementAllowedChangeTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("pageResourcesSharedWithStructElementAllowedChangeTest.pdf");

        // The page resources dictionary is also a structure element. Only the annotation tagged by it is replaced,
        // which is an allowed structure element change, while page resources remain the same.
        // Page entries are compared by value, so the modified structure element makes the page modified as well.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.INVALID)
                .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                        .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                        .withStatus(ReportItemStatus.INVALID)));
    }

    @Test
    public void selfReferencingStructElementSharedWithPageResourcesTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("selfReferencingStructElementSharedWithPageResourcesTest.pdf");

        // The page resources dictionary is also a structure element, which references itself. When this structure
        // element is compared during page comparison, the self reference leads to the same structure element
        // comparison again, which must not end up in an infinite recursion. Only the annotation is replaced.
        // Page entries are compared by value, so the modified structure element makes the page modified as well.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.INVALID)
                .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                        .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                        .withStatus(ReportItemStatus.INVALID)));
    }

    @Test
    public void structElementIsItsOwnKidTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("structElementIsItsOwnKidTest.pdf");

        // The structure element is a kid of itself. Such cycle in the structure tree must not end up in an infinite
        // recursion. Only the annotation tagged by this structure element is replaced, which is allowed.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0));
    }

    @Test
    public void structElementsReferencingEachOtherTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("structElementsReferencingEachOtherTest.pdf");

        // Each structure element references all the following structure elements using custom entries, and the
        // first one is also referenced from the outline. If each structure element is compared every time it is
        // encountered, the number of comparisons grows exponentially, and the validation never finishes. Only
        // the page annotation is replaced, which is allowed.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.VALID)
                .hasNumberOfFailures(0));
    }

    @Test
    public void pageContentsArraySharedWithStructTreeModifiedTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("pageContentsArraySharedWithStructTreeModifiedTest.pdf");

        // The page content streams array is also a kid of a structure element. Such an array is not a structure
        // element, so it must be compared as part of the page and not as a structure element.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.INVALID)
                .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                        .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                        .withStatus(ReportItemStatus.INVALID)));
    }

    @Test
    public void pageContentStreamSharedWithStructTreeModifiedTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("pageContentStreamSharedWithStructTreeModifiedTest.pdf");

        // The page content stream is also a kid of a structure element. Structure tree comparison doesn't compare
        // stream bytes, so the content stream must still be compared as part of the page.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.INVALID)
                .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                        .withMessage(DocumentRevisionsValidator.PAGE_MODIFIED)
                        .withStatus(ReportItemStatus.INVALID)));
    }

    @Test
    public void outlineReferencesModifiedStructElementTest() throws IOException {
        ValidationReport validationReport =
                validateLatestRevision("outlineReferencesModifiedStructElementTest.pdf");

        // The outline item references both the page (/Dest) and the structure element (/SE). The annotation tagged
        // by this structure element is replaced, which modifies both the page and the structure element in an
        // allowed way. Outlines are compared by value, so such references make outlines modified, however
        // it is not known if these modifications are allowed.
        AssertValidationReport.assertThat(validationReport, a -> a.hasStatus(ValidationResult.INDETERMINATE)
                .hasLogItem(l -> l.withCheckName(DocumentRevisionsValidator.DOC_MDP_CHECK)
                        .withMessage(DocumentRevisionsValidator.OUTLINES_MODIFIED)
                        .withStatus(ReportItemStatus.INDETERMINATE)));
    }

    private ValidationReport validateLatestRevision(String fileName) throws IOException {
        try (PdfDocument document = new PdfDocument(new PdfReader(SOURCE_FOLDER + fileName))) {
            DocumentRevisionsValidator validator = builder.buildDocumentRevisionsValidator();
            validator.setAccessPermissions(AccessPermissions.ANNOTATION_MODIFICATION);
            PdfRevisionsReader revisionsReader = new PdfRevisionsReader(document.getReader());
            List<DocumentRevision> documentRevisions = revisionsReader.getAllRevisions();

            ValidationReport validationReport = new ValidationReport();
            validator.validateRevision(documentRevisions.get(0), documentRevisions.get(1), document, validationReport,
                    validationContext);
            return validationReport;
        }
    }
}
