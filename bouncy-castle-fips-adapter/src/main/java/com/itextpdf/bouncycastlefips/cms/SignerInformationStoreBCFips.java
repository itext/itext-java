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
package com.itextpdf.bouncycastlefips.cms;

import com.itextpdf.commons.bouncycastle.cms.ISignerInformation;
import com.itextpdf.commons.bouncycastle.cms.ISignerInformationStore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.SignerInformationStore;

/**
 * Wrapper class for {@link SignerInformationStore}.
 */
public class SignerInformationStoreBCFips implements ISignerInformationStore {
    private final SignerInformationStore signerInformationStore;

    /**
     * Creates new wrapper instance for {@link SignerInformationStore}.
     *
     * @param signerInformationStore {@link SignerInformationStore} to be wrapped
     */
    public SignerInformationStoreBCFips(SignerInformationStore signerInformationStore) {
        this.signerInformationStore = signerInformationStore;
    }

    /**
     * Gets actual org.bouncycastle object being wrapped.
     *
     * @return wrapped {@link SignerInformationStore}.
     */
    public SignerInformationStore getSignerInformationStore() {
        return signerInformationStore;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ISignerInformation> getSigners() {
        Collection<SignerInformation> signers = signerInformationStore.getSigners();

        List<ISignerInformation> signersInformation = new ArrayList<>(signers.size());
        for (SignerInformation signer : signers) {
            signersInformation.add(new SignerInformationBCFips(signer));
        }
        return signersInformation;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int size() {
        return signerInformationStore.size();
    }
}
