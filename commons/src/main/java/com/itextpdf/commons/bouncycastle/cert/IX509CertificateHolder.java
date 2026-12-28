/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2027 Apryse Group NV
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

import com.itextpdf.commons.bouncycastle.asn1.IASN1ObjectIdentifier;
import com.itextpdf.commons.bouncycastle.asn1.x509.IAlgorithmIdentifier;
import com.itextpdf.commons.bouncycastle.asn1.x509.ISubjectPublicKeyInfo;

/**
 * This interface represents the wrapper for X509CertificateHolder that provides the ability
 * to switch between bouncy-castle and bouncy-castle FIPS implementations.
 */
public interface IX509CertificateHolder {

    /**
     * Retrieves signature algorithm identifier from the certificate.
     *
     * @return signature algorithm.
     */
    IAlgorithmIdentifier getSignatureAlgorithm();

    /**
     * Retrieves an array of {@link IASN1ObjectIdentifier} representing subject attribute types.
     *
     * @return array of {@link IASN1ObjectIdentifier} representing subject attribute types
     */
    IASN1ObjectIdentifier[] getSubjectAttributeTypes();

    /**
     * Retrieves subject public key info from the certificate.
     *
     * @return {@link ISubjectPublicKeyInfo} representing subject public key info
     */
    ISubjectPublicKeyInfo getSubjectPublicKeyInfo();
}
