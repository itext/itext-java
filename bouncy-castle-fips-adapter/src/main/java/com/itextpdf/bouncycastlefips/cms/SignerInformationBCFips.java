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

import com.itextpdf.bouncycastlefips.BouncyCastleFipsFactory;
import com.itextpdf.bouncycastlefips.operator.OperatorCreationExceptionBCFips;
import com.itextpdf.commons.bouncycastle.cms.AbstractCMSException;
import com.itextpdf.commons.bouncycastle.cms.ISignerId;
import com.itextpdf.commons.bouncycastle.cms.ISignerInformation;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.bouncycastle.operator.OperatorCreationException;

import java.security.cert.X509Certificate;

/**
 * Wrapper class for {@link SignerInformation}.
 */
public class SignerInformationBCFips implements ISignerInformation {
    private final SignerInformation signerInformation;

    /**
     * Creates new wrapper instance for {@link SignerInformation}.
     *
     * @param signerInformation {@link SignerInformation} to be wrapped
     */
    public SignerInformationBCFips(SignerInformation signerInformation) {
        this.signerInformation = signerInformation;
    }

    /**
     * Gets actual org.bouncycastle object being wrapped.
     *
     * @return wrapped {@link SignerInformation}.
     */
    public SignerInformation getSignerInformation() {
        return signerInformation;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ISignerId getSID() {
        return new SignerIdBCFips(signerInformation.getSID());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean verify(X509Certificate certificate) throws AbstractCMSException, OperatorCreationExceptionBCFips {
        try {
            return signerInformation.verify(new JcaSimpleSignerInfoVerifierBuilder()
                    .setProvider(new BouncyCastleFipsFactory().getProvider())
                    .build(certificate));
        } catch (CMSException e) {
            throw new CMSExceptionBCFips(e);
        } catch (OperatorCreationException e) {
            throw new OperatorCreationExceptionBCFips(e);
        }
    }
}
