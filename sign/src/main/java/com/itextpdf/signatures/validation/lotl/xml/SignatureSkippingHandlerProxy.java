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
package com.itextpdf.signatures.validation.lotl.xml;

import org.xml.sax.Attributes;

/**
 * {@link HandlerProxy} which does not report the content of the {@code ds:Signature} element.
 *
 * <p>
 * An enveloped signature does not cover the signature element itself, so its content carries no integrity guarantee
 * and must not be read as data of the signed document.
 */
public class SignatureSkippingHandlerProxy extends HandlerProxy {
    private static final String XMLDSIG_NAMESPACE = "http://www.w3.org/2000/09/xmldsig#";
    private static final String SIGNATURE_TAG = "Signature";

    // Number of elements currently open, starting from the outermost signature element. 0 means outside of it.
    private int signatureDepth = 0;

    /**
     * Creates a new {@link SignatureSkippingHandlerProxy} instance.
     *
     * @param handler the {@link IDefaultXmlHandler} to forward the events to
     */
    public SignatureSkippingHandlerProxy(IDefaultXmlHandler handler) {
        super(handler);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void startElement(String uri, String localName, String qName, Attributes attributes) {
        if (signatureDepth > 0 || (SIGNATURE_TAG.equals(localName) && XMLDSIG_NAMESPACE.equals(uri))) {
            ++signatureDepth;
            return;
        }
        super.startElement(uri, localName, qName, attributes);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void endElement(String uri, String localName, String qName) {
        if (signatureDepth > 0) {
            --signatureDepth;
            return;
        }
        super.endElement(uri, localName, qName);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void characters(char[] ch, int start, int length) {
        if (signatureDepth > 0) {
            return;
        }
        super.characters(ch, start, length);
    }
}
