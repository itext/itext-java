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
package com.itextpdf.io.resolver.resource;

import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.test.AssertUtil;
import com.itextpdf.test.ExtendedITextTest;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Collections;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class RequestSettingsTest extends ExtendedITextTest {

    @Test
    public void settingRequestHeadersOverridesExistingTest() {
        RequestSettings settings = new RequestSettings()
                .withRequestHeader("Header1", "Value1");
        settings.withRequestHeaders(Collections.singletonMap("Header2", "Value2"));

        Assertions.assertEquals(1, settings.getRequestHeaders().size());
        Assertions.assertEquals("Value2", settings.getRequestHeaders().get("Header2"));
    }

    @Test
    public void settingRequestHeadersToNullCreatesEmptyMapTest() {
        RequestSettings settings = new RequestSettings()
                .withRequestHeader("Header1", "Value1");
        settings.withRequestHeaders(null);

        Assertions.assertEquals(0, settings.getRequestHeaders().size());
    }

    @Test
    public void settingRedirectIterationLimitZeroFailsTest() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RequestSettings()
                    .withRedirectIterationLimit(0);
        });
    }

    @Test
    public void settingNullUrlFilterAllowsAllTest() throws MalformedURLException {
        RequestSettings settings = new RequestSettings()
                .withUrlFilter(null);
        Assertions.assertTrue(settings.getUrlFilter().test(null));
        Assertions.assertTrue(settings.getUrlFilter().test(new URL("http://example.com/blabla")));
        Assertions.assertTrue(settings.getUrlFilter().test(new URL("http://example.com/test.exe")));
        Assertions.assertTrue(settings.getUrlFilter().test(new URL("http://example.com/test.c")));
        Assertions.assertTrue(settings.getUrlFilter().test(new URL("http://example.com/test.sh")));
    }

    @Test
    public void settingNullRedirectFilterAllowsAllTest() throws MalformedURLException {
        RequestSettings settings = new RequestSettings()
                .withRedirectFilter(null,null);
        Assertions.assertTrue(settings.getRedirectFilter().test(null, null));
        Assertions.assertTrue(settings.getRedirectFilter().test(
                new URL("https://example.com/blabla"),new URL("http://example.com/blabla")));
        Assertions.assertTrue(settings.getRedirectFilter().test(
                new URL("http://example.com"), new URL("file:///test.txt")));
    }


    @Test
    public void settingNullRedirectFilterMessageMethodCreatesDefaultMessageTest() throws MalformedURLException {
        RequestSettings settings = new RequestSettings()
                .withRedirectFilter((o,n) -> true,null);
        String uri1= "https://example.com/blabla";
        String uri2= "http://example.com/foo";
        AssertUtil.assertLogMessage(
                IoExceptionMessageConstant.REDIRECT_FILTER_FAILED,
                settings.getRedirectMessageFunction().apply(
                        new URL(uri1)
                        ,new URL(uri2)
                        ));
    }

    @Test
    public void settingNegateReadTimeoutFailsTest() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RequestSettings()
                    .withReadTimeout(-1);
        });
    }

    @Test
    public void settingNegativeConnectTimeoutFailsTest() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RequestSettings().withConnectTimeout(-1);
        });
    }

    @Test
    public void testDefaultRedirectFilter() throws MalformedURLException {
        RequestSettings settings = new RequestSettings();
        Assertions.assertFalse(settings.getRedirectFilter().test(
                new URL("https://example.com/blabla"),new URL("http://example.com/blabla")));
        Assertions.assertTrue(settings.getRedirectFilter().test(
                new URL("http://example.com"), new URL("Http://example.com")));
        Assertions.assertTrue(settings.getRedirectFilter().test(
                new URL("http://example.com"), new URL("http://other.example.com")));
        Assertions.assertTrue(settings.getRedirectFilter().test(
                new URL("http://example.com"), new URL("https://other.example.com")));
    }

    @Test
    public void testDefaultRedirectFilterMessageFunctionTest() throws MalformedURLException {
        RequestSettings settings = new RequestSettings();
        AssertUtil.assertLogMessage(
                IoExceptionMessageConstant.PROTOCOL_CHANGE_NOT_ALLOWED_REDIRECTION,
                settings.getRedirectMessageFunction().apply(
                        new URL("https://example.com/blabla")
                        ,new URL("http://example.com/blabla")));
    }

    @Test
    public void copyConstructorTest()  {
        RequestSettings original = new RequestSettings()
                .withConnectTimeout(1000)
                .withReadTimeout(2000)
                .withResourceSizeByteLimit(5_000_000)
                .withRedirectIterationLimit(5)
                .withUrlFilter(url -> url.getHost().equals("example.com"))
                .withRedirectFilter((from, to) ->  from.getHost().equals(to.getHost()),
                        (from, to) -> "Redirect from " + from + " to " + to + " is not allowed")
                .withRequestHeader("Header1", "Value1")
                .withRequestContent(new byte[]{1, 2, 3});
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
}
