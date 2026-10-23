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

import com.itextpdf.commons.actions.data.ProductData;
import com.itextpdf.commons.actions.sequence.SequenceId;

/**
 * Abstract class which defines product functionality process event. Only for internal usage.
 */
public abstract class AbstractProductFunctionalityITextEvent extends AbstractIdentifiedITextEvent {
    private final String functionalityName;
    private final String functionalityInfo;

    /**
     * Creates an event associated with {@link SequenceId}. It may contain auxiliary meta data.
     *
     * @param sequenceId is a general identifier for the event
     * @param productData is a description of the product which has generated an event
     * @param functionalityName is a name of the functionality
     * @param functionalityInfo is a context of the functionality
     */
    protected AbstractProductFunctionalityITextEvent(SequenceId sequenceId, ProductData productData,
            String functionalityName, String functionalityInfo) {

        super(sequenceId, productData, null);
        this.functionalityName = functionalityName;
        this.functionalityInfo = functionalityInfo;
    }

    /**
     * Returns a name of the functionality.
     *
     * @return a name of the functionality
     */
    public String getFunctionalityName() {
        return functionalityName;
    }

    /**
     * Returns an information about the functionality.
     *
     * @return the additional information about the functionality
     */
    public String getFunctionalityInformation() {
        return functionalityInfo;
    }
}
