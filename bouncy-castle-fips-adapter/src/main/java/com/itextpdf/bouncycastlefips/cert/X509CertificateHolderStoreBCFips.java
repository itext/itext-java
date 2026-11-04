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

import com.itextpdf.bouncycastlefips.cms.SignerIdBCFips;
import com.itextpdf.commons.bouncycastle.cert.IX509CertificateHolder;
import com.itextpdf.commons.bouncycastle.cert.IX509CertificateHolderStore;
import com.itextpdf.commons.bouncycastle.cms.ISignerId;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cms.SignerId;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.util.Store;

/**
 * Wrapper class for {@link SignerInformation}.
 */
public class X509CertificateHolderStoreBCFips implements IX509CertificateHolderStore {
    private final Store<X509CertificateHolder> store;

    /**
     * Creates new wrapper instance for Store of X509CertificateHolder.
     *
     * @param store to be wrapped
     */
    public X509CertificateHolderStoreBCFips(Store<X509CertificateHolder> store) {
        this.store = store;
    }

    /**
     * Gets actual org.bouncycastle object being wrapped.
     *
     * @return wrapped store
     */
    public Store<X509CertificateHolder> getStore() {
        return store;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<IX509CertificateHolder> getAll() {
        return getMatches(null);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<IX509CertificateHolder> getMatches(ISignerId signerId) {
        SignerId signerIdSelector = signerId == null ? null : ((SignerIdBCFips) signerId).getSignerId();
        Collection<X509CertificateHolder> holders = store.getMatches(signerIdSelector);

        List<IX509CertificateHolder> result = new ArrayList<>(holders.size());
        for (X509CertificateHolder holder : holders) {
            result.add(new X509CertificateHolderBCFips(holder));
        }
        return result;
    }
}
