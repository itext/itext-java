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

import com.itextpdf.commons.datastructures.Tuple2;
import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.kernel.pdf.PdfArray;
import com.itextpdf.kernel.pdf.PdfDictionary;
import com.itextpdf.kernel.pdf.PdfIndirectReference;
import com.itextpdf.kernel.pdf.PdfName;
import com.itextpdf.kernel.pdf.PdfObject;
import com.itextpdf.kernel.pdf.PdfStream;
import com.itextpdf.kernel.pdf.PdfXrefTable;
import com.itextpdf.signatures.validation.report.ReportItem;
import com.itextpdf.signatures.validation.report.ValidationReport;

import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Utility class for comparing PDF objects, used in {@link DocumentRevisionsValidator}.
 */
final class DocumentRevisionPdfObjectComparator {

    private DocumentRevisionPdfObjectComparator() {
        //Empty constructor used to avoid instantiation of utility class
    }


    static boolean isSameReference(PdfIndirectReference indirectReference1,
                                          PdfIndirectReference indirectReference2) {
        if (indirectReference1 == null || indirectReference2 == null) {
            return false;
        }
        return indirectReference1.getObjNumber() == indirectReference2.getObjNumber()
                && indirectReference1.getGenNumber() == indirectReference2.getGenNumber();
    }

    static boolean comparePdfObjects(PdfObject pdfObject1, PdfObject pdfObject2,
                                            UsuallyModifiedObjects usuallyModifiedObjects) {
        return comparePdfObjects(pdfObject1, pdfObject2, new IdentityHashMap<>(), usuallyModifiedObjects);
    }

    static boolean isMaxGenerationObject(PdfIndirectReference indirectReference) {
        return indirectReference.getObjNumber() == 0 && indirectReference.getGenNumber() == PdfXrefTable.MAX_GENERATION;
    }

    static boolean comparePdfDictionaries(PdfDictionary dictionary1, PdfDictionary dictionary2,
                                                 Map<PdfObject, PdfObject> visitedObjects,
                                                 UsuallyModifiedObjects usuallyModifiedObjects) {
        Set<Map.Entry<PdfName, PdfObject>> entrySet1 = dictionary1.entrySet();
        Set<Map.Entry<PdfName, PdfObject>> entrySet2 = dictionary2.entrySet();
        if (entrySet1.size() != entrySet2.size()) {
            return false;
        }
        for (Map.Entry<PdfName, PdfObject> entry1 : entrySet1) {
            if (!entrySet2.stream().anyMatch(
                    entry2 -> entry2.getKey().equals(entry1.getKey()) && comparePdfObjects(entry2.getValue(),
                            entry1.getValue(), visitedObjects, usuallyModifiedObjects))) {
                return false;
            }
        }
        return true;
    }

