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
package com.itextpdf.commons.actions;

import com.itextpdf.commons.actions.contexts.IMetaInfo;
import com.itextpdf.commons.actions.data.ProductData;
import com.itextpdf.commons.actions.sequence.SequenceId;

import java.lang.ref.WeakReference;

/**
 * Represents an event with a unique identifier.
 *
 * <p>
 * Only for internal usage.
 */
public abstract class AbstractIdentifiedITextEvent extends AbstractContextBasedITextEvent {
    private final WeakReference<SequenceId> sequenceId;

    /**
     * Creates an event with a unique identifier.
     *
     * @param sequenceId is an identifier of event source
     * @param productData is a description of the product which has generated an event
     * @param metaInfo is an auxiliary meta info
     */
    protected AbstractIdentifiedITextEvent(SequenceId sequenceId, ProductData productData,
            IMetaInfo metaInfo) {
        super(productData, metaInfo);
        this.sequenceId = new WeakReference<>(sequenceId);
    }

    /**
     * Retrieves an identifier of event source.
     *
     * @return an identifier of event source
     */
    public SequenceId getSequenceId() {
        return (SequenceId) sequenceId.get();
    }
}
