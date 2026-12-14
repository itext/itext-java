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

import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.resolver.resource.LimitedInputStream;
import com.itextpdf.io.resolver.resource.RequestSettings;

import javax.net.ssl.HttpsURLConnection;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map.Entry;
import java.util.Set;

/**
 * This file is a helper class for internal usage only.
 * Be aware that its API and functionality may be changed in future.
 */
public final class UrlUtil {
    private static final String[] UNSAFE_HEADERS_FOR_REDIRECT = new String[]{
            "Authorization", "Cookie", "Cookie2", "Host", "Proxy-Authorization", "Referer",
            "Origin", "WWW-Authenticate"};
    private static final String[] HEADERS_TO_REMOVE_FOR_REDIRECT_TO_GET = new String[]{
            "Content-Encoding", "Content-Language", "Content-Location", "Content-Type"};
    private static final Set<Integer> REDIRECTION_STATUSSES =
            new HashSet<>(Arrays.asList(301, 302, 303, 307, 308));
    private static final int DEFAULT_CONNECT_TIMEOUT = 300000;
    private static final int DEFAULT_READ_TIMEOUT = 300000;

    private UrlUtil() {
    }

    /**
     * This method makes a valid URL from a given filename.
     * <p>
     * This method makes the conversion of this library from the JAVA 2 platform
     * to a JDK1.1.x-version easier.
     *
     * @param filename a given filename
     *
     * @return a valid URL
     *
     * @throws java.net.MalformedURLException If a protocol handler for the URL could not be found,
     * or if some other error occurred while constructing the URL
     */
    public static URL toURL(String filename) throws MalformedURLException {
        URL url;
        try {
            url = new URL(filename);
        } catch (MalformedURLException e) {
            url = new File(filename).toURI().toURL();
        }
        return url;
    }

    /**
     * This method makes a normalized URI from a given filename.
     *
     * @param filename a given filename
     *
     * @return a valid URI
     */
    public static URI toNormalizedURI(String filename) {
        return toNormalizedURI(new File(filename));
    }

    /**
     * This method makes a normalized URI from a given file.
     *
     * @param file a given filename
     *
     * @return a valid URI
     */
    public static URI toNormalizedURI(File file) {
        return file.toURI().normalize();
    }

    /**
     * Get the entire URI string which is properly encoded.
     *
     * @param uri URI which convert to string
     *
     * @return URI string representation
     */
    public static String toAbsoluteURI(URI uri) {
        return uri.toString();
    }

    /**
     * This method gets uri string from a file.
     *
     * @param filename a given filename
     *
     * @return a uri string
     *
     * @throws MalformedURLException If a protocol handler for the URL could not be found,
     * or if some other error occurred while constructing the URL
     */
    public static String getFileUriString(String filename) throws MalformedURLException {
        return new File(filename).toURI().toURL().toExternalForm();
    }

    /**
     * This method gets normalized uri string from a file.
     *
     * @param filename a given filename
     *
     * @return a normalized uri string
     */
    public static String getNormalizedFileUriString(String filename) {
        return "file://" + UrlUtil.toNormalizedURI(filename).getPath();
    }

    /**
     * Opens an input stream for the given URL.
     *
     * @param url the URL to open
     *
     * @return an input stream of connection related to the last redirected url
     *
     * @throws IOException signals that an I/O exception has occurred
     *
     * @deprecated in favour of {@link #get(URL)}
     */
    @Deprecated
    public static InputStream openStream(URL url) throws IOException {
        return get(url);
    }

    /**
     * Gets the input stream of connection related to last redirected url. You should manually close input stream after
     * calling this method to not hold any open resources.
     *
     * @param initialUrl an initial URL
     *
     * @return an input stream of connection related to the last redirected url
     *
     * @throws IOException signals that an I/O exception has occurred
     *
     * @deprecated in favour of {@link #get(URL, RequestSettings)}
     */
    @Deprecated
    public static InputStream getInputStreamOfFinalConnection(URL initialUrl) throws IOException {
        return get(initialUrl, new RequestSettings()
                .withConnectTimeout(DEFAULT_CONNECT_TIMEOUT)
                .withReadTimeout(DEFAULT_READ_TIMEOUT));
    }

