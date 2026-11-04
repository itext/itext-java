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

import com.itextpdf.bouncycastlefips.cert.X509CertificateHolderStoreBCFips;
import com.itextpdf.commons.bouncycastle.cert.IX509CertificateHolderStore;
import com.itextpdf.commons.bouncycastle.cms.ICMSSignedData;
import com.itextpdf.commons.bouncycastle.cms.ISignerInformationStore;

import org.bouncycastle.cms.CMSSignedData;

/**
 * Wrapper class for {@link CMSSignedData}.
 */
public class CMSSignedDataBCFips implements ICMSSignedData {

    private final CMSSignedData cmsSignedData;

    /**
     * Creates new wrapper instance for {@link CMSSignedData}.
     *
     * @param cmsSignedData {@link CMSSignedData} to be wrapped
     */
    public CMSSignedDataBCFips(CMSSignedData cmsSignedData) {
        this.cmsSignedData = cmsSignedData;
    }

    /**
     * Gets the wrapped {@link CMSSignedData} object.
     *
     * @return the wrapped {@link CMSSignedData} object.
     */
    public CMSSignedData getCmsSignedData() {
        return cmsSignedData;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ISignerInformationStore getSignerInfos() {
        return new SignerInformationStoreBCFips(cmsSignedData.getSignerInfos());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IX509CertificateHolderStore getCertificates() {
        return new X509CertificateHolderStoreBCFips(cmsSignedData.getCertificates());
    }
}
