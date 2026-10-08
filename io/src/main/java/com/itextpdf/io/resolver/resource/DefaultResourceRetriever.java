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

import com.itextpdf.commons.logs.LazyLogger;
import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.exceptions.ReadingByteLimitException;
import com.itextpdf.io.util.StreamUtil;
import com.itextpdf.io.util.UrlUtil;

import java.util.Map;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

/**
 * Default implementation of the {@link IResourceRetriever} interface, which can set a limit
 * on the size of retrieved resources using input stream with a limit on the number of bytes read.
 */
public class DefaultResourceRetriever implements IAdvancedResourceRetriever {
    private static final int DEFAULT_CONNECT_TIMEOUT = 300_000;
    private static final int DEFAULT_READ_TIMEOUT = 300_000;
    private RequestSettings requestSettings;

    /**
     * Creates a new {@link DefaultResourceRetriever} instance.
     */
    public DefaultResourceRetriever() {
        requestSettings =  new RequestSettings()
                .withConnectTimeout(DEFAULT_CONNECT_TIMEOUT)
                .withReadTimeout(DEFAULT_READ_TIMEOUT)
                .withUrlFilter( u -> urlFilter(u));
    }

    /**
     * Gets the resource size byte limit.
     * <p>
     * The resourceSizeByteLimit is used to create input stream with a limit on the number of bytes read.
     *
     * @return the resource size byte limit
     * @deprecated Use {@link #getRequestSettings()} and then call {@code getResourceSizeByteLimit()} instead.
     */
    @Deprecated
    public long getResourceSizeByteLimit() {
        return requestSettings.getResourceSizeByteLimit();
    }

    /**
     * Sets the resource size byte limit.
     * <p>
     * The resourceSizeByteLimit is used to create input stream with a limit on the number of bytes read.
     *
     * @param resourceSizeByteLimit the resource size byte limit
     * @return the {@link IResourceRetriever} instance
     * @deprecated Use {@link #getRequestSettings()} and then call {@code withResourceSizeByteLimit()} instead.
     */
    @Deprecated
    public IResourceRetriever setResourceSizeByteLimit(long resourceSizeByteLimit) {
        requestSettings.withResourceSizeByteLimit(resourceSizeByteLimit);
        return this;
    }

    /**
     * Gets the connect timeout.
     * <p>
     * The connect timeout is used to create input stream with a limited time to establish connection to resource.
     *
     * @return the connect timeout in milliseconds
     *
     * @deprecated Use {@link #getRequestSettings()} and then call {@code getConnectTimeout()} instead.
     */
    @Deprecated
    public int getConnectTimeout() {
        return requestSettings.getConnectTimeout();
    }

    /**
     * Sets the connect timeout.
     * <p>
     * The connect timeout is used to create input stream with a limited time to establish connection to resource.
     *
     * @param connectTimeout the connect timeout in milliseconds
     * @return the {@link IResourceRetriever} instance
     *
     * @deprecated Use {@link #getRequestSettings()} and then call {@code withConnectTimeout()} instead.
     */
    @Deprecated
    public IResourceRetriever setConnectTimeout(int connectTimeout) {
        requestSettings.withConnectTimeout(connectTimeout);
        return this;
    }

    /**
     * Gets the request headers to use in the request.
     *
     * @return the request headers to use in the request
     *
     * @deprecated Use {@link #getRequestSettings()} and then call {@code getRequestHeaders()} instead.
     */
    @Deprecated
    public Map<String, String> getRequestHeaders() {
        return requestSettings.getRequestHeaders();
    }

    /**
     * Sets the request headers to use in the request.
     *
     * @param headers the request headers to use in the request
     *
     * @deprecated Use {@link #getRequestSettings()} and then call {@code withRequestHeaders()}
     *  or {@code withRequestHeader()} instead.
     */
    @Deprecated
    public void setRequestHeaders(Map<String, String> headers) {
        requestSettings.withRequestHeaders(headers);
    }

    /**
     * Gets the read timeout.
     * <p>
     * The read timeout is used to create input stream with a limited time to receive data from resource.
     *
     * @return the read timeout in milliseconds
     *
     * @deprecated Use {@link #getRequestSettings()} and then call {@code getReadTimeout()} instead.
     */
    @Deprecated
    public int getReadTimeout() {
        return requestSettings.getReadTimeout();
    }

    /**
     * Sets the read timeout.
     * <p>
     * The read timeout is used to create input stream with a limited time to receive data from resource.
     *
     * @param readTimeout the read timeout in milliseconds
     *
     * @return the {@link IResourceRetriever} instance
     *
     * @deprecated Use {@link #getRequestSettings()} and then call {@code withReadTimeout()} instead.
     */
    @Deprecated
    public IResourceRetriever setReadTimeout(int readTimeout) {
        requestSettings.withReadTimeout(readTimeout);
        return this;
    }

    /**
     * Gets the {@link RequestSettings} settings to be used in calls.
     *
     * @return the {@link RequestSettings} settings
     */
    public RequestSettings getRequestSettings() {
        return requestSettings;
    }

    /**
     * Sets the {@link RequestSettings} settings to be used in calls.
     * Replaces the current settings with the provided ones.
     *
     * @param requestSettings the {@link RequestSettings} settings
     */
    public void setRequestSettings(RequestSettings requestSettings) {
        final java.util.function.Predicate<URL> requestedUrlFilter = requestSettings.getUrlFilter();
        this.requestSettings = new RequestSettings(requestSettings)
                .withUrlFilter(u -> urlFilter(u) && requestedUrlFilter.test(u));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public InputStream getInputStreamByUrl(URL url) throws IOException {
        return UrlUtil.get(url, requestSettings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public byte[] getByteArrayByUrl(URL url) throws IOException {
        try (InputStream stream = getInputStreamByUrl(url)) {
            if (stream != null) {
                return StreamUtil.inputStreamToArray(stream);
            }
            return null;
        } catch (ReadingByteLimitException ex) {
            throw new IOException(MessageFormatUtil.format(
                    IoExceptionMessageConstant.UNABLE_TO_RETRIEVE_RESOURCE_WITH_GIVEN_RESOURCE_SIZE_BYTE_LIMIT,
                    url, requestSettings.getResourceSizeByteLimit()), ex);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public InputStream get(URL url, byte[] request, Map<String, String> headers) throws IOException {
        RequestSettings finalRequestSettings = new RequestSettings(requestSettings)
                .withRequestContent(request);
        if (headers != null) {
            finalRequestSettings.getRequestHeaders().putAll(headers);
        }
        return UrlUtil.get(url, finalRequestSettings);
    }

    /**
     * Method for filtering resources by URL.
     * <p>
     * The default implementation allows for all URLs. Override this method if want to set filtering.
     *
     * @param url the source URL
     * @return true if the resource can be retrieved and false otherwise
     */
    protected boolean urlFilter(URL url) {
        return true;
    }
}
