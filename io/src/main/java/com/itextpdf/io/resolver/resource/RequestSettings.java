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
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;

import java.net.URL;
import java.util.Arrays;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import javax.net.ssl.SSLContext;

/**
 * This class is used to configure the request settings
 * used by the {@link DefaultResourceRetriever} class.
 */
public class RequestSettings {
    // 30 seconds for getting a connection to the server
    private int connectTimeout = 30_000;
    // 1 minute for reading data from the server
    private int readTimeout = 30_000;
    private SSLContext sslContext = null;
    private Map<String, String> requestHeaders = new java.util.HashMap<>();
    private Predicate<URL> urlFilter = url -> true;
    private byte[] requestContent;
    // 20 is the default limit of UrlHttpConnection
    private int maxRedirects = 20;
    private long resourceSizeByteLimit = Long.MAX_VALUE;
    // The default redirect filter allows redirects from http to https, but not between other protocols.
    private BiPredicate<URL, URL> redirectFilter = (o, n) ->
            o.getProtocol().equalsIgnoreCase(n.getProtocol())
                    || ("http".equalsIgnoreCase(o.getProtocol()) && "https".equalsIgnoreCase(n.getProtocol())
            );
    private BiFunction<URL, URL, String> redirectMessageFunction = (o, n) ->
            MessageFormatUtil.format(IoExceptionMessageConstant.PROTOCOL_CHANGE_NOT_ALLOWED_REDIRECTION,
                    o.getProtocol(), n.getProtocol());

    /**
     * Creates a new {@link RequestSettings} instance.
     */
    public RequestSettings() {
    }

    /**
     * Creates a new {@link RequestSettings} instance copying all settings from another instance.
     *
     * @param settings the {@link RequestSettings} instance to copy
     */
    public RequestSettings(RequestSettings settings) {
        this.connectTimeout = settings.connectTimeout;
        this.readTimeout = settings.readTimeout;
        this.sslContext = settings.sslContext;
        this.requestHeaders = new java.util.HashMap<>(settings.requestHeaders);
        this.urlFilter = settings.urlFilter;
        if (settings.requestContent != null) {
            this.requestContent = Arrays.copyOf(settings.requestContent, settings.requestContent.length);
        } else {
            this.requestContent = null;
        }
        this.maxRedirects = settings.maxRedirects;
        this.redirectFilter = settings.redirectFilter;
        this.redirectMessageFunction = settings.redirectMessageFunction;
        this.resourceSizeByteLimit = settings.resourceSizeByteLimit;
    }

    /**
     * Gets the connect timeout.
     *
     * @return the connect timeout in milliseconds
     */
    public int getConnectTimeout() {
        return connectTimeout;
    }

    /**
     * Sets the connect timeout. A value of 0 = no timeout.
     *
     * @param connectTimeout the connect timeout in milliseconds
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withConnectTimeout(int connectTimeout) {
        if (connectTimeout < 0) {
            throw new IllegalArgumentException(
                    IoExceptionMessageConstant.CONNECT_TIMEOUT_MUST_BE_GREATER_THAN_OR_EQUAL_TO_0);
        }
        this.connectTimeout = connectTimeout;
        return this;
    }

    /**
     * Gets the readTimeout.
     *
     * @return the read timeout in milliseconds
     */
    public int getReadTimeout() {
        return readTimeout;
    }

    /**
     * Sets the readTimeout. A value of 0 = no timeout.
     *
     * @param readTimeout the read timeout in milliseconds
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withReadTimeout(int readTimeout) {
        if (readTimeout < 0) {
            throw new IllegalArgumentException(
                    IoExceptionMessageConstant.READ_TIMEOUT_MUST_BE_GREATER_THAN_OR_EQUAL_TO_0);
        }
        this.readTimeout = readTimeout;
        return this;
    }

    /**
     * Gets the SSLContext to configure ssl connection.
     *
     * @return the SSLContext to configure ssl connection
     */
    public SSLContext getSslContext() {
        return sslContext;
    }

    /**
     * Sets the TLS configuration used for secure (HTTPS) connections made with these settings.
     *
     * <p>
     * Be careful when using this method, as it will override the default SSL validation.
     * This can lead to security vulnerabilities if not used properly.
     *
     * @param sslContext the TLS configuration to use for secure connections
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withSslContext(SSLContext sslContext) {
        this.sslContext = sslContext;
        return this;
    }

    /**
     * Gets the request headers to use in the request.
     *
     * @return the request headers to use in the request
     */
    public Map<String, String> getRequestHeaders() {
        return requestHeaders;
    }