    private static boolean comparePdfObjects(PdfObject pdfObject1, PdfObject pdfObject2,
                                             Map<PdfObject, PdfObject> visitedObjects,
                                             UsuallyModifiedObjects usuallyModifiedObjects) {
        if (Objects.equals(pdfObject1, pdfObject2)) {
            return true;
        }
        if (pdfObject1 == null || pdfObject2 == null) {
            return false;
        }
        if (pdfObject1.getClass() != pdfObject2.getClass()) {
            return false;
        }
        PdfObject visitedObject = visitedObjects.get(pdfObject1);
        if (visitedObject != null) {
            return visitedObject == pdfObject2;
        }
        visitedObjects.put(pdfObject1, pdfObject2);
        if (areContainedInSets(pdfObject1, pdfObject2, usuallyModifiedObjects.getReferenceComparedObjects())) {
            // These two objects are expected to not be completely equal, we check them independently.
            // However, we still need to make sure those are same instances.
            return isSameReference(pdfObject1.getIndirectReference(), pdfObject2.getIndirectReference());
        }
        if (areContainedInSets(pdfObject1, pdfObject2, usuallyModifiedObjects.getStructTreeElements())) {
            // These two objects are expected to not be completely equal, but they can't be simply skipped either,
            // since the same objects might be reused in a context, in which such modifications are not allowed.
            // We make sure those are same instances and compare them as structure elements.
            return isSameReference(pdfObject1.getIndirectReference(), pdfObject2.getIndirectReference()) &&
                    compareStructTreeElements((PdfDictionary) pdfObject1, (PdfDictionary) pdfObject2,
                            usuallyModifiedObjects);
        }
        // We don't allow objects to change from being direct to indirect and vice versa.
        // Acrobat allows it, but such change can invalidate the document.
        if (pdfObject1.getIndirectReference() == null ^ pdfObject2.getIndirectReference() == null) {
            return false;
        }
        switch (pdfObject1.getType()) {
            case PdfObject.BOOLEAN:
            case PdfObject.NAME:
            case PdfObject.NULL:
            case PdfObject.LITERAL:
            case PdfObject.NUMBER:
            case PdfObject.STRING:
                return pdfObject1.equals(pdfObject2);
            case PdfObject.INDIRECT_REFERENCE:
                return comparePdfObjects(((PdfIndirectReference) pdfObject1).getRefersTo(),
                        ((PdfIndirectReference) pdfObject2).getRefersTo(), visitedObjects, usuallyModifiedObjects);
            case PdfObject.ARRAY:
                return comparePdfArrays((PdfArray) pdfObject1, (PdfArray) pdfObject2, visitedObjects,
                        usuallyModifiedObjects);
            case PdfObject.DICTIONARY:
                return comparePdfDictionaries((PdfDictionary) pdfObject1, (PdfDictionary) pdfObject2, visitedObjects,
                        usuallyModifiedObjects);
            case PdfObject.STREAM:
                return comparePdfStreams((PdfStream) pdfObject1, (PdfStream) pdfObject2, visitedObjects,
                        usuallyModifiedObjects);
            default:
                return false;
        }
    }

    private static boolean comparePdfArrays(PdfArray array1, PdfArray array2,
                                            Map<PdfObject, PdfObject> visitedObjects,
                                            UsuallyModifiedObjects usuallyModifiedObjects) {
        if (array1.size() != array2.size()) {
            return false;
        }
        for (int i = 0; i < array1.size(); i++) {
            if (!comparePdfObjects(array1.get(i), array2.get(i), visitedObjects, usuallyModifiedObjects)) {
                return false;
            }
        }
        return true;
    }

    private static boolean comparePdfStreams(PdfStream stream1, PdfStream stream2,
                                             Map<PdfObject, PdfObject> visitedObjects,
                                             UsuallyModifiedObjects usuallyModifiedObjects) {
        return Arrays.equals(stream1.getBytes(false), stream2.getBytes(false)) && comparePdfDictionaries(stream1,
                stream2, visitedObjects, usuallyModifiedObjects);
    }

    private static boolean areContainedInSets(PdfObject pdfObject1, PdfObject pdfObject2,
                                              Tuple2<Set<PdfIndirectReference>, Set<PdfIndirectReference>> sets) {
        return pdfObject1.getIndirectReference() != null && sets.getFirst().stream()
                .anyMatch(reference -> isSameReference(reference, pdfObject1.getIndirectReference()))
                && pdfObject2.getIndirectReference() != null && sets.getSecond().stream()
                .anyMatch(reference -> isSameReference(reference, pdfObject2.getIndirectReference()));
    }

    private static boolean compareStructTreeElements(PdfDictionary structElement1, PdfDictionary structElement2,
                                                     UsuallyModifiedObjects usuallyModifiedObjects) {
        // Structure element comparison starts new bulk comparison, so already compared structure elements
        // have to be tracked separately. Otherwise, the same structure elements are compared over and over again,
        // which can take exponential time or never end in case of cycles.
        PdfIndirectReference reference = structElement1.getIndirectReference();
        Map<PdfIndirectReference, Boolean> comparisonResults = usuallyModifiedObjects.getStructTreeElementsResults();
        Boolean knownResult = comparisonResults.get(reference);
        if (knownResult != null) {
            return (boolean) knownResult;
        }
        // While the structure element is being compared, it is considered to be equal.
        // The actual result is going to be calculated by the comparison, which is already in progress.
        comparisonResults.put(reference, true);
        // The result is reported by the bulk comparison, which encountered this structure element.
        boolean result = compareStructTreeElements(structElement1,
                structElement2, usuallyModifiedObjects, new ValidationReport());
        comparisonResults.put(reference, result);
        return result;
    }

