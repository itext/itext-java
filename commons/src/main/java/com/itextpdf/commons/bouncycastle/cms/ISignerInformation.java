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
package com.itextpdf.commons.bouncycastle.cms;

import com.itextpdf.commons.bouncycastle.operator.AbstractOperatorCreationException;

import java.security.cert.X509Certificate;

/**
 * This interface represents the wrapper for SignerInformation that provides the ability
 * to switch between bouncy-castle and bouncy-castle FIPS implementations.
 */
public interface ISignerInformation {

    /**
     * Calls actual {@code getSID} method for the wrapped SignerInformation object.
     *
     * @return {@link ISignerId} the wrapper for received SignerId object.
     */
    ISignerId getSID();

    /**
     * Verify that the given verifier can successfully verify the signature on this ISignerInformation object.
     *
     * @param certificate certificate for verification.
     *
     * @return {@code true} if the signer information is verified, {@code false} otherwise.
     *
     * @throws AbstractCMSException if any verification exception occurs
     * @throws AbstractOperatorCreationException if any verifying operation creation exception occurs
     */
    boolean verify(X509Certificate certificate) throws AbstractCMSException, AbstractOperatorCreationException;
}
