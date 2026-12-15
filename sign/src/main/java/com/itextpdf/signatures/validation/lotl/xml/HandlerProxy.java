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
import org.xml.sax.helpers.DefaultHandler;

import java.util.HashMap;

/**
 * SAX {@link DefaultHandler} which forwards every element and character event to an {@link IDefaultXmlHandler}.
 */
public class HandlerProxy extends DefaultHandler {
    private final IDefaultXmlHandler handler;

    /**
     * Creates a new {@link HandlerProxy} instance.
     *
     * @param handler the {@link IDefaultXmlHandler} to forward the events to
     */
    public HandlerProxy(IDefaultXmlHandler handler) {
        this.handler = handler;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void startElement(String uri, String localName, String qName, Attributes attributes) {
        HashMap<String, String> attributesMap = new HashMap<>();
        for (int i = 0; i < attributes.getLength(); i++) {
            attributesMap.put(attributes.getQName(i), attributes.getValue(i));
        }
        handler.startElement(uri, localName, qName, attributesMap);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void endElement(String uri, String localName, String qName) {
        handler.endElement(uri, localName, qName);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void characters(char[] ch, int start, int length) {
        handler.characters(ch, start, length);
    }
}
