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
package com.itextpdf.bouncycastlefips.cert;

import com.itextpdf.commons.bouncycastle.cert.IPKIXCertPathBuilderResult;
import com.itextpdf.commons.bouncycastle.cert.ITrustAnchor;

import java.security.cert.CertPath;
import java.security.cert.PKIXCertPathBuilderResult;
import java.security.cert.TrustAnchor;
import java.util.Objects;

/**
 * Wrapper class for {@link PKIXCertPathBuilderResult}.
 */
public class PKIXCertPathBuilderResultBCFips implements IPKIXCertPathBuilderResult {
    private final PKIXCertPathBuilderResult result;

    /**
     * Creates new wrapper instance for {@link PKIXCertPathBuilderResult}.
     *
     * @param result {@link PKIXCertPathBuilderResult} to be wrapped
     */
    public PKIXCertPathBuilderResultBCFips(PKIXCertPathBuilderResult result) {
        this.result = result;
    }

    /**
     * Gets actual java.security.cert object being wrapped.
     *
     * @return wrapped {@link PKIXCertPathBuilderResult}.
     */
    public PKIXCertPathBuilderResult getResult() {
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ITrustAnchor getTrustAnchor() {
        TrustAnchor anchor = result.getTrustAnchor();
        return anchor == null ? null : new TrustAnchorBCFips(anchor);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CertPath getCertPath() {
        return result.getCertPath();
    }

    /**
     * Indicates whether some other object is "equal to" this one. Compares wrapped objects.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        PKIXCertPathBuilderResultBCFips that = (PKIXCertPathBuilderResultBCFips) o;
        return Objects.equals(result, that.result);
    }

    /**
     * Returns a hash code value based on the wrapped object.
     */
    @Override
    public int hashCode() {
        return Objects.hash(result);
    }

    /**
     * Delegates {@code toString} method call to the wrapped object.
     */
    @Override
    public String toString() {
        return result.toString();
    }
}
