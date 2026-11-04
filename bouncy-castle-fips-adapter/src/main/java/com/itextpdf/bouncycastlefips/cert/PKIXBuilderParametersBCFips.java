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

import com.itextpdf.commons.bouncycastle.cert.ICertStore;
import com.itextpdf.commons.bouncycastle.cert.IPKIXBuilderParameters;

import java.security.cert.PKIXBuilderParameters;
import java.util.Objects;

/**
 * Wrapper class for {@link PKIXBuilderParameters}.
 */
public class PKIXBuilderParametersBCFips implements IPKIXBuilderParameters {
    private final PKIXBuilderParameters parameters;

    /**
     * Creates new wrapper instance for {@link PKIXBuilderParameters}.
     *
     * @param parameters {@link PKIXBuilderParameters} to be wrapped
     */
    public PKIXBuilderParametersBCFips(PKIXBuilderParameters parameters) {
        this.parameters = parameters;
    }

    /**
     * Gets actual java.security.cert object being wrapped.
     *
     * @return wrapped {@link PKIXBuilderParameters}.
     */
    public PKIXBuilderParameters getParameters() {
        return parameters;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addCertStore(ICertStore certStore) {
        parameters.addCertStore(((CertStoreBCFips) certStore).getCertStore());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setRevocationEnabled(boolean revocationEnabled) {
        parameters.setRevocationEnabled(revocationEnabled);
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
        PKIXBuilderParametersBCFips that = (PKIXBuilderParametersBCFips) o;
        return Objects.equals(parameters, that.parameters);
    }

    /**
     * Returns a hash code value based on the wrapped object.
     */
    @Override
    public int hashCode() {
        return Objects.hash(parameters);
    }

    /**
     * Delegates {@code toString} method call to the wrapped object.
     */
    @Override
    public String toString() {
        return parameters.toString();
    }
}
