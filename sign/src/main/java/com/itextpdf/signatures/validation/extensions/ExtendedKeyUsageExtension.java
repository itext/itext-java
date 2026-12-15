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
package com.itextpdf.signatures.validation.extensions;

import com.itextpdf.bouncycastleconnector.BouncyCastleFactoryCreator;
import com.itextpdf.commons.bouncycastle.IBouncyCastleFactory;
import com.itextpdf.commons.bouncycastle.asn1.x509.IKeyPurposeId;
import com.itextpdf.kernel.crypto.OID;

import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Class representing "Extended Key Usage" extension.
 */
public class ExtendedKeyUsageExtension extends CertificateExtension {
    public static final String ANY_EXTENDED_KEY_USAGE_OID = "2.5.29.37.0";
    public static final String TIME_STAMPING = "1.3.6.1.5.5.7.3.8";
    public static final String OCSP_SIGNING = "1.3.6.1.5.5.7.3.9";
    public static final String CODE_SIGNING = "1.3.6.1.5.5.7.3.3";
    public static final String CLIENT_AUTH = "1.3.6.1.5.5.7.3.2";

    private static final IBouncyCastleFactory FACTORY = BouncyCastleFactoryCreator.getFactory();
    public static final String EXPECTED_KEY_USAGES = "Expected extended key usages:";
    public static final String ACTUAL = "But found :";
    public static final String NO_EXTENDED_KEY_USAGES_WERE_FOUND = " But no extended key usages were found.";
    public static final String ERROR_OCCURRED_DURING_RETRIEVAL = " But error occurred during retrieval ";

    // Key purposes which shall be granted to the certificate explicitly. RFC 6960 section 4.2.2.2 requires
    // id-kp-OCSPSigning to be present in the certificate of a delegated OCSP responder, and RFC 3161 section 2.3
    // requires id-kp-timeStamping to be present in the certificate of a TSA, so anyExtendedKeyUsage doesn't
    // grant these two key purposes.
    private static final Set<String> EXPLICITLY_REQUIRED_KEY_PURPOSES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(OCSP_SIGNING, TIME_STAMPING)));

    private final List<String> extendedKeyUsageOids;
    private String errorMessage = "";

    /**
     * Create new {@link ExtendedKeyUsageExtension} instance.
     *
     * @param extendedKeyUsageOids strings {@link List}, representing extended key usages OIDs
     */
    public ExtendedKeyUsageExtension(List<String> extendedKeyUsageOids) {
        super(OID.X509Extensions.EXTENDED_KEY_USAGE, FACTORY.createExtendedKeyUsage(
                createKeyPurposeIds(extendedKeyUsageOids)).toASN1Primitive());
        this.extendedKeyUsageOids = extendedKeyUsageOids;
    }

    /**
     * Check if this extension is present in the provided certificate. In case of {@link ExtendedKeyUsageExtension},
     * check if this extended key usage OIDs are present. Other values may be present as well.
     * <p>
     * anyExtendedKeyUsage, which is present in the certificate, satisfies any expected key usage except for
     * OCSP signing and time stamping, because those two shall be granted to the certificate explicitly.
     *
     * @param certificate {@link X509Certificate} in which this extension shall be present
     *
     * @return {@code true} if all OIDs are present in certificate extension, {@code false} otherwise
     */
    @Override
    public boolean existsInCertificate(X509Certificate certificate) {
        List<String> providedExtendedKeyUsage;
        try {
            providedExtendedKeyUsage = (List<String>) certificate.getExtendedKeyUsage();
        } catch (CertificateParsingException | RuntimeException e) {
            errorMessage = ERROR_OCCURRED_DURING_RETRIEVAL + e.getClass().getName() + " " + e.getMessage();
            return false;
        }

        if (providedExtendedKeyUsage == null) {
            errorMessage = NO_EXTENDED_KEY_USAGES_WERE_FOUND;
            return false;
        }

        if (new HashSet<>(providedExtendedKeyUsage).containsAll(extendedKeyUsageOids)) {
            return true;
        }

        if (providedExtendedKeyUsage.contains(ANY_EXTENDED_KEY_USAGE_OID) && !explicitKeyPurposeRequired()) {
            return true;
        }

        StringBuilder sb = new StringBuilder(ACTUAL);
        char sep = '(';
        for (String usage : providedExtendedKeyUsage) {
            sb.append(sep).append(usage);
            sep = ',';
        }
        sb.append(')');
        errorMessage = sb.toString();
        return false;
    }

    private boolean explicitKeyPurposeRequired() {
        for (String oid : extendedKeyUsageOids) {
            if (EXPLICITLY_REQUIRED_KEY_PURPOSES.contains(oid)) {
                return true;
            }
        }
        return false;
    }

    private static IKeyPurposeId[] createKeyPurposeIds(List<String> extendedKeyUsageOids) {
        IKeyPurposeId[] keyPurposeIds = new IKeyPurposeId[extendedKeyUsageOids.size()];
        for (int i = 0; i < extendedKeyUsageOids.size(); ++i) {
            keyPurposeIds[i] =
                    FACTORY.createKeyPurposeId(FACTORY.createASN1ObjectIdentifier(extendedKeyUsageOids.get(i)));
        }
        return keyPurposeIds;
    }

    @Override
    public String getMessage() {
        StringBuilder sb = new StringBuilder(EXPECTED_KEY_USAGES);
        char sep = '(';
        for (String usage : extendedKeyUsageOids) {
            sb.append(sep).append(usage);
            sep = ',';
        }
        sb.append(')');
        sb.append(errorMessage);
        return sb.toString();
    }
}
