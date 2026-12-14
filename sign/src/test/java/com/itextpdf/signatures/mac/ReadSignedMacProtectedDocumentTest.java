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
package com.itextpdf.signatures.mac;

import com.itextpdf.bouncycastleconnector.BouncyCastleFactoryCreator;
import com.itextpdf.commons.utils.FileUtil;
import com.itextpdf.kernel.exceptions.KernelExceptionMessageConstant;
import com.itextpdf.kernel.exceptions.PdfException;
import com.itextpdf.kernel.logs.KernelLogMessageConstant;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.ReaderProperties;
import com.itextpdf.kernel.pdf.StampingProperties;
import com.itextpdf.kernel.utils.CompareTool;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.TestUtil;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.Security;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("BouncyCastleIntegrationTest")
public class ReadSignedMacProtectedDocumentTest extends ExtendedITextTest {
    private static final String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/signatures/mac/ReadSignedMacProtectedDocumentTest/";
    private static final String DESTINATION_FOLDER = TestUtil.getOutputPath() + "/signatures/mac/ReadSignedMacProtectedDocumentTest/";
    private static final byte[] ENCRYPTION_PASSWORD = "123".getBytes();

    @BeforeAll
    public static void before() {
        Security.addProvider(BouncyCastleFactoryCreator.getFactory().getProvider());
        createOrClearDestinationFolder(DESTINATION_FOLDER);
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = KernelLogMessageConstant.MD5_IS_NOT_FIPS_COMPLIANT,
            ignore = true))
    public void readSignedMacProtectedInvalidDocTest() {
        String srcFileName = SOURCE_FOLDER + "signedMacProtectedInvalidDoc.pdf";

        String exceptionMessage = Assertions.assertThrows(PdfException.class, () -> {
            try (PdfDocument ignored = new PdfDocument(
                    new PdfReader(srcFileName, new ReaderProperties().setPassword(ENCRYPTION_PASSWORD)))) {
                // Do nothing.
            }
        }).getMessage();
        Assertions.assertEquals(KernelExceptionMessageConstant.MAC_VALIDATION_FAILED, exceptionMessage);
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = KernelLogMessageConstant.MD5_IS_NOT_FIPS_COMPLIANT,
            ignore = true))
    public void incrementalUpdateReusingAuthCodeTest() throws IOException {
        byte[] original = Files.readAllBytes(Paths.get(SOURCE_FOLDER + "thirdPartyMacProtectedAndSignedDocument.pdf"));
        String originalString = new String(original, StandardCharsets.ISO_8859_1);
        int trailerStart = originalString.lastIndexOf("trailer");
        int trailerEnd = originalString.lastIndexOf(">>", originalString.lastIndexOf("startxref"));
        String trailer = originalString.substring(trailerStart, trailerEnd);
        String prevXref = originalString.substring(originalString.lastIndexOf("startxref") + "startxref".length(),
                originalString.lastIndexOf("%%EOF")).trim();

        // Append an incremental update which modifies the page and copies the original /AuthCode into its trailer.
        String page = "\n4 0 obj\n<</Contents 5 0 R/MediaBox[0 0 100 100]/Parent 2 0 R/Resources<<>>/Type/Page>>"
                + "\nendobj\n";
        int pageOffset = original.length + 1;
        int xrefOffset = original.length + page.length();
        String update = page + "xref\n0 1\n0000000000 65535 f \n4 1\n"
                + formatXrefOffset(pageOffset)
                + " 00000 n \n" + trailer + "/Prev " + prevXref + ">>\nstartxref\n" + xrefOffset + "\n%%EOF\n";
        ByteArrayOutputStream tampered = new ByteArrayOutputStream();
        tampered.write(original);
        tampered.write(update.getBytes(StandardCharsets.ISO_8859_1));

        String exceptionMessage = Assertions.assertThrows(PdfException.class, () -> {
            try (PdfDocument ignored = new PdfDocument(new PdfReader(
                    new ByteArrayInputStream(tampered.toByteArray()),
                    new ReaderProperties().setPassword(ENCRYPTION_PASSWORD)))) {
                // Do nothing.
            }
        }).getMessage();
        Assertions.assertEquals(KernelExceptionMessageConstant.MAC_VALIDATION_BYTE_RANGE_DOES_NOT_COVER_WHOLE_DOCUMENT, exceptionMessage);
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = KernelLogMessageConstant.MD5_IS_NOT_FIPS_COMPLIANT,
            ignore = true))
    public void updateSignedMacProtectedDocumentTest() throws Exception {
        String fileName = "updateSignedMacProtectedDocumentTest.pdf";
        String srcFileName = SOURCE_FOLDER + "thirdPartyMacProtectedAndSignedDocument.pdf";
        String outputFileName = DESTINATION_FOLDER + fileName;
        String cmpFileName = SOURCE_FOLDER + "cmp_" + fileName;

        try (PdfDocument ignored = new PdfDocument(
                new PdfReader(srcFileName, new ReaderProperties().setPassword(ENCRYPTION_PASSWORD)),
                new PdfWriter(FileUtil.getFileOutputStream(outputFileName)),
                new StampingProperties().useAppendMode())) {
            // Do nothing.
        }

        Assertions.assertNull(new CompareTool().compareByContent(
                outputFileName, cmpFileName, DESTINATION_FOLDER, "diff", ENCRYPTION_PASSWORD, ENCRYPTION_PASSWORD));
    }

    private static String formatXrefOffset(long offset) {
        StringBuilder formatted = new StringBuilder("0000000000").append(offset);
        return formatted.substring(formatted.length() - 10, formatted.length());
    }
}
