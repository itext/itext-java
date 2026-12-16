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

import com.itextpdf.commons.utils.FileUtil;
import com.itextpdf.commons.utils.StringNormalizer;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.resolver.resource.RequestSettings;
import com.itextpdf.test.AssertUtil;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.TestUtil;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.security.Security;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;
import javax.net.ssl.SSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("UnitTest")
public class UrlUtilTest extends ExtendedITextTest {

    private static final String destinationFolder = "./target/test/com/itextpdf/io/UrlUtilTest/";


    @BeforeAll
    public static void beforeClass() {
        Security.addProvider(new BouncyCastleProvider());
        createDestinationFolder(destinationFolder);
    }


    @ParameterizedTest(name = "isSameSite_{3}")
    @MethodSource("isSameSiteSource")
    public void isSameSiteTest(URL url1, URL url2, Boolean expectedResult, String title) {
        Assertions.assertEquals(expectedResult, UrlUtil.isSameSite(url1, url2),() ->
        "Expected isSameSite(" + url1 + ", " + url2 + ") to be " + expectedResult);
    }

    public static Iterable<Object[]> isSameSiteSource() throws MalformedURLException {
        return Arrays.asList(new Object[][]{
                {new URL("http://test.com"),new URL("http://test.com:80"), Boolean.TRUE, "defaultAndProvidedHttpPort"},
                {new URL("https://test.com"),new URL("https://test.com:443"), Boolean.TRUE, "defaultAndProvidedHttpsPort"},
                {new URL("http://test.com"),new URL("http://test.com:88"), Boolean.FALSE, "defaultAndAlternativeProvidedHttpPort"},
                {new URL("https://test.com"),new URL("https://test.com:8443"), Boolean.FALSE, "defaultAndAlternativeProvidedHttpsPort"},
                {new URL("http://test.com"),new URL("https://test.com"), Boolean.FALSE, "protocolsDiffer"},
                {new URL("http://test.com"),new URL("http://test.be"), Boolean.FALSE, "differentTLDs"},
                {new URL("http://test.com/someResource"),new URL("http://test.com/someOtherResource"), Boolean.TRUE, "pathsDiffer"},
                {new URL("http://test.com/someResource?some=value"),new URL("http://test.com/someResource?someother=value"), Boolean.TRUE, "queryParametersDiffer"},
                {new URL("http://test.com/someResource"),new URL("hTtp://test.com/someResource"), Boolean.TRUE, "caseInsensitiveProtocol"},
                {new URL("http://test.com"),new URL("http://TEST.com"), Boolean.TRUE, "caseInsensitiveHost"},
                {new URL("http://test.com:8080"),new URL("http://test.com:8080"), Boolean.TRUE, "sameExplicitNonDefaultPort"},
                {new URL("http://test.com:8080"),new URL("http://test.com:9090"), Boolean.FALSE, "differentExplicitNonDefaultPorts"},
                {new URL("http://test.com"),new URL("http://www.test.com"), Boolean.FALSE, "subdomainDiffers"},
                {new URL("http://a.test.com"),new URL("http://b.test.com"), Boolean.FALSE, "differentSubdomains"},
                {new URL("http://user:pass@test.com"),new URL("http://test.com"), Boolean.TRUE, "userInfoIgnored"},
                {new URL("http://127.0.0.1"),new URL("http://127.0.0.1"), Boolean.TRUE, "sameIpv4Host"},
                {new URL("http://[::1]"),new URL("http://[::1]"), Boolean.TRUE, "sameIpv6Host"},
                {new URL("http://test.com"),new URL("http://test.com/"), Boolean.TRUE, "trailingSlash"},
        });
    }

    @ParameterizedTest(name = "sanitizeUrl_{2}")
    @MethodSource("sanitizeUrlSource")
    public void sanitizeUrlTest(URL url, String expected, String title) throws MalformedURLException {
        Assertions.assertEquals(expected, UrlUtil.sanitizeUrl(url),
                () -> "Expected sanitizeUrl(" + url + ") to be " + expected);
    }

    public static Iterable<Object[]> sanitizeUrlSource() throws MalformedURLException {
        return Arrays.asList(new Object[][]{
                {new URL("http://test.com/path"), "http://test.com/path", "plainUrlUnchanged"},
                {new URL("http://test.com/path?secret=abc"), "http://test.com/path", "queryStringRemoved"},
                {new URL("http://test.com/path?a=1&b=2&c=3"), "http://test.com/path", "multipleQueryParamsRemoved"},
                {new URL("http://test.com/path?"), "http://test.com/path", "emptyQueryRemoved"},
                {new URL("http://user:pass@test.com/path"), "http://test.com/path", "userInfoRemoved"},
                {new URL("http://user@test.com/path"), "http://test.com/path", "usernameOnlyRemoved"},
                {new URL("http://test.com/path#section"), "http://test.com/path", "fragmentRemoved"},
                {new URL("https://user:pass@test.com/path?token=xyz#frag"), "https://test.com/path",
                        "allSensitivePartsRemoved"},
                {new URL("http://test.com:8080/path"), "http://test.com:8080/path", "explicitPortPreserved"},
                {new URL("http://test.com"), "http://test.com", "noPathNoPort"},
                {new URL("https://test.com/secure"), "https://test.com/secure", "httpsScheme"},
                {new URL("http://test.com/"), "http://test.com/", "rootPathPreserved"},
        });
    }


    private void assertRegexMatch(String regex, String string) {
        Pattern pattern = Pattern.compile(regex);
        Assertions.assertTrue(pattern.matcher(string).matches(),
                "Expected string to match regex: " + regex + ", but got: " + string);
    }
}
