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

import com.itextpdf.bouncycastleconnector.BouncyCastleFactoryCreator;
import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.kernel.exceptions.PdfException;
import com.itextpdf.kernel.utils.XmlProcessorCreator;

import java.io.IOException;
import java.io.InputStream;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.apache.xml.security.exceptions.XMLSecurityException;
import org.apache.xml.security.signature.Reference;
import org.apache.xml.security.signature.SignedInfo;
import org.apache.xml.security.signature.XMLSignature;
import org.apache.xml.security.transforms.Transforms;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

final class XmlValidationUtils {
    static final String CERTIFICATE_NOT_FOUND =
            "\"X509Certificate\" object isn't found in the signature. Other certificate sources are not supported.";
    static final String KEY_INFO_NULL = "Key info in XML signature cannot be null.";
    static final String DOCUMENT_ROOT_NOT_SIGNED = "XML signature doesn't cover the document root element. "
            + "One of its references must have an empty URI or refer to the Id of the root element.";
    static final String DUPLICATED_ID = "XML document contains more than one element with Id \"{0}\", "
            + "which is referenced by the XML signature.";
    static final String NOT_SAME_DOCUMENT_REFERENCE = "XML signature reference with URI \"{0}\" doesn't refer to "
            + "the signed document. Only references with an empty URI or a URI starting with \"#\" are allowed.";
    static final String UNSUPPORTED_TRANSFORM = "XML signature reference to the document root uses unsupported "
            + "transform \"{0}\". Only enveloped signature and canonicalization transforms are allowed.";

    private static final String SIGNED_PROPERTIES_TYPE = "http://uri.etsi.org/01903#SignedProperties";
    private static final String XPOINTER_PREFIX = "#xpointer(";

