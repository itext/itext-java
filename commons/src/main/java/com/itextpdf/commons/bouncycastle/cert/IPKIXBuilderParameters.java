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
package com.itextpdf.commons.bouncycastle.cert;

/**
 * This interface represents the wrapper for PKIXBuilderParameters that provides the ability
 * to switch between bouncy-castle and bouncy-castle FIPS implementations.
 */
public interface IPKIXBuilderParameters {

    /**
     * Adds a cert store to the list of cert stores searched by the builder.
     *
     * @param certStore the {@link ICertStore} to add
     */
    void addCertStore(ICertStore certStore);

    /**
     * Enables or disables revocation checking during path building.
     *
     * @param revocationEnabled {@code true} to enable revocation checking, {@code false} to disable
     */
    void setRevocationEnabled(boolean revocationEnabled);
}
