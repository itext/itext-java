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
// Android-Conversion-Skip-Line (TestResourceServer is not supported on Android)
import com.itextpdf.io.util.TestResourceServer;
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
public class DefaultResourceRetrieverTest extends ExtendedITextTest {
    private final static String SOURCE_FOLDER = "./src/test/resources/com/itextpdf/io/resolver/resource/";
    public static final String HEADER_NAME_USER_AGENT = "User-agent";
    public static final String HEADER_NAME_TEST_HEADER = "Test-header";
    public static final String HEADER_VALUE_DEFAULT_USER_AGENT = "DEFAULT User Agent";
    public static final String HEADER_VALUE_TEST_USER_AGENT = "TEST User Agent";

    public static final String HEADER_VALUE_DEFAULT_TEST_HEADER = "DEFAULT test header";
    public static final String COMPLETE_USER_AGENT = HEADER_NAME_USER_AGENT + ": " + HEADER_VALUE_DEFAULT_USER_AGENT;
    public static final String COMPLETE_TEST_USER_AGENT = HEADER_NAME_USER_AGENT + ": " + HEADER_VALUE_TEST_USER_AGENT;
    public static final String COMPLETE_TEST_HEADER = HEADER_NAME_TEST_HEADER + ": " + HEADER_VALUE_DEFAULT_TEST_HEADER;

    // Android-Conversion-Skip-Block-Start (DEVSIX-6459 Some different random connect exceptions on Android)
    private TestResourceServer server;

    @AfterEach
    public void tearDown() {
        if (server != null) {
            server.stop();
        }
    }
    // Android-Conversion-Skip-Block-End (DEVSIX-6459 Some different random connect exceptions on Android)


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