    // Transforms which keep the whole referenced element, except the enveloped signature, in the digest input.
    // ETSI TS 119 612 Annex B.1.0 rule 2 only allows the enveloped signature followed by the exclusive
    // canonicalization, but some trusted lists, especially not from EU, use the enveloped signature
    // alone. The other transforms don't exclude any content from the signature either.
    private static final Set<String> ALLOWED_TRANSFORMS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "http://www.w3.org/2000/09/xmldsig#enveloped-signature",
            "http://www.w3.org/TR/2001/REC-xml-c14n-20010315",
            "http://www.w3.org/TR/2001/REC-xml-c14n-20010315#WithComments",
            "http://www.w3.org/2006/12/xml-c14n11",
            "http://www.w3.org/2006/12/xml-c14n11#WithComments",
            "http://www.w3.org/2001/10/xml-exc-c14n#",
            "http://www.w3.org/2001/10/xml-exc-c14n#WithComments"
    )));

    private XmlValidationUtils() {
        // Private constructor so that the class instance cannot be instantiated.
    }

    // This method only successfully validates XMLs, which content is fully signed.
    // Signatures covering document partially or external signatures are considered invalid.
    static boolean createXmlDocumentAndCheckValidity(InputStream xmlDocumentInputStream,
                                                     CertificateSelector keySelector)
            throws IOException, SAXException, XMLSecurityException {
        Document xmlDocument = XmlProcessorCreator.createSafeDocumentBuilder(true, false)
                .parse(xmlDocumentInputStream);

        preProcessXmlDocument(xmlDocument);
        Node sigElement = xmlDocument.getElementsByTagName("ds:Signature").item(0);
        if (sigElement == null) {
            sigElement = xmlDocument.getElementsByTagName("dsig:Signature").item(0);
        }
        if (sigElement == null) {
            sigElement = xmlDocument.getElementsByTagName("Signature").item(0);
        }
        org.apache.xml.security.Init.init();
        XMLSignature signature = new XMLSignature((Element) sigElement, "", true,
                BouncyCastleFactoryCreator.getFactory().getProvider());

        if (signature.getKeyInfo() == null) {
            throw new PdfException(KEY_INFO_NULL);
        }
        X509Certificate cert = signature.getKeyInfo().getX509Certificate();
        if (cert == null) {
            throw new PdfException(CERTIFICATE_NOT_FOUND);
        }
        keySelector.setCertificate(cert);
        checkDocumentRootIsSigned(signature.getSignedInfo(), xmlDocument.getDocumentElement());
        return signature.checkSignatureValue(cert);
    }

    private static void checkDocumentRootIsSigned(SignedInfo signedInfo, Element rootElement)
            throws XMLSecurityException {
        // Every reference must point inside the document, so that nothing is retrieved during verification.
        for (int i = 0; i < signedInfo.getLength(); ++i) {
            checkSameDocumentReference(signedInfo.item(i).getURI());
        }
        for (int i = 0; i < signedInfo.getLength(); ++i) {
            Reference reference = signedInfo.item(i);
            // XAdES signed properties are inside the signature, which is not parsed as trusted list data.
            if (SIGNED_PROPERTIES_TYPE.equals(reference.getType())) {
                continue;
            }
            if (!isReferenceToRoot(reference.getURI(), rootElement)) {
                continue;
            }
            checkTransforms(reference.getTransforms());
            // If we're here, it means root is signed indeed and everything is correct.
            return;
        }
        throw new PdfException(DOCUMENT_ROOT_NOT_SIGNED);
    }

    private static void checkTransforms(Transforms transforms) throws XMLSecurityException {
        int transformsCount = transforms == null ? 0 : transforms.getLength();
        for (int i = 0; i < transformsCount; ++i) {
            String algorithm = transforms.item(i).getURI();
            if (!ALLOWED_TRANSFORMS.contains(algorithm)) {
                throw new PdfException(MessageFormatUtil.format(UNSUPPORTED_TRANSFORM, algorithm));
            }
        }
    }

    private static void checkSameDocumentReference(String uri) {
        // A missing URI attribute means the referenced data is identified by the application, i.e. it is external.
        if (uri == null || !(uri.isEmpty() || uri.startsWith("#"))) {
            throw new PdfException(MessageFormatUtil.format(NOT_SAME_DOCUMENT_REFERENCE, uri));
        }
    }

    private static boolean isReferenceToRoot(String uri, Element rootElement) {
        if (uri.isEmpty()) {
            return true;
        }
        if (!uri.startsWith("#") || uri.startsWith(XPOINTER_PREFIX)) {
            return false;
        }
        String id = uri.substring(1);
        if (!hasId(rootElement, id)) {
            return false;
        }
        // With duplicated Ids, the element resolved by the signature might not be the root element.
        if (countElementsWithId(rootElement, id) > 1) {
            throw new PdfException(MessageFormatUtil.format(DUPLICATED_ID, id));
        }
        return true;
    }

    private static boolean hasId(Element element, String id) {
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); ++i) {
            Node attribute = attributes.item(i);
            if (isIdAttribute(attribute) && id.equals(attribute.getNodeValue())) {
                return true;
            }
        }
        return false;
    }

    private static int countElementsWithId(Element element, String id) {
        int count = hasId(element, id) ? 1 : 0;
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); ++i) {
            Node child = children.item(i);
            if (child instanceof Element) {
                count += countElementsWithId((Element) child, id);
            }
        }
        return count;
    }

    private static boolean isIdAttribute(Node attribute) {
        return "ID".equalsIgnoreCase(attribute.getLocalName());
    }

    private static void preProcessXmlDocument(Document xmlDocument) {
        Element rootElement = xmlDocument.getDocumentElement();
        setIdRecursively(rootElement);
    }

    private static void setIdRecursively(Element element) {
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); ++i) {
            Node attribute = attributes.item(i);
            if (isIdAttribute(attribute)) {
                element.setIdAttribute(attribute.getNodeName(), true);
            }
        }

        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); ++i) {
            Node child = children.item(i);
            if (child instanceof Element) {
                setIdRecursively((Element) child);
            }
        }
    }
}