    static boolean compareStructTreeElements(PdfDictionary previousStructElement, PdfDictionary currentStructElement,
                                             UsuallyModifiedObjects usuallyModifiedObjects, ValidationReport report) {
        PdfDictionary previousStructElementCopy = new PdfDictionary(previousStructElement);
        previousStructElementCopy.remove(PdfName.K);
        previousStructElementCopy.remove(PdfName.P);
        previousStructElementCopy.remove(PdfName.Ref);
        previousStructElementCopy.remove(PdfName.Pg);
        PdfDictionary currentStructElementCopy = new PdfDictionary(currentStructElement);
        currentStructElementCopy.remove(PdfName.K);
        currentStructElementCopy.remove(PdfName.P);
        currentStructElementCopy.remove(PdfName.Ref);
        currentStructElementCopy.remove(PdfName.Pg);
        if (!comparePdfObjects(previousStructElementCopy, currentStructElementCopy, usuallyModifiedObjects)) {
            report.addReportItem(new ReportItem(DocumentRevisionsValidator.DOC_MDP_CHECK,
                    DocumentRevisionsValidator.STRUCT_TREE_ELEMENT_MODIFIED, ReportItem.ReportItemStatus.INVALID));
            return false;
        }
        return compareIndirectReferencesObjNums(previousStructElement.get(PdfName.P),
                currentStructElement.get(PdfName.P), report, "Struct tree element parent entry") &&
                compareIndirectReferencesObjNums(previousStructElement.get(PdfName.Ref),
                        currentStructElement.get(PdfName.Ref), report, "Struct tree element ref entry") &&
                compareIndirectReferencesObjNums(previousStructElement.get(PdfName.Pg),
                        currentStructElement.get(PdfName.Pg), report, "Struct tree element page entry");
    }

    static boolean compareIndirectReferencesObjNums(PdfObject prevObj, PdfObject currObj, ValidationReport report,
                                                    String type) {
        if (prevObj == null ^ currObj == null) {
            return false;
        }
        if (prevObj == null) {
            return true;
        }
        PdfIndirectReference prevObjRef = prevObj.getIndirectReference();
        PdfIndirectReference currObjRef = currObj.getIndirectReference();
        if (prevObjRef == null || currObjRef == null) {
            if (report != null) {
                report.addReportItem(new ReportItem(DocumentRevisionsValidator.DOC_MDP_CHECK,
                        MessageFormatUtil.format(DocumentRevisionsValidator.DIRECT_OBJECT, type),
                        ReportItem.ReportItemStatus.INVALID));
            }
            return false;
        }
        return DocumentRevisionPdfObjectComparator.isSameReference(prevObjRef, currObjRef);
    }

    static final class UsuallyModifiedObjects {
        private final Tuple2<Set<PdfIndirectReference>, Set<PdfIndirectReference>> referenceComparedObjects;
        private final Tuple2<Set<PdfIndirectReference>, Set<PdfIndirectReference>> structTreeElements;
        private final Map<PdfIndirectReference, Boolean> structTreeElementsResults = new HashMap<>();

        UsuallyModifiedObjects(Tuple2<Set<PdfIndirectReference>, Set<PdfIndirectReference>> referenceComparedObjects,
                               Tuple2<Set<PdfIndirectReference>, Set<PdfIndirectReference>> structTreeElements) {
            this.referenceComparedObjects = referenceComparedObjects;
            this.structTreeElements = structTreeElements;
        }

        Tuple2<Set<PdfIndirectReference>, Set<PdfIndirectReference>> getReferenceComparedObjects() {
            return referenceComparedObjects;
        }

        Tuple2<Set<PdfIndirectReference>, Set<PdfIndirectReference>> getStructTreeElements() {
            return structTreeElements;
        }

        Map<PdfIndirectReference, Boolean> getStructTreeElementsResults() {
            return structTreeElementsResults;
        }
    }
}