    // Android-Conversion-Skip-Block-Start (DEVSIX-6459 Some different random connect exceptions on Android)
    @Test
    public void filterOutFilteredResourcesTest() throws IOException {
        URL exampleDomainPage = new File(SOURCE_FOLDER + "example-dom-page.html").toURI().toURL();
        DefaultResourceRetriever resourceRetriever = new FilteredResourceRetriever(url -> false);
        Assertions.assertFalse(resourceRetriever.urlFilter(exampleDomainPage));

        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> resourceRetriever.getInputStreamByUrl(exampleDomainPage));
        Assertions.assertEquals(
                MessageFormatUtil.format(IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT, exampleDomainPage.toString()),
                ex.getMessage());
        ex = Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> resourceRetriever.get(exampleDomainPage, new byte[0], new HashMap<>(0)));
        Assertions.assertEquals(
                MessageFormatUtil.format(IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT, exampleDomainPage.toString()),
                ex.getMessage());
    }


    @Test
    public void retrieveResourceReadTimeoutTest() {
        server = new TestResourceServer(
                (cs, r) -> {
                    try {
                        //nothing to return here, just sleep to simulate a read timeout
                        Thread.sleep(1000);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
        );
        server.start();
        URL url = server.getBaseUrl();
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        resourceRetriever.setReadTimeout(500);

        Exception e = Assertions.assertThrows(java.net.SocketTimeoutException.class,
                () -> resourceRetriever.getInputStreamByUrl(url)
        );
        Assertions.assertEquals("read timed out", StringNormalizer.toLowerCase(e.getMessage()));
    }

    @Test
    public void retrieveResourceConnectTimeoutTest() throws IOException {
        URL url = new URL("http://10.255.255.1/");

        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        resourceRetriever.setConnectTimeout(500);

        Exception e = Assertions.assertThrows(java.net.SocketTimeoutException.class,
                () -> resourceRetriever.getInputStreamByUrl(url)
        );
        Assertions.assertEquals("connect timed out", StringNormalizer.toLowerCase(e.getMessage()));
    }

    @Test
    public void redirectingFilterGetTest() {
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 1",
                        "Location", "/redirected1.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 2",
                        "Location", "/redirected2.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 3",
                        "Location", "/redirected3.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 4",
                        "Location", "/redirected4.xhtml",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createSimpleResponseHandler());
        server.start();

        URL url = server.getBaseUrl();
        DefaultResourceRetriever resourceRetriever = new FilteredResourceRetriever(
                uri ->
                        !uri.getFile().endsWith("xhtml"));

        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> resourceRetriever.get(url, new byte[0], new HashMap<>(0)));
        Assertions.assertEquals(
                MessageFormatUtil.format(IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT,
                        url.toString() + "redirected4.xhtml"),ex.getMessage());
    }

    @Test
    public void redirectingFilterGetInputStreamByUrlTest() {
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 1",
                        "Location", "/redirected1.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 2",
                        "Location", "/redirected2.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 3",
                        "Location", "/redirected3.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 4",
                        "Location", "/redirected4.xhtml",
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createSimpleResponseHandler());
        server.start();

        URL url = server.getBaseUrl();
        DefaultResourceRetriever resourceRetriever = new FilteredResourceRetriever(
                uri ->
                        !uri.getFile().endsWith("xhtml"));

        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> resourceRetriever.getInputStreamByUrl(url));
        Assertions.assertEquals(
                MessageFormatUtil.format(IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT,
                        url.toString() + "redirected4.xhtml"),ex.getMessage());
    }

    @Test
    public void loadGetByteArrayByUrl() throws IOException {
        URL itextBlogPost = new File(SOURCE_FOLDER + "itext-blog-post.html").toURI().toURL();
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        byte[] data = resourceRetriever.getByteArrayByUrl(itextBlogPost);
        Assertions.assertNotNull(data);
        Assertions.assertTrue(data.length > 0);
    }

    @Test
    public void loadWithRequestAndMixedHeadersTest() throws IOException {
        Map<String, List<String>> headers = new HashMap<String, List<String>>();
        server = new TestResourceServer(
                (cs, r) -> {
                    r.getHeaders().forEach((k, v) -> headers.put(k, v));
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();
        URL url = server.getBaseUrl();
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        Map<String, String> defaultHeaders = new HashMap<>(3);
        defaultHeaders.put(HEADER_NAME_USER_AGENT, HEADER_VALUE_DEFAULT_USER_AGENT);
        defaultHeaders.put(HEADER_NAME_TEST_HEADER, HEADER_VALUE_DEFAULT_TEST_HEADER);
        resourceRetriever.setRequestHeaders(defaultHeaders);
        Map<String, String> getHeaders = Collections.singletonMap(HEADER_NAME_USER_AGENT, HEADER_VALUE_TEST_USER_AGENT);
        try {
            resourceRetriever.get(url, new byte[0], getHeaders);
        } catch (Exception e) {
            // exception is expected here, but we do not care
        }
        Assertions.assertTrue(headers.containsKey(HEADER_NAME_USER_AGENT));
        Assertions.assertTrue(headers.containsKey(HEADER_NAME_TEST_HEADER));
        Assertions.assertEquals(HEADER_VALUE_TEST_USER_AGENT, headers.get(HEADER_NAME_USER_AGENT).get(0));
        Assertions.assertEquals(HEADER_VALUE_DEFAULT_TEST_HEADER, headers.get(HEADER_NAME_TEST_HEADER).get(0));
    }

    @Test
    public void loadWithRequestGetHeadersTest() throws IOException {
        Map<String, List<String>> headers = new HashMap<String, List<String>>();
        server = new TestResourceServer(
                (cs, r) -> {
                    r.getHeaders().forEach((k, v) -> headers.put(k, v));
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();
        URL url = server.getBaseUrl();
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        Map<String, String> getHeaders = Collections.singletonMap(HEADER_NAME_USER_AGENT, HEADER_VALUE_TEST_USER_AGENT);
        try {
            resourceRetriever.get(url, new byte[0], getHeaders);
        } catch (Exception e) {
            // exception is expected here, but we do not care
        }
        Assertions.assertTrue(headers.containsKey(HEADER_NAME_USER_AGENT));
        Assertions.assertEquals(HEADER_VALUE_TEST_USER_AGENT, headers.get(HEADER_NAME_USER_AGENT).get(0));
        }

    @Test
    public void loadWithPresetHeaderTest() throws IOException {
        Map<String, List<String>> headers = new HashMap<String, List<String>>();
        server = new TestResourceServer(
                (cs, r) -> {
                    r.getHeaders().forEach((k, v) -> headers.put(k, v));
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();
        URL url = server.getBaseUrl();
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        Map<String, String> defaultHeaders = new HashMap<>(3);
        defaultHeaders.put(HEADER_NAME_USER_AGENT, HEADER_VALUE_DEFAULT_USER_AGENT);
        defaultHeaders.put(HEADER_NAME_TEST_HEADER, HEADER_VALUE_DEFAULT_TEST_HEADER);
        resourceRetriever.setRequestHeaders(defaultHeaders);
        try {
            resourceRetriever.get(url, new byte[0], null);
        } catch (Exception e) {
            // exception is expected here, but we do not care
        }
        Assertions.assertTrue(headers.containsKey(HEADER_NAME_USER_AGENT));
        Assertions.assertTrue(headers.containsKey(HEADER_NAME_TEST_HEADER));
        Assertions.assertEquals(HEADER_VALUE_DEFAULT_USER_AGENT, headers.get(HEADER_NAME_USER_AGENT).get(0));
        Assertions.assertEquals(HEADER_VALUE_DEFAULT_TEST_HEADER, headers.get(HEADER_NAME_TEST_HEADER).get(0));
    }

    @Test
    public void userAgentTest() {
        Map<String, List<String>> capturedHeaders = new HashMap<String, List<String>>();
        server = new TestResourceServer(
                (cs, r) -> {
                    r.getHeaders().forEach((k, v) -> capturedHeaders.put(k, v));
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();

        URL url = server.getBaseUrl();
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        Map<String, String> headers = Collections.singletonMap(HEADER_NAME_USER_AGENT, HEADER_VALUE_TEST_USER_AGENT);
        resourceRetriever.setRequestHeaders(headers);

        try {
            resourceRetriever.getInputStreamByUrl(url);
        } catch (Exception e) {
            // exception is expected here, but we do not care
        }
        Assertions.assertTrue(headers.containsKey(HEADER_NAME_USER_AGENT));
        Assertions.assertEquals(HEADER_VALUE_TEST_USER_AGENT, capturedHeaders.get(HEADER_NAME_USER_AGENT).get(0));
    }
    // Android-Conversion-Skip-Block-End (DEVSIX-6459 Some different random connect exceptions on Android)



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
