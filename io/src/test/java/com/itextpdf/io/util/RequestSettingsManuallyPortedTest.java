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
package com.itextpdf.io.util;

import com.itextpdf.io.resolver.resource.RequestSettings;
import com.itextpdf.test.ExtendedITextTest;

import java.security.NoSuchAlgorithmException;
import javax.net.ssl.SSLContext;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class RequestSettingsManuallyPortedTest extends ExtendedITextTest {

    // Android-Conversion-Skip-Block-Start (DEVSIX-6459 Some different random connect exceptions on Android)
    @Test
    public void copyConstructorTest() throws NoSuchAlgorithmException {
        RequestSettings original = new RequestSettings()
                .withConnectTimeout(1000)
                .withReadTimeout(2000)
                .withResourceSizeByteLimit(5_000_000)
                .withRedirectIterationLimit(5)
                .withUrlFilter(url -> url.getHost().equals("example.com"))
                .withRedirectFilter((from, to) ->  from.getHost().equals(to.getHost()),
                        (from, to) -> "Redirect from " + from + " to " + to + " is not allowed")
                .withRequestHeader("Header1", "Value1")
                .withRequestContent(new byte[]{1, 2, 3})
                .withSslContext(SSLContext.getDefault());
        RequestSettings copy = new RequestSettings(original);


        Assertions.assertEquals(original.getConnectTimeout(), copy.getConnectTimeout());
        Assertions.assertEquals(original.getReadTimeout(), copy.getReadTimeout());
        Assertions.assertEquals(original.getResourceSizeByteLimit(), copy.getResourceSizeByteLimit());
        Assertions.assertEquals(original.getMaxRedirects(), copy.getMaxRedirects());
        Assertions.assertEquals(original.getUrlFilter(), copy.getUrlFilter());
        Assertions.assertEquals(original.getRedirectFilter(), copy.getRedirectFilter());
        Assertions.assertEquals(original.getRedirectMessageFunction(), copy.getRedirectMessageFunction());
        Assertions.assertEquals(original.getRequestHeaders(), copy.getRequestHeaders());
        Assertions.assertEquals(original.getSslContext(), copy.getSslContext());
        Assertions.assertArrayEquals(original.getRequestContent(), copy.getRequestContent());

        copy.withRequestContent(new byte[]{4, 5, 6});
        Assertions.assertNotEquals(original.getRequestContent(), copy.getRequestContent());

        Assertions.assertNotEquals(original, copy);
        Assertions.assertNotEquals(original.hashCode(), copy.hashCode());

        copy.withRequestHeader("Header1", "Value2");
        Assertions.assertNotEquals(original.getRequestHeaders(), copy.getRequestHeaders());
        Assertions.assertNotEquals(original, copy);
    }
    // Android-Conversion-Skip-Block-End
}
