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

import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.commons.utils.StringNormalizer;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.test.ExtendedITextTest;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("IntegrationTest")
class DefaultResourceRetrieverTest extends ExtendedITextTest {
    private final static String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/io/resolver/resource/";
    public static final String HEADER_NAME_USER_AGENT = "User-agent";
    public static final String HEADER_NAME_TEST_HEADER = "Test-header";
    public static final String HEADER_VALUE_DEFAULT_USER_AGENT = "DEFAULT User Agent";
    public static final String HEADER_VALUE_TEST_USER_AGENT = "TEST User Agent";

    public static final String HEADER_VALUE_DEFAULT_TEST_HEADER = "DEFAULT test header";
    public static final String COMPLETE_USER_AGENT = HEADER_NAME_USER_AGENT + ": " + HEADER_VALUE_DEFAULT_USER_AGENT;
    public static final String COMPLETE_TEST_USER_AGENT = HEADER_NAME_USER_AGENT + ": " + HEADER_VALUE_TEST_USER_AGENT;
    public static final String COMPLETE_TEST_HEADER = HEADER_NAME_TEST_HEADER + ": " + HEADER_VALUE_DEFAULT_TEST_HEADER;



    @Test
    public void connectionSettingsSetterAndGetterTest() throws MalformedURLException {
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        RequestSettings requestSettings = new RequestSettings()
                .withConnectTimeout(1000)
                .withReadTimeout(2000)
                .withUrlFilter(url -> url.getProtocol().equals("https"));
        resourceRetriever.setRequestSettings(requestSettings);

        Assertions.assertEquals(1000, resourceRetriever.getRequestSettings().getConnectTimeout());
        Assertions.assertEquals(2000, resourceRetriever.getRequestSettings().getReadTimeout());
        Assertions.assertFalse(resourceRetriever.getRequestSettings().getUrlFilter().test(new URL("http://example.com")));
        Assertions.assertTrue(resourceRetriever.getRequestSettings().getUrlFilter().test(new URL("https://example.com")));

        Assertions.assertArrayEquals(requestSettings.getRequestContent(), resourceRetriever.getRequestSettings().getRequestContent());
        Assertions.assertEquals(requestSettings.getRequestHeaders(), resourceRetriever.getRequestSettings().getRequestHeaders());
        Assertions.assertEquals(requestSettings.getResourceSizeByteLimit(), resourceRetriever.getRequestSettings().getResourceSizeByteLimit());
        Assertions.assertEquals(requestSettings.getResourceSizeByteLimit(), resourceRetriever.getRequestSettings().getResourceSizeByteLimit());
        Assertions.assertEquals(requestSettings.getMaxRedirects(), resourceRetriever.getRequestSettings().getMaxRedirects());
        Assertions.assertEquals(requestSettings.getSslContext(), resourceRetriever.getRequestSettings().getSslContext());
    }

    @Test
    public void setRequestSettingsWithUrlFilterHonorsFilterUrlMethodTest() throws MalformedURLException {
        DefaultResourceRetriever resourceRetriever =  new FilteredResourceRetriever(
                url -> "https".equals(url.getProtocol()));
        RequestSettings requestSettings = new RequestSettings()
                .withConnectTimeout(1000)
                .withReadTimeout(2000)
                .withUrlFilter(url -> url.getPort()==8443);
        resourceRetriever.setRequestSettings(requestSettings);

        Assertions.assertFalse(resourceRetriever.getRequestSettings().getUrlFilter().test(
                new URL("https://example.com")));
        Assertions.assertFalse(resourceRetriever.getRequestSettings().getUrlFilter().test(
                new URL("http://example.com")));
        Assertions.assertFalse(resourceRetriever.getRequestSettings().getUrlFilter().test(
                new URL("http://example.com:8443")));
        Assertions.assertTrue(resourceRetriever.getRequestSettings().getUrlFilter().test(
                new URL("https://example.com:8443")));
    }

    @Test
    public void connectTimeoutTest() {
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        resourceRetriever.setConnectTimeout(500);
        Assertions.assertEquals(500, resourceRetriever.getConnectTimeout());
    }

    @Test
    public void readTimeoutTest() {
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        resourceRetriever.setReadTimeout(500);
        Assertions.assertEquals(500, resourceRetriever.getReadTimeout());
    }

    @Test
    public void setResourceByLimitTest() {
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        resourceRetriever.setResourceSizeByteLimit(1000);
        Assertions.assertEquals(1000, resourceRetriever.getResourceSizeByteLimit());
    }




    private static class FilteredResourceRetriever extends DefaultResourceRetriever {

        private final Predicate<URL> urlFilter;

        public FilteredResourceRetriever(Predicate<URL> urlFilter) {
            super();
            this.urlFilter = urlFilter;
        }

        @Override
        public boolean urlFilter(URL url) {
            return urlFilter.test(url); // Filter all resources
        }
    }
}
