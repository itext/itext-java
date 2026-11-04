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

import com.itextpdf.commons.bouncycastle.cert.IX509CertSelector;

import java.security.cert.X509CertSelector;
import java.security.cert.X509Certificate;
import java.util.Objects;

/**
 * Wrapper class for {@link X509CertSelector}.
 */
public class X509CertSelectorBCFips implements IX509CertSelector {
    private final X509CertSelector selector;

    /**
     * Creates new wrapper instance for {@link X509CertSelector}.
     *
     * @param selector {@link X509CertSelector} to be wrapped
     */
    public X509CertSelectorBCFips(X509CertSelector selector) {
        this.selector = selector;
    }

    /**
     * Gets actual java.security.cert object being wrapped.
     *
     * @return wrapped {@link X509CertSelector}.
     */
    public X509CertSelector getSelector() {
        return selector;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setCertificate(X509Certificate cert) {
        selector.setCertificate(cert);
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
        X509CertSelectorBCFips that = (X509CertSelectorBCFips) o;
        return Objects.equals(selector, that.selector);
    }

    /**
     * Returns a hash code value based on the wrapped object.
     */
    @Override
    public int hashCode() {
        return Objects.hash(selector);
    }

    /**
     * Delegates {@code toString} method call to the wrapped object.
     */
    @Override
    public String toString() {
        return selector.toString();
    }
}
