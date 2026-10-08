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

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

// Android-Conversion-Skip-File
public class TestResourceServer {

    private volatile int port = 8000;

    private final BiConsumer<HttpExchange, Request>[] connectionHandlers;
    private HttpServer server;

    public TestResourceServer(BiConsumer<HttpExchange, Request>... connectionHandlers) {
        this.connectionHandlers = connectionHandlers;
    }

    public static BiConsumer<HttpExchange , Request> createSimpleResponseHandler(){
        return (t, r) -> {
            try {
                String response =
                        "<!DOCTYPE html>\n" +
                        "<html>\n" +
                        "<body>\n" +
                        "basic response\n" +
                        "</body>\n" +
                        "</html>\n";
                t.sendResponseHeaders(200, response.length());
                OutputStream os = t.getResponseBody();
                os.write(response.getBytes(StandardCharsets.UTF_8));
                os.close();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
    }

    public static BiConsumer<HttpExchange, Request> createCustomResponseHandler(int statusCode,
            String body, String ... headers){
        return (t, r) -> {
            try {
                StringBuilder sb = new StringBuilder()
                        .append("<!DOCTYPE html>\n" +
                                "<html>\n" +
                                "<body>\n")
                        .append(body).append('\n')
                        .append(
                                "</body>\n" +
                                        "</html>\n");
                for (int i = 0; i < headers.length; i+=2) {
                    t.getResponseHeaders().put(headers[i], Collections.singletonList(headers[i+1]));
                }
                t.sendResponseHeaders(statusCode, sb.length());
                OutputStream os = t.getResponseBody();
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                os.close();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
    }

    public boolean start() {
        int attempts = 0;
        boolean bound =false;
        while (!bound)
        try {
            attempts++;
            server = HttpServer.create(new InetSocketAddress(port), 0);
            bound = true;
        } catch (BindException e) {
            port++;
            if  (attempts >= 100) {
                throw new RuntimeException(e);
            }
        }catch (IOException e) {
            throw new RuntimeException(e);
        }
        server.createContext("/", new HttpRequestHandler(connectionHandlers));
        server.setExecutor(null); // creates a default executor
        server.start();
        return true;
    }

    public URL getBaseUrl() {
        if (server == null) {
            throw new IllegalStateException("Server not started");
        }
        try {
            return new URL("http://127.0.0.1:" + port + "/");
        } catch (MalformedURLException e) {
            throw new com.itextpdf.io.exceptions.IOException(e);
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(1);
        }
    }

    /**
     * Normalizes a key by converting the first character to uppercase and the rest to lowercase.
     * Throws an IllegalArgumentException if the key contains illegal characters (carriage return or newline
     *
     * this is needed because the HttpServer implementation is converting all headers with the same method
     * @param key header
     * @return normalized header
     */
    public static String normalize(String key) {
        Objects.requireNonNull(key);
        int len = key.length();
        if (len == 0) {
            return key;
        }
        char[] b = key.toCharArray();
        if (b[0] >= 'a' && b[0] <= 'z') {
            b[0] = (char)(b[0] - ('a' - 'A'));
        } else if (b[0] == '\r' || b[0] == '\n')
            throw new IllegalArgumentException("illegal character in key");

        for (int i=1; i<len; i++) {
            if (b[i] >= 'A' && b[i] <= 'Z') {
                b[i] = (char) (b[i] + ('a' - 'A'));
            } else if (b[i] == '\r' || b[i] == '\n')
                throw new IllegalArgumentException("illegal character in key");
        }
        return new String(b);
    }


    private static class HttpRequestHandler implements HttpHandler {

        private int handlerIndex = 0;
        private final BiConsumer<HttpExchange, Request>[] connectionHandlers;

        public HttpRequestHandler(BiConsumer<HttpExchange, Request>... connectionHandlers) {
            this.connectionHandlers = connectionHandlers;
        }
        public void handle(HttpExchange t) throws IOException {
            InputStream is = t.getRequestBody();
            byte[] content = null; // .. read the request body
            try {
                int expectedSize = t.getRequestHeaders().getFirst("Content-Length") != null ?
                        Integer.parseInt(t.getRequestHeaders().getFirst("Content-Length")) : 0;
                content = readBody(is, expectedSize);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            Request request = new Request(t, content);
            connectionHandlers[handlerIndex].accept(t,request);
            handlerIndex = (handlerIndex + 1) % connectionHandlers.length;
        }

        private byte[] readBody(InputStream is, int expectedSize) throws IOException, InterruptedException {
            byte[] result = new byte[expectedSize];
            int i = 0;
            long startTime = System.currentTimeMillis();
            while ( i < expectedSize) {
                if (is.available() > 0) {
                    result[i++] = (byte) is.read();
                } else {
                    if (System.currentTimeMillis() - startTime < 2000) {
                        Thread.sleep(0);
                    } else {
                        System.out.println("Timeout waiting for content");

                        throw new IOException("Timeout waiting for data");

                    }
                }
            }
            return result;
        }
    }

    public static class Request {
        private final Map<String, List<String>> headers;
        private final String method;
        private final byte[] payload;
        private final URI uri;

        public Request(HttpExchange t, byte[] content) {
            this.method = t.getRequestMethod();
            this.uri = t.getRequestURI();
            this.payload = content;
            this.headers = new HashMap<>();
            t.getRequestHeaders().forEach((k,v) -> headers.put(k,v));

        }

        public String getMethod() {
            return method;
        }

        public URI getUti() {
            return uri;
        }

        public Map<String, List<String>> getHeaders() {
            return headers;
        }

        public byte[] getPayload() {
            return payload;
        }
    }
}