    /**
     * Sets the request headers to use in the request.
     * This will replace any existing headers.
     *
     * @param requestHeaders the request headers to use in the request
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withRequestHeaders(Map<String, String> requestHeaders) {
        if (requestHeaders == null) {
            this.requestHeaders = new java.util.HashMap<>();
            return this;
        }
        this.requestHeaders = new java.util.HashMap<>(requestHeaders);
        return this;
    }

    /**
     * Adds a request header to the request headers map.
     *
     * @param key   the header key*
     * @param value the header  value
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withRequestHeader(String key, String value) {
        this.requestHeaders.put(key, value);
        return this;
    }

    /**
     * Gets the URL filter predicate.
     * This is used to filter out URLs, for the initial request as well as during redirection.
     *
     * @return the URL filter predicate
     */
    public Predicate<URL> getUrlFilter() {
        return urlFilter;
    }

    /**
     * Sets the URL filter predicate.
     * This is used to filter out URLs, for the initial request as well as during redirections.
     * Passing a null value disables filtering.
     *
     * @param urlFilter the URL filter predicate
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withUrlFilter(Predicate<URL> urlFilter) {
        if (urlFilter == null) {
            this.urlFilter = url -> true;
            return this;
        }
        this.urlFilter = urlFilter;
        return this;
    }

    /**
     * Gets the request content to send to the URL.
     *
     * @return the request content to send to the URL
     */
    public byte[] getRequestContent() {
        return requestContent;
    }

    /**
     * Sets the request content to send to the URL.
     *
     * @param requestContent the request content to send to the URL
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withRequestContent(byte[] requestContent) {
        this.requestContent = requestContent;
        return this;
    }

    /**
     * Gets the maximum number of redirects.
     *
     * @return the maximum number of redirects
     */
    public int getMaxRedirects() {
        return maxRedirects;
    }

    /**
     * Sets the maximum number of redirects.
     * This is the maximum number of redirects that will be followed before giving up.
     * Default value is 20
     *
     * @param redirectIterationLimit the redirect iteration limit
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withRedirectIterationLimit(int redirectIterationLimit) {
        if (redirectIterationLimit < 1) {
            throw new IllegalArgumentException(
                    IoExceptionMessageConstant.THE_MAXIMUM_NUMBER_OF_REDIRECTS_MUST_BE_GREATER_THAN_0);
        }
        this.maxRedirects = redirectIterationLimit;
        return this;
    }

    /**
     * Gets the redirect filter predicate.
     * This is used to filter out redirects, based on the original and new URL.
     *
     * @return the redirect filter predicate
     */
    public BiPredicate<URL, URL> getRedirectFilter() {
        return redirectFilter;
    }

    /**
     * Gets the redirect filter failure message function.
     *
     * @return the redirect filter failure message function
     */
    public BiFunction<URL, URL, String> getRedirectMessageFunction() {
        return redirectMessageFunction;
    }


    /**
     * Sets the redirect filter predicate.
     * This is used to filter out redirects, based on the original and new URL.
     * Default implementation allows redirects from http to https, but not between other protocols.
     * Passing a null value will allow all redirects
     *
     * @param redirectFilter the redirect filter predicate, first parameter is old URL,
     *                      second parameter is new URL.
     * @param redirectMessageFunction the redirect filter failure message function, first parameter is old URL,
     *                                second parameter is new URL.
     *                                This function will be used to generate the exception message.
     *                                Use  {@link com.itextpdf.io.util.UrlUtil#sanitizeUrl(java.net.URL)}
     *                                for logging complete urls, to remove sensitive data.
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withRedirectFilter(BiPredicate<URL, URL> redirectFilter,
            BiFunction<URL, URL, String> redirectMessageFunction) {
        if (redirectFilter == null) {
            this.redirectFilter = (o, n) -> true;
            this.redirectMessageFunction = (o, n) -> "";
            return this;
        }
        this.redirectFilter = redirectFilter;
        if (redirectMessageFunction == null) {
            this.redirectMessageFunction = (o,n) ->
                    MessageFormatUtil.format(
                            IoExceptionMessageConstant.REDIRECT_FILTER_FAILED, o, n);
        } else {
            this.redirectMessageFunction = redirectMessageFunction;
        }
        return this;
    }

    /**
     * Gets the resource size byte limit.
     *
     * @return the resource size byte limit
     */
    public long getResourceSizeByteLimit() {
        return resourceSizeByteLimit;
    }

    /**
     * Sets the resource size byte limit.
     * This limits the number of bytes that can be read from the resource.
     * If the limit is exceeded, an exception will be thrown.
     * The default value is Long.MAX_VALUE, which means no limit.
     *
     * @param resourceSizeByteLimit the resource size byte limit
     *
     * @return the {@link RequestSettings} instance
     */
    public RequestSettings withResourceSizeByteLimit(long resourceSizeByteLimit) {
        this.resourceSizeByteLimit = resourceSizeByteLimit;
        return this;
    }
}
