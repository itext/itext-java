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
package com.itextpdf.kernel.pdf.layer;

import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.logs.KernelLogMessageConstant;
import com.itextpdf.kernel.pdf.PdfArray;
import com.itextpdf.kernel.pdf.PdfDictionary;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfName;
import com.itextpdf.kernel.pdf.PdfObject;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfString;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Tag("UnitTest")
public class PdfOCPropertiesOrderCycleTest extends ExtendedITextTest {
    @Test
    public void nestedFoldersWithSameTitleTest() throws IOException {
        byte[] docBytes = createDocWithNestedTitles("ocg", "B", "A", "B");

        byte[] resultBytes = regenerateOcProperties(docBytes);

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(resultBytes)))) {
            Assertions.assertEquals("[[B, [A, [B, ocg]]]]", describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    public void sameTitleFolderDeepInHierarchyTest() throws IOException {
        byte[] docBytes = createDocWithNestedTitles("ocg", "B", "A", "C", "B");

        byte[] resultBytes = regenerateOcProperties(docBytes);

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(resultBytes)))) {
            Assertions.assertEquals("[[B, [A, [C, [B, ocg]]]]]", describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    public void laterSameTitleFolderJoinsFirstFolderTest() throws IOException {
        // /Order [ ["B" ["A" ["B" x]]] ["B" y] ]: the inner "B" becomes a separate folder, but the second
        // top-level "B" must still be merged into the first top-level "B", not into the inner one
        byte[] docBytes = createDocument(document -> {
            PdfLayer outerB = PdfLayer.createTitle("B", document);
            PdfLayer a = PdfLayer.createTitle("A", document);
            PdfLayer innerB = PdfLayer.createTitle("B", document);
            outerB.addChild(a);
            a.addChild(innerB);
            innerB.addChild(new PdfLayer("x", document));

            PdfLayer secondB = PdfLayer.createTitle("B", document);
            secondB.addChild(new PdfLayer("y", document));
        });

        byte[] resultBytes = regenerateOcProperties(docBytes);

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(resultBytes)))) {
            Assertions.assertEquals("[[B, [A, [B, x]], y]]", describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    public void repeatedNestedSameTitleFolderIsReusedTest() throws IOException {
        // /Order [ ["B" ["A" ["B" x]]] ["B" ["A" ["B" y]]] ]: the second inner "B" must join the first inner "B"
        // under the same parent instead of creating one more folder with the same title next to it
        byte[] docBytes = createDocument(document -> {
            for (String ocgName : new String[] {"x", "y"}) {
                PdfLayer outerB = PdfLayer.createTitle("B", document);
                PdfLayer a = PdfLayer.createTitle("A", document);
                PdfLayer innerB = PdfLayer.createTitle("B", document);
                outerB.addChild(a);
                a.addChild(innerB);
                innerB.addChild(new PdfLayer(ocgName, document));
            }
        });

        byte[] resultBytes = regenerateOcProperties(docBytes);

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(resultBytes)))) {
            Assertions.assertEquals("[[B, [A, [B, x, y]]]]", describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    public void sameTitleFolderIsAncestorViaSecondParentTest() throws IOException {
        // /Order [ ["A" ["C" p]] ["B" ["C" ["B" q]]] ]: folder "C" is shared by "A" and "B". The inner "B"
        // is an ancestor of "C" only via its second parent, so it must still become a separate folder
        byte[] docBytes;
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            try (PdfDocument document = new PdfDocument(new PdfWriter(outputStream))) {
                PdfDictionary p = createOcg("p", document);
                PdfDictionary q = createOcg("q", document);
                PdfArray orderArray = new PdfArray();
                orderArray.add(createTitleArray("A", createTitleArray("C", p)));
                orderArray.add(createTitleArray("B", createTitleArray("C", createTitleArray("B", q))));
                putOcProperties(document, orderArray, p, q);
            }
            docBytes = outputStream.toByteArray();
        }

        byte[] resultBytes = regenerateOcProperties(docBytes);

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(resultBytes)))) {
            Assertions.assertEquals("[[A, [C, p, [B, q]]], [B, [C, p, [B, q]]]]",
                    describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = KernelLogMessageConstant.LAYER_HIERARCHY_CYCLE_SKIPPED))
    public void orderArrayOcgCycleTest() throws IOException {
        // /Order [ ocgA [ ocgB [ ocgA ] ] ]: ocgA would become its own grandchild
        byte[] docBytes;
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            try (PdfDocument document = new PdfDocument(new PdfWriter(outputStream))) {
                PdfDictionary ocgA = createOcg("A", document);
                PdfDictionary ocgB = createOcg("B", document);
                PdfArray innerKids = new PdfArray();
                innerKids.add(ocgA);
                PdfArray kids = new PdfArray();
                kids.add(ocgB);
                kids.add(innerKids);
                PdfArray orderArray = new PdfArray();
                orderArray.add(ocgA);
                orderArray.add(kids);
                putOcProperties(document, orderArray, ocgA, ocgB);
            }
            docBytes = outputStream.toByteArray();
        }

        byte[] resultBytes = regenerateOcProperties(docBytes);

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(resultBytes)))) {
            Assertions.assertEquals("[A, [B]]", describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    @LogMessages(messages = @LogMessage(messageTemplate = KernelLogMessageConstant.LAYER_HIERARCHY_CYCLE_SKIPPED))
    public void layerCycleCreatedViaApiTest() throws IOException {
        byte[] docBytes = createDocument(document -> {
            PdfLayer root = new PdfLayer("root", document);
            PdfLayer x = new PdfLayer("x", document);
            PdfLayer y = new PdfLayer("y", document);
            root.addChild(x);
            x.addChild(y);
            y.addChild(x);
        });

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(docBytes)))) {
            Assertions.assertEquals("[root, [x, [y]]]", describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    public void layerSharedByTwoParentsIsNotCycleTest() throws IOException {
        // z is reached via both x and y, which must not be treated as a cycle (no warning is expected)
        byte[] docBytes = createDocument(document -> {
            PdfLayer root = new PdfLayer("root", document);
            PdfLayer x = new PdfLayer("x", document);
            PdfLayer y = new PdfLayer("y", document);
            PdfLayer z = new PdfLayer("z", document);
            root.addChild(x);
            root.addChild(y);
            x.addChild(z);
            y.addChild(z);
        });

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(docBytes)))) {
            Assertions.assertEquals("[root, [x, [z], y, [z]]]", describeOrder(getOrder(resultDoc)));
        }
    }

    @Test
    public void mergeDocumentsWithSwappedFolderTitlesTest() throws IOException {
        // First document has folders A > B, the second one B > A. Each one is fine on its own.
        byte[] firstDoc = createDocWithNestedTitles("ocg1", "A", "B");
        byte[] secondDoc = createDocWithNestedTitles("ocg2", "B", "A");

        byte[] mergedBytes;
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            try (PdfDocument merged = new PdfDocument(new PdfWriter(outputStream));
                 PdfDocument first = new PdfDocument(new PdfReader(new ByteArrayInputStream(firstDoc)));
                 PdfDocument second = new PdfDocument(new PdfReader(new ByteArrayInputStream(secondDoc)))) {
                first.copyPagesTo(1, first.getNumberOfPages(), merged);
                second.copyPagesTo(1, second.getNumberOfPages(), merged);
            }
            mergedBytes = outputStream.toByteArray();
        }

        try (PdfDocument resultDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(mergedBytes)))) {
            PdfArray ocgs = resultDoc.getCatalog().getPdfObject().getAsDictionary(PdfName.OCProperties)
                    .getAsArray(PdfName.OCGs);
            Assertions.assertEquals(2, ocgs.size());
            // Folders with the same title are shared, the folder which would be its own ancestor is separate
            Assertions.assertEquals("[[A, [B, ocg1, [A, ocg2]]]]", describeOrder(getOrder(resultDoc)));
        }
    }

    private static byte[] createDocument(Consumer<PdfDocument> layersCreator) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            try (PdfDocument document = new PdfDocument(new PdfWriter(outputStream))) {
                layersCreator.accept(document);
            }
            return outputStream.toByteArray();
        }
    }

    private static byte[] createDocWithNestedTitles(String ocgName, String... titles) throws IOException {
        return createDocument(document -> {
            PdfLayer parent = null;
            for (String title : titles) {
                PdfLayer titleLayer = PdfLayer.createTitle(title, document);
                if (parent != null) {
                    parent.addChild(titleLayer);
                }
                parent = titleLayer;
            }
            PdfLayer ocg = new PdfLayer(ocgName, document);
            if (parent != null) {
                parent.addChild(ocg);
            }
            PdfCanvas canvas = new PdfCanvas(document.addNewPage());
            canvas.beginLayer(ocg);
            canvas.rectangle(100, 100, 100, 100).fill();
            canvas.endLayer();
        });
    }

    private static byte[] regenerateOcProperties(byte[] docBytes) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            try (PdfDocument document = new PdfDocument(new PdfReader(new ByteArrayInputStream(docBytes)),
                    new PdfWriter(outputStream))) {
                // Forces /OCProperties to be regenerated from PdfOCProperties on close
                document.getCatalog().getOCProperties(false);
            }
            return outputStream.toByteArray();
        }
    }

    private static PdfArray getOrder(PdfDocument document) {
        return document.getCatalog().getPdfObject().getAsDictionary(PdfName.OCProperties)
                .getAsDictionary(PdfName.D).getAsArray(PdfName.Order);
    }

    // Describes /Order array as a string, where folder titles and OCG names are written as is.
    private static String describeOrder(PdfArray order) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            PdfObject item = order.get(i);
            if (item.getType() == PdfObject.STRING) {
                items.add(((PdfString) item).toUnicodeString());
            } else if (item.getType() == PdfObject.ARRAY) {
                items.add(describeOrder((PdfArray) item));
            } else if (item.getType() == PdfObject.DICTIONARY) {
                items.add(((PdfDictionary) item).getAsString(PdfName.Name).toUnicodeString());
            }
        }
        return "[" + String.join(", ", items) + "]";
    }

    private static PdfDictionary createOcg(String name, PdfDocument document) {
        PdfDictionary ocg = new PdfDictionary();
        ocg.put(PdfName.Name, new PdfString(name));
        ocg.put(PdfName.Type, PdfName.OCG);
        ocg.makeIndirect(document);
        return ocg;
    }

    private static PdfArray createTitleArray(String title, PdfObject... items) {
        PdfArray array = new PdfArray();
        array.add(new PdfString(title));
        for (PdfObject item : items) {
            array.add(item);
        }
        return array;
    }

    private static void putOcProperties(PdfDocument document, PdfArray orderArray, PdfDictionary... ocgs) {
        PdfDictionary dDictionary = new PdfDictionary();
        dDictionary.put(PdfName.Order, orderArray);
        PdfArray ocgArray = new PdfArray();
        for (PdfDictionary ocg : ocgs) {
            ocgArray.add(ocg);
        }
        PdfDictionary ocPropertiesDic = new PdfDictionary();
        ocPropertiesDic.put(PdfName.D, dDictionary);
        ocPropertiesDic.put(PdfName.OCGs, ocgArray);
        ocPropertiesDic.makeIndirect(document);
        document.getCatalog().getPdfObject().put(PdfName.OCProperties, ocPropertiesDic);
    }
}
