/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2024 Apryse Group NV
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
package com.itextpdf.styledxmlparser.resolver.resource;

import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.test.ExtendedITextTest;
import com.sun.net.httpserver.HttpServer; // Android-Conversion-Skip-Line (HttpServer is not supported on Android)
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.function.Predicate;

@Tag("IntegrationTest")
class DefaultResourceRetrieverTest extends ExtendedITextTest {

    @Test
    // Android-Conversion-Ignore-Test Some different random connect exceptions on Android
    public void retrieveResourceReadTimeoutTest() throws IOException, InterruptedException {
        URL url = new URL("http://127.0.0.1:8080/");
        Thread thread = new TestResource();
        thread.start();

        Thread.sleep(250);
        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        resourceRetriever.setReadTimeout(500);

        Exception e = Assertions.assertThrows(java.net.SocketTimeoutException.class,
                () -> resourceRetriever.getInputStreamByUrl(url)
        );
        Assertions.assertEquals("read timed out", e.getMessage().toLowerCase());
    }

    @Test
    // Android-Conversion-Ignore-Test Some different random connect exceptions on Android
    public void retrieveResourceConnectTimeoutTest() throws IOException {
        URL url = new URL("http://10.255.255.1/");

        DefaultResourceRetriever resourceRetriever = new DefaultResourceRetriever();
        resourceRetriever.setConnectTimeout(500);

        Exception e = Assertions.assertThrows(java.net.SocketTimeoutException.class,
                () -> resourceRetriever.getInputStreamByUrl(url)
        );
        Assertions.assertEquals("connect timed out", e.getMessage().toLowerCase());
    }

    // Android-Conversion-Skip-Block-Start (HttpServer is not supported on Android)
    @Test
    public void redirectToFilteredUrlTest() throws IOException {
        HttpServer server = createRedirectingServer();
        try {
            URL url = new URL("http://127.0.0.1:" + server.getAddress().getPort() + "/start.html");
            DefaultResourceRetriever resourceRetriever = new FilteredResourceRetriever(
                    u -> !u.getFile().endsWith("blocked.html"));

            com.itextpdf.io.exceptions.IOException ex = Assertions.assertThrows(
                    com.itextpdf.io.exceptions.IOException.class,
                    () -> resourceRetriever.getInputStreamByUrl(url));
            Assertions.assertEquals(MessageFormatUtil.format(
                    IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT,
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/blocked.html"), ex.getMessage());
            Assertions.assertThrows(com.itextpdf.io.exceptions.IOException.class,
                    () -> resourceRetriever.getByteArrayByUrl(url));
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void redirectToAllowedUrlTest() throws IOException {
        HttpServer server = createRedirectingServer();
        try {
            URL url = new URL("http://127.0.0.1:" + server.getAddress().getPort() + "/start.html");
            DefaultResourceRetriever resourceRetriever = new FilteredResourceRetriever(u -> true);

            byte[] bytes = resourceRetriever.getByteArrayByUrl(url);
            Assertions.assertEquals("blocked", new String(bytes, StandardCharsets.UTF_8));
        } finally {
            server.stop(0);
        }
    }

    private static HttpServer createRedirectingServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/start.html", exchange -> {
            exchange.getResponseHeaders().add("Location", "/blocked.html");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/blocked.html", exchange -> {
            byte[] body = "blocked".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        return server;
    }
    // Android-Conversion-Skip-Block-End

    private static class FilteredResourceRetriever extends DefaultResourceRetriever {
        private final Predicate<URL> filter;

        FilteredResourceRetriever(Predicate<URL> filter) {
            this.filter = filter;
        }

        @Override
        protected boolean urlFilter(URL url) {
            return filter.test(url);
        }
    }

    private static class TestResource extends Thread {
        @Override
        public void run() {
            try {
                startServer();
            } catch (IOException | InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

        private void startServer() throws IOException, InterruptedException {
            ServerSocket server = new ServerSocket(8080);
            Socket clientSocket = server.accept();
            Thread.sleep(1000);
            PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
            String response = "HTTP/1.1 OK OKrnContent-Type: text/html; charset=UTF-8rnrn" +
                    "<!DOCTYPE html>\n" +
                    "<html>\n" +
                    "<body>\n" +
                    "\n" +
                    "</body>\n" +
                    "</html>\n";
            out.print(response);
            out.flush();
        }
    }
}