    /**
     * Gets the input stream of connection related to last redirected url. You should manually close input stream after
     * calling this method to not hold any open resources.
     *
     * @param initialUrl an initial URL
     *
     * @return an input stream of connection related to the last redirected url
     *
     * @throws IOException signals that an I/O exception has occurred
     */
    public static InputStream get(URL initialUrl) throws IOException {
        return get(initialUrl, new RequestSettings());
    }

    /**
     * Gets the input stream of connection related to last redirected url. You should manually close input stream after
     * calling this method to not hold any open resources.
     *
     * @param initialUrl an initial URL
     * @param settings the {@link RequestSettings} to use
     *
     * @return an input stream of connection related to the last redirected url
     *
     * @throws IOException signals that an I/O exception has occurred
     */
    public static InputStream get(URL initialUrl, RequestSettings settings) throws IOException {
        final URLConnection finalConnection =
                getFinalConnection(initialUrl, settings);
        if (finalConnection == null) {
            return null;
        }
        return new LimitedInputStream(finalConnection.getInputStream(),
                settings.getResourceSizeByteLimit());

    }

    /**
     * This method removes private sensitive information from the URL, such as username, password and querystring.
     *
     * @param url the URL to sanitize
     *
     * @return the sanitized URL string
     *
     * @throws MalformedURLException If a protocol handler for the URL could not be found,
     * or if some other error occurred while constructing the URL
     */
    public static String sanitizeUrl(URL url) throws MalformedURLException {
        return new URL(url.getProtocol(),
                url.getHost(), url.getPort(), url.getPath()).toString();
    }


    /**
     * Gets the connection related to the last redirected url. You should close connection manually after calling
     * this method, to not hold any open resources.
     *
     * @param initialUrl an initial URL
     * @param settings the {@link RequestSettings} to use
     *
     * @return connection related to the last redirected url
     *
     * @throws IOException signals that an I/O exception has occurred
     */
    static URLConnection getFinalConnection(URL initialUrl, RequestSettings settings) throws IOException {
        RequestSettings updatedSettings = new RequestSettings(settings);
        URL nextUrl = initialUrl;
        URLConnection connection = null;
        int redirectionCount = 0;
        while (nextUrl != null) {
            if (!updatedSettings.getUrlFilter().test(nextUrl)) {
                String urlToLog = sanitizeUrl(nextUrl);
                throw new com.itextpdf.io.exceptions.IOException(
                        IoExceptionMessageConstant.RESOURCE_WITH_GIVEN_URL_WAS_FILTERED_OUT)
                        .setMessageParams(urlToLog);
            }
            connection = nextUrl.openConnection();
            applySettingsToConnection(updatedSettings, connection);
            connection.connect();

            if (connection instanceof HttpURLConnection) {
                int responseCode = ((HttpURLConnection) connection).getResponseCode();
                if (REDIRECTION_STATUSSES.contains(responseCode)) {
                    try {
                        final String location = connection.getHeaderField("Location");
                        if (location == null || location.isEmpty()) {
                            throw new com.itextpdf.io.exceptions.IOException(
                                    IoExceptionMessageConstant.MISSING_REDIRECT_LOCATION)
                                    .setMessageParams(sanitizeUrl(nextUrl));
                        }
                        URL previous = nextUrl;
                        redirectionCount++;
                        nextUrl = nextUrl.toURI().resolve(location).toURL();
                        connection.getInputStream().close();
                        if (redirectionCount > updatedSettings.getMaxRedirects()) {
                            throw new com.itextpdf.io.exceptions.IOException(
                                    IoExceptionMessageConstant.REDIRECT_ITERATION_LIMIT_REACHED)
                                    .setMessageParams(updatedSettings.getMaxRedirects(),
                                            sanitizeUrl(initialUrl));
                        }
                        if (!updatedSettings.getRedirectFilter().test(previous, nextUrl)) {
                            throw new com.itextpdf.io.exceptions.IOException(
                                    updatedSettings.getRedirectMessageFunction().apply(previous, nextUrl));
                        }
                        handleSettingsForRedirection(updatedSettings, previous, nextUrl, responseCode);
                    } catch (URISyntaxException | MalformedURLException e) {
                        throw new com.itextpdf.io.exceptions.IOException(e);
                    }
                } else {
                    if (responseCode / 100 != 2) {
                        throw new com.itextpdf.io.exceptions.IOException(
                                IoExceptionMessageConstant.INVALID_HTTP_RESPONSE)
                                .setMessageParams(responseCode);
                    }
                    nextUrl = null;
                }

            } else {
                nextUrl = null;
            }
        }
        return connection;
    }

