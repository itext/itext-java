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
import com.itextpdf.io.util.TestResourceServer.Request; // Android-Conversion-Skip-Line (TestResourceServer is not supported on Android)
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
// Android-Conversion-Skip-Line (Security provider is required for working getFinalConnection through SSL on Android)
// Android-Conversion-Replace import java.security.Security;
// Android-Conversion-Replace import org.bouncycastle.jce.provider.BouncyCastleProvider;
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

    private static final String destinationFolder = TestUtil.getOutputPath() + "/io/UrlUtilTest/";

    private TestResourceServer server = null; // Android-Conversion-Skip-Line (TestResourceServer is not supported on Android)

    @BeforeAll
    public static void beforeClass() {
        // Android-Conversion-Skip-Line (Security provider is required for working getFinalConnection through SSL on Android)
        // Android-Conversion-Replace Security.addProvider(new BouncyCastleProvider());
        createDestinationFolder(destinationFolder);
    }

    // Android-Conversion-Skip-Block-Start (DEVSIX-6459 Some different random connect exceptions on Android)
    @AfterEach
    public void afterEach() {
        if (server != null) {
            server.stop();
        }
    }
    // Android-Conversion-Skip-Block-Start (DEVSIX-6459 Some different random connect exceptions on Android)


    @Test
    public void toURLBasicTest() throws IOException {
        URL url = UrlUtil.toURL("c:\\temp\\file.txt");
        Assertions.assertNotNull(url);
        assertRegexMatch("file:/.*?c:.+?temp.+?file.txt", url.toString());
    }

    @Test
    public void toURLInvalidUrlTest() throws IOException {
        URL url = UrlUtil.toURL("\\temp\\file 1.txt");
        Assertions.assertNotNull(url);
        assertRegexMatch("file:/.*?temp.+?file.+.txt", url.toString());
    }

    @Test
    public void toNormalizedURITest() throws IOException {
        URI url = UrlUtil.toNormalizedURI("c:\\temp\\file 1.txt");
        Assertions.assertNotNull(url);
        assertRegexMatch("file:/.*?c:.+?temp.+?file.+.txt", url.toString());
    }

    @Test
    public void getFileUriStringTest() throws MalformedURLException {
        String fileUriString = UrlUtil.getFileUriString("c:\\temp\\file 1.txt");
        Assertions.assertNotNull(fileUriString);
        assertRegexMatch("file:/.*?c:.+?temp.+?file.+.txt", fileUriString);
    }

    @Test
    public void getNormalizedFileUriStringTest() {
        String fileUriString = UrlUtil.getNormalizedFileUriString("c:\\temp\\file 1.txt");
        Assertions.assertNotNull(fileUriString);
        assertRegexMatch("file:/.*?c:.+?temp.+?file.+.txt", fileUriString);
    }


    // Tests, that getFinalConnection will be redirected some times for other urls, and initialUrl will be different
    // from final url.
    @Test
    public void getFinalConnectionWhileRedirectingTest() throws IOException {
        URL initialUrl = new URL("http://itextpdf.com");
        URL expectedURL = new URL("https://itextpdf.com/");
        URLConnection finalConnection = null;

        try {
            RequestSettings settings = new RequestSettings();
            finalConnection = UrlUtil.getFinalConnection(initialUrl, settings);

            Assertions.assertNotNull(finalConnection);
            Assertions.assertNotEquals(initialUrl, finalConnection.getURL());
            Assertions.assertEquals(expectedURL, finalConnection.getURL());
        } finally {
            finalConnection.getInputStream().close();
        }
    }

    // This test checks that when we pass invalid url and trying get stream related to final redirected url,exception
    // would be thrown.
    @Test
    public void getInputStreamOfFinalConnectionThrowExceptionTest() throws IOException {
        URL invalidUrl = new URL("https://itextpdf");
        Assertions.assertThrows(UnknownHostException.class, () -> UrlUtil.get(invalidUrl));
    }

    @Test
    public void getInputStreamOfFinalConnectionSSLTest()
            throws IOException, NoSuchAlgorithmException {
        URL initialUrl = new URL("https://itextpdf.com");
        InputStream streamOfFinalConnectionOfInvalidUrl = UrlUtil.get(initialUrl,
                new RequestSettings().withSslContext(SSLContext.getDefault()));
        Assertions.assertNotNull(streamOfFinalConnectionOfInvalidUrl);
    }

    @Test
    public void nullBaseUriTest() throws IOException {
        String expected = "";
        File tempFile = null;
        Assertions.assertEquals(expected, FileUtil.getParentDirectoryUri(tempFile));
    }

    @Test
    public void toAbsoluteUriTest() throws IOException, URISyntaxException {
        String expected = "http://itextpdf.com/";
        Assertions.assertEquals(expected, UrlUtil.toAbsoluteURI(new URI(expected)));
    }

    @Test
    public void getFromFileUriTest() throws IOException {
        String resPath = "./src/test/resources/com/itextpdf/io/util/textFile.dat";
        InputStream openStream = UrlUtil.get(new File(resPath).toURI().toURL());

        String actual = new String(StreamUtil.inputStreamToArray(openStream), StandardCharsets.UTF_8);
        Assertions.assertEquals("Hello world from text file!", actual);
    }


    // Android-Conversion-Skip-Block-Start (DEVSIX-6459 Some different random connect exceptions on Android)

    // This test checks that when we pass valid url and trying get stream related to final redirected url, it would
    // not be null.
    @Test
    public void getInputStreamOfFinalConnectionTest() throws IOException {
        server = new TestResourceServer(
                TestResourceServer.createSimpleResponseHandler());
        server.start();
        URL initialUrl = new URL(server.getBaseUrl().toString() + "test.html");
        InputStream streamOfFinalConnectionOfInvalidUrl = UrlUtil.get(initialUrl);
        Assertions.assertNotNull(streamOfFinalConnectionOfInvalidUrl);
    }

    @Test
    public void getInputStreamOfFinalConnectionWithTimeoutsTest() throws IOException {
        server = new TestResourceServer(
                TestResourceServer.createSimpleResponseHandler());
        server.start();

        URL initialUrl = new URL(server.getBaseUrl().toString() + "test.html");

        RequestSettings settings = new RequestSettings()
                .withConnectTimeout(5000)
                .withReadTimeout(5000);

        InputStream streamOfFinalConnectionOfInvalidUrl = UrlUtil.get(initialUrl, settings);
        Assertions.assertNotNull(streamOfFinalConnectionOfInvalidUrl);
    }

    @Test
    public void getBaseUriTest() throws IOException {
        String absolutePathRoot = Paths.get("").toAbsolutePath().toUri().toURL().toExternalForm();
        String expected = absolutePathRoot + destinationFolder; // Android-Conversion-Replace String expected = absolutePathRoot + destinationFolder.substring(1);
        File tempFile = FileUtil.createTempFile(destinationFolder);
        Assertions.assertEquals(expected, FileUtil.getParentDirectoryUri(tempFile));
    }

    @Test
    public void openStreamReadTimeoutTest() {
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

        RequestSettings settings = new RequestSettings()
                .withConnectTimeout(500)
                .withReadTimeout(10);
        Exception e = Assertions.assertThrows(java.net.SocketTimeoutException.class,
                () -> UrlUtil.get(url, settings));
        Assertions.assertEquals("read timed out", StringNormalizer.toLowerCase(e.getMessage()));
    }

    @Test
    public void getHttpWithSllContextTest() throws Exception {
        server = new TestResourceServer(
                TestResourceServer.createSimpleResponseHandler());
        server.start();
        URL url = server.getBaseUrl();

        RequestSettings settings = new RequestSettings()
                .withSslContext(SSLContext.getDefault());
        Assertions.assertNotNull(UrlUtil.get(url, settings));
    }

    @Test
    public void openStreamConnectTimeoutTest() throws IOException {
        URL url = new URL("http://10.255.255.1/");

        RequestSettings settings = new RequestSettings()
                .withConnectTimeout(500);

        Exception e = Assertions.assertThrows(java.net.SocketTimeoutException.class,
                () -> UrlUtil.get(url, settings)
        );
        Assertions.assertEquals("connect timed out", StringNormalizer.toLowerCase(e.getMessage()));
    }

    @Test
    public void getWithContentTest() throws IOException {
        ArrayList<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                (cs, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();

        byte[] payload = Integer.valueOf(new Random().nextInt(123456)).toString().getBytes(StandardCharsets.UTF_8);
        RequestSettings settings = new RequestSettings()
                .withRequestContent(payload);
        UrlUtil.get(server.getBaseUrl(), settings);
        Assertions.assertArrayEquals(payload, requests.get(0).getPayload());
    }

    @Test
    public void getWithEmptyContentTest() throws IOException {
        List<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                (cs, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();

        byte[] payload = new byte[0];
        RequestSettings settings = new RequestSettings()
                .withRequestContent(payload);
        UrlUtil.get(server.getBaseUrl(), settings);
        Assertions.assertArrayEquals(payload, requests.get(0).getPayload());
    }

    @Test
    public void getWithNon200ResponseTest() {
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(418,
                        " Request did not meet expections",
                        "Content-Type", "text/html; charset=UTF-8"));
        server.start();

        byte[] payload = new byte[0];
        RequestSettings settings = new RequestSettings()
                .withRequestContent(payload);
        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> UrlUtil.get(server.getBaseUrl(), settings));
        Assertions.assertTrue(ex.getMessage().contains("418"));
    }

    @Test
    public void getWithEmptyContentAndHeadersTest() throws IOException {
        Map<String, List<String>> capturedHeaders = new HashMap<String, List<String>>();
        server = new TestResourceServer(
                (cs, r) -> {
                    r.getHeaders().forEach((k, v) -> capturedHeaders.put(k, v));
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );

        server.start();
        
        byte[] payload = new byte[0];
        HashMap<String, String> headers = new HashMap<>();
        headers.put("Testheader", "TestValue");
        headers.put("Testheader2", "TestValue2");
        RequestSettings settings = new RequestSettings()
                .withRequestContent(payload)
                .withRequestHeaders(headers);
        UrlUtil.get(server.getBaseUrl(), settings);

        Assertions.assertTrue(capturedHeaders.containsKey(headers.keySet().iterator().next()));
        Assertions.assertEquals(headers.get(headers.keySet().iterator().next()),
                capturedHeaders.get(headers.keySet().iterator().next()).get(0));
    }


    @Test
    public void getWithNullHeadersTest() throws IOException {
        Map<String, List<String>> capturedHeaders = new HashMap<String, List<String>>();

         server = new TestResourceServer(
                (cs, r) -> {
                    r.getHeaders().forEach((k, v) -> capturedHeaders.put(k, v));
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );

        server.start();

        RequestSettings settings = new RequestSettings()
                .withRequestHeaders(null);
        UrlUtil.get(server.getBaseUrl(), settings);

        // 4 basic headers are always sent by the UrlHttpConnection, so we expect 4 headers to be captured
        // User-Agant, Accept, Host and Connection
        Assertions.assertEquals(4, capturedHeaders.size());
        Assertions.assertTrue(capturedHeaders.containsKey("User-agent"));
        Assertions.assertTrue(capturedHeaders.containsKey("Accept"));
        Assertions.assertTrue(capturedHeaders.containsKey("Host"));
        Assertions.assertTrue(capturedHeaders.containsKey("Connection"));
    }

    @Test
    public void redirectingFilterGetTest() throws IOException {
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
        RequestSettings settings = new RequestSettings()
                .withUrlFilter(u -> !u.getFile().endsWith("xhtml"));
        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> UrlUtil.get(url, settings));

        AssertUtil.assertLogMessage(IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT,
                ex.getMessage(), new URL(url, "/redirected4.xhtml").toString());
    }

    @Test
    public void redirectingDefaultRedirectFilterFailureTest() {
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
                        "Location", "file:///redirected4.xhtml",
                        "Content-Type", "text/html; charset=UTF-8"),

                TestResourceServer.createSimpleResponseHandler());
        server.start();

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings();
        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class, () -> UrlUtil.get(url, settings));
        AssertUtil.assertLogMessage(IoExceptionMessageConstant.PROTOCOL_CHANGE_NOT_ALLOWED_REDIRECTION,
                ex.getMessage(), "http", "file");
    }

    @Test
    public void redirectingDefaultRedirectFilterSuccessTest() throws IOException {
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
                        "Location", "https://itextpdf.com/",
                        "Content-Type", "text/html; charset=UTF-8"));

        server.start();

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings();
        Assertions.assertNotNull(UrlUtil.get(url, settings));
    }

    @Test
    public void redirectingCustomRedirectFilterSuccessTest() throws IOException {
        String resPath = "./src/test/resources/com/itextpdf/io/util/textFile.dat";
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
                        "Location", new File(resPath).toURI().toURL().toString(),
                        "Content-Type", "text/html; charset=UTF-8"),
                TestResourceServer.createSimpleResponseHandler());
        server.start();

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings()
                .withRedirectFilter((o, n) -> true, (o, n) -> "");
        Assertions.assertEquals("Hello world from text file!",
                new String(StreamUtil.inputStreamToArray(UrlUtil.get(url, settings)), StandardCharsets.UTF_8));
    }

    @Test
    public void redirectingCustomRedirectFilterFailureTest() {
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
        RequestSettings settings = new RequestSettings()
                .withRedirectFilter((o, n) -> n.getFile().endsWith(".html"), (o, n) -> "Not a html file");
        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> UrlUtil.get(url, settings));
        Assertions.assertEquals("Not a html file", ex.getMessage());
    }

    @Test
    public void redirecting301MethodChangeTest() throws IOException {
        List<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 1",
                        "Location", "/redirected1.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                (e, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(e, r);
                });
        server.start();

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings()
                .withRequestContent("Test payload".getBytes(StandardCharsets.UTF_8));
        UrlUtil.get(url, settings);

        Assertions.assertEquals(0,requests.get(0).getPayload().length);
        Assertions.assertEquals("GET", requests.get(0).getMethod());
        Assertions.assertFalse(requests.get(0).getHeaders().containsKey("Content-Length"));
    }

    @Test
    public void redirecting302MethodChangeTest() throws IOException {
        List<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(302,
                        "redirected 1",
                        "Location", "/redirected1.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                (e, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(e, r);
                });
        server.start();

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings()
                .withRequestContent("Test payload".getBytes(StandardCharsets.UTF_8));

        UrlUtil.get(url, settings);

        Assertions.assertEquals(0,requests.get(0).getPayload().length);
        Assertions.assertEquals("GET", requests.get(0).getMethod());
        Assertions.assertFalse(requests.get(0).getHeaders().containsKey("Content-Length"));
    }

    @Test
    public void redirecting307MethodAndHeadersStayTest() throws IOException {
        List<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(307,
                        "redirected 1",
                        "Location", "/redirected1.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                (e, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(e, r);
                });
        server.start();

        List<String> headersToIgnore = Arrays.asList("Origin", "Proxy-Authorization");
        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings()
                .withRequestContent("Test payload".getBytes(StandardCharsets.UTF_8))
                .withRequestHeader("TestHeader", "TestValue")
                .withRequestHeader("Cookie", "TestCookie=123;")
                .withRequestHeader("Cookie2", "TestCookie=456;")
                .withRequestHeader("Authorization", "Basic QWxhZGRpbj")
                // Proxy-Authorization header is stripped by UrlHttpConnection, on some platforms
                .withRequestHeader("Proxy-Authorization", "Basic QWxhZGRpbj")
                .withRequestHeader("Referer", "https://itextpdf.com")
                // origin is stripped by UrlHttpConnection
                .withRequestHeader("Origin", "https://itextpdf.com")
                .withRequestHeader("WWW-Authenticate", "Basic realm=\"Access to the staging site\"")
                .withRequestHeader("Content-Encoding", "gzip")
                .withRequestHeader("Content-Language", "en-US")
                .withRequestHeader("Content-Location", "/redirected1.html")
                .withRequestHeader("Content-Type",  "text/html; charset=UTF-8");
        UrlUtil.get(url, settings);

        Assertions.assertEquals("POST", requests.get(0).getMethod());
        Assertions.assertArrayEquals(settings.getRequestContent(),  requests.get(0).getPayload());
        for (String key : settings.getRequestHeaders().keySet())  {
            if (headersToIgnore.contains(key)) {
                continue;
            }
            String serverKey = TestResourceServer.normalize(key);
            Assertions.assertTrue(requests.get(0).getHeaders().containsKey(serverKey),
                    "Header " + key + " is missing in the redirected request");
            Assertions.assertEquals(settings.getRequestHeaders().get(key),
                    requests.get(0).getHeaders().get(serverKey).get(0),
                    "Header " + key + " value is not preserved in the redirected request: "
                            + settings.getRequestHeaders().get(key) + " != " + requests.get(0).getHeaders()
                            .get(serverKey).get(0));
        }
    }


    @Test
    public void redirecting308MethodAndHeadersStayTest() throws IOException {
        List<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(308,
                        "redirected 1",
                        "Location", "/redirected1.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                (e, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(e, r);
                });
        server.start();
        List<String> headersToIgnore = Arrays.asList("Origin", "Proxy-Authorization");

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings()
                .withRequestContent("Test payload".getBytes(StandardCharsets.UTF_8))
                .withRequestHeader("TestHeader", "TestValue")
                .withRequestHeader("Cookie", "TestCookie=123;")
                .withRequestHeader("Cookie2", "TestCookie=456;")
                .withRequestHeader("Authorization", "Basic QWxhZGRpbj")
                // Proxy-Authorization header is stripped by UrlHttpConnection, on some platforms
                .withRequestHeader("Proxy-Authorization", "Basic QWxhZGRpbj")
                .withRequestHeader("Referer", "https://itextpdf.com")
                // origin is stripped by UtlHttpConnection
                .withRequestHeader("Origin", "https://itextpdf.com")
                .withRequestHeader("WWW-Authenticate", "Basic realm=\"Access to the staging site\"")
                .withRequestHeader("Content-Encoding", "gzip")
                .withRequestHeader("Content-Language", "en-US")
                .withRequestHeader("Content-Location", "/redirected1.html")
                .withRequestHeader("Content-Type",  "text/html; charset=UTF-8");
        UrlUtil.get(url, settings);

        Assertions.assertEquals("POST", requests.get(0).getMethod());
        Assertions.assertArrayEquals(settings.getRequestContent(),  requests.get(0).getPayload());
        for (String key : settings.getRequestHeaders().keySet())  {
            if (headersToIgnore.contains(key)) {
                continue;
            }
            String serverKey = TestResourceServer.normalize(key);
            Assertions.assertTrue(requests.get(0).getHeaders().containsKey(serverKey),
                    "Header " + key + " is missing in the redirected request");
            Assertions.assertEquals(settings.getRequestHeaders().get(key),
                    requests.get(0).getHeaders().get(serverKey).get(0),
                    "Header " + key + " value is not preserved in the redirected request: "
                            + settings.getRequestHeaders().get(key) + " != " + requests.get(0).getHeaders()
                            .get(serverKey).get(0));
        }
    }

    @Test
    public void redirectingSameServerKeepsHeadersTest() throws IOException {
        List<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 1",
                        "Location", "/redirected1.html",
                        "Content-Type", "text/html; charset=UTF-8"),
                (e, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(e, r);
                });
        server.start();
        List<String> headersToIgnore = Arrays.asList("Origin", "Proxy-Authorization");

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings()
                .withRequestHeader("TestHeader", "TestValue")
                .withRequestHeader("Cookie", "TestCookie=123;")
                .withRequestHeader("Cookie2", "TestCookie=456;")
                .withRequestHeader("Authorization", "Basic QWxhZGRpbj")
                // Proxy-Authorization header is stripped by UrlHttpConnection, on some platforms
                .withRequestHeader("Proxy-Authorization", "Basic QWxhZGRpbj")
                .withRequestHeader("Referer", "https://itextpdf.com")
                // origin is stripped by UtlHttpConnection
                .withRequestHeader("Origin", "https://itextpdf.com")
                .withRequestHeader("WWW-Authenticate", "Basic realm=\"Access to the staging site\"");

        UrlUtil.get(url, new RequestSettings(settings));

        for (String key : settings.getRequestHeaders().keySet())  {
            if (headersToIgnore.contains(key)) {
                    continue;
            }
            String serverKey = TestResourceServer.normalize(key);
            Assertions.assertTrue(requests.get(0).getHeaders().containsKey(serverKey),
                    "Header " + key + " is missing in the redirected request");
            Assertions.assertEquals(settings.getRequestHeaders().get(key),
                    requests.get(0).getHeaders().get(serverKey).get(0),
                    "Header " + key + " value is not preserved in the redirected request: "
                            + settings.getRequestHeaders().get(key) + " != " + requests.get(0).getHeaders()
                            .get(serverKey).get(0));
        }
    }

    @Test
    public void redirectingOtherServerHeadersHandlingTest() throws IOException {
        List<String> headerToFilter = new ArrayList<>();
        headerToFilter.add("Authorization");
        headerToFilter.add("Proxy-Authorization");
        headerToFilter.add("Cookie");
        headerToFilter.add("Cookie2");
        headerToFilter.add("WWW-Authenticate");
        headerToFilter.add("Referer");

        RequestSettings settings = new RequestSettings()
                .withRequestHeader("TestHeader", "TestValue")
                .withRequestHeader("Cookie", "TestCookie=123;")
                .withRequestHeader("Cookie2", "TestCookie=456;")
                .withRequestHeader("Authorization", "Basic QWxhZGRpbj")
                .withRequestHeader("Proxy-Authorization", "Basic QWxhZGRpbj")
                .withRequestHeader("Referer", "https://itextpdf.com")
                // origin is stripped by UtlHttpConnection
                //.withRequestHeader("Origin", "https://itextpdf.com")
                .withRequestHeader("WWW-Authenticate", "Basic realm=\"Access to the staging site\"");

        List<Request> requests = new ArrayList<>();

        TestResourceServer otherServer = new TestResourceServer(
                (e, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(e, r);
                });

        try {
            otherServer.start();

            server = new TestResourceServer(
                    TestResourceServer.createCustomResponseHandler(301,
                            "redirected 1",
                            "Location", otherServer.getBaseUrl() + "redirected1.html",
                            "Content-Type", "text/html; charset=UTF-8")
                    );
            server.start();

            URL url = server.getBaseUrl();


                UrlUtil.get(url, new RequestSettings(settings));
            } finally {
                otherServer.stop();
            }

            for (String key : settings.getRequestHeaders().keySet())  {
                if (headerToFilter.contains(key)) {
                    Assertions.assertFalse(requests.get(0).getHeaders().containsKey(TestResourceServer.normalize(key)),
                            "Header " + key + " should not be present in the redirected request");
                    continue;
                }
                String serverKey = TestResourceServer.normalize(key);
                Assertions.assertTrue(requests.get(0).getHeaders().containsKey(serverKey),
                        "Header " + key + " is missing in the redirected request");
                Assertions.assertEquals(settings.getRequestHeaders().get(key),
                        requests.get(0).getHeaders().get(serverKey).get(0),
                        "Header " + key + " value is not preserved in the redirected request: "
                                + settings.getRequestHeaders().get(key) + " != " + requests.get(0).getHeaders()
                                .get(serverKey).get(0));
        }
    }

    @Test
    public void redirectingLimitTest() {
        // infinite redirecting loop
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(301,
                        "redirect",
                        "Location", "/redirected.html",
                        "Content-Type", "text/html; charset=UTF-8"));
        server.start();
        URL url = server.getBaseUrl();
        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> UrlUtil.get(url, new RequestSettings().withRedirectIterationLimit(3)));
        AssertUtil.assertLogMessage(IoExceptionMessageConstant.REDIRECT_ITERATION_LIMIT_REACHED,
                ex.getMessage(), 3, url.toString());
    }

    @Test
    public void redirectingInvalidDestinationTest() {
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(301,
                        "redirect",
                        "Location", "//http:tst:tst/test",
                        "Content-Type", "text/html; charset=UTF-8"),

                TestResourceServer.createSimpleResponseHandler());
        server.start();

        URL url = server.getBaseUrl();
        Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                () -> UrlUtil.get(url));
    }

    @Test
    public void redirectingEmptyDestinationTest() {
        server = new TestResourceServer(TestResourceServer.createCustomResponseHandler(301,
                "redirect",
                "Location", "",
                "Content-Type", "text/html; charset=UTF-8"),

                TestResourceServer.createSimpleResponseHandler());
        server.start();

        URL url = server.getBaseUrl();
        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> UrlUtil.get(url));
        AssertUtil.assertLogMessage(IoExceptionMessageConstant.MISSING_REDIRECT_LOCATION,
                ex.getMessage(), url.toString());
    }

    @Test
    public void redirectingMissingDestinationTest() {
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(301,
                        "redirect",
                        "Content-Type", "text/html; charset=UTF-8"),

                TestResourceServer.createSimpleResponseHandler());
        server.start();
        
        URL url = server.getBaseUrl();
        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class,
                () -> UrlUtil.get(url));
        AssertUtil.assertLogMessage(IoExceptionMessageConstant.MISSING_REDIRECT_LOCATION,
                ex.getMessage(), url.toString());
    }

    @Test
    public void testNon200Response() {
        server = new TestResourceServer(
                TestResourceServer.createCustomResponseHandler(417,
                        " Request did not meet expections",
                        "Content-Type", "text/html; charset=UTF-8"));
        server.start();

        URL url = server.getBaseUrl();
        RequestSettings settings = new RequestSettings()
                .withUrlFilter(u -> !u.getFile().endsWith("xhtml"));
        com.itextpdf.io.exceptions.IOException ex =
                Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                        () -> UrlUtil.get(url, settings));
        Assertions.assertTrue(ex.getMessage().contains("417"));
    }

    @Test
    public void testGetInputStreamOfFinalConnectionWithCustomHeaders() throws IOException {
        Map<String, List<String>> capturedHeaders = new HashMap<String, List<String>>();
        server = new TestResourceServer(
                (cs, r) -> {
                    r.getHeaders().forEach((k, v) -> capturedHeaders.put(k, v));
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();
        URL url = server.getBaseUrl();

        Map<String, String> headers = Collections.singletonMap("If-modified-since", "Mon, 18 Jul 2016 02:36:04 GMT");
        UrlUtil.get(url, new RequestSettings().withRequestHeaders(headers));

        Assertions.assertTrue(capturedHeaders.containsKey(headers.keySet().iterator().next()));
        Assertions.assertEquals(headers.get(headers.keySet().iterator().next()),
                capturedHeaders.get(headers.keySet().iterator().next()).get(0));
    }

    @Test
    public void testGetInputStreamOfFinalConnectionWithCustomPayload() throws IOException {
        List<Request> requests = new ArrayList<>();
        server = new TestResourceServer(
                (cs, r) -> {
                    requests.add(r);
                    TestResourceServer.createSimpleResponseHandler().accept(cs, r);
                }
        );
        server.start();
        URL url = server.getBaseUrl();
        Map<String, String> headers = Collections.singletonMap("If-Modified-Since", "Mon, 18 Jul 2016 02:36:04 GMT");
        byte[] payload = "lump of test data".getBytes(StandardCharsets.UTF_8);
        UrlUtil.get(url, new RequestSettings().withRequestContent(payload)
                .withRequestHeaders(headers).withRequestContent(payload));

        Assertions.assertArrayEquals(payload, requests.get(0).getPayload());
    }

    @Test
    public void testGetInputStreamOfFinalConnectionWithCustomHeadersAndFilter()
            throws IOException {
        server = new TestResourceServer(
                TestResourceServer.createSimpleResponseHandler(),
                TestResourceServer.createCustomResponseHandler(301,
                        "redirected 1",
                        "Location", "/redirected1.asp",
                        "Content-Type", "text/html; charset=UTF-8"));
        server.start();
        RequestSettings settings = new RequestSettings()
                .withUrlFilter(u -> !u.getFile().endsWith("asp"));
        Assertions.assertNotNull(UrlUtil.get(
                server.getBaseUrl(), settings));

        com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                com.itextpdf.io.exceptions.IOException.class, () ->
                        UrlUtil.get(server.getBaseUrl(), settings));
        AssertUtil.assertLogMessage(IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT,
                ex.getMessage(), new URL(server.getBaseUrl(), "/redirected1.asp").toString());
    }

    // Android-Conversion-Skip-Block-End (DEVSIX-6459 Some different random connect exceptions on Android)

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