    static boolean isSameSite(URL previous, URL nextUrl) {
        // Get hosts - if either is null, they're not the same site
        String previousHost = previous.getHost();
        String nextHost = nextUrl.getHost();
        if (previousHost == null || nextHost == null || !previousHost.equalsIgnoreCase(nextHost)) {
            return false;
        }

        // Get effective ports (handling -1 for default ports)
        int previousPort = previous.getPort();
        int nextPort = nextUrl.getPort();

        // Normalize default ports based on protocol
        if (previousPort == -1) {
            previousPort = previous.getDefaultPort();
        }
        if (nextPort == -1) {
            nextPort = previous.getDefaultPort();
        }

        // Ports must match and protocols must match for same site
        return (previousPort == nextPort && previous.getProtocol().equalsIgnoreCase(nextUrl.getProtocol()));
    }

    private static void handleSettingsForRedirection(RequestSettings settings, URL previous, URL nextUrl,
                                                     int httpStatusCode) {
        if (httpStatusCode < 307) {
            settings.withRequestContent(null);
            removeHeaders(settings, HEADERS_TO_REMOVE_FOR_REDIRECT_TO_GET);
        }
        if (isSameSite(previous, nextUrl)) {
            return;
        }
        removeHeaders(settings, UNSAFE_HEADERS_FOR_REDIRECT);
    }

    private static void removeHeaders(RequestSettings settings, String[] headersToRemoveForRedirectToGet) {
        ArrayList<String> toRemove = new ArrayList<String>();
        for (String header : settings.getRequestHeaders().keySet()) {
            for (String headerToRemove : headersToRemoveForRedirectToGet) {
                if (header.equalsIgnoreCase(headerToRemove)) {
                    toRemove.add(header);
                }
            }
        }
        for (String header : toRemove) {
            settings.getRequestHeaders().remove(header);
        }
    }

    private static void applySettingsToConnection(RequestSettings settings,
                                                  URLConnection connection)
            throws IOException {

        for (Entry<String, String> header : settings.getRequestHeaders().entrySet()) {
            connection.setRequestProperty(header.getKey(), header.getValue());
        }

        connection.setConnectTimeout(settings.getConnectTimeout());
        connection.setReadTimeout(settings.getReadTimeout());

        if (connection instanceof HttpURLConnection) {
            HttpURLConnection httpConnection = ((HttpURLConnection) connection);
            httpConnection.setInstanceFollowRedirects(false);
            if (settings.getSslContext() != null && connection instanceof HttpsURLConnection) {
                ((HttpsURLConnection) connection).setSSLSocketFactory(settings.getSslContext().getSocketFactory());
            }
            if (settings.getRequestContent() != null && settings.getRequestContent().length > 0) {
                connection.setDoOutput(true);
                OutputStream out = connection.getOutputStream();
                DataOutputStream dataOut = new DataOutputStream(new BufferedOutputStream(out));
                dataOut.write(settings.getRequestContent());
                dataOut.flush();
                dataOut.close();
            }
        }
    }
}