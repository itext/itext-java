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
package com.itextpdf.io.image;

import com.itextpdf.commons.logs.LazyLogger;
import com.itextpdf.io.codec.Jbig2SegmentReader;
import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.logs.IoLogMessageConstant;
import com.itextpdf.io.source.IRandomAccessSource;
import com.itextpdf.io.source.RandomAccessFileOrArray;
import com.itextpdf.io.source.RandomAccessSourceFactory;

import java.net.URL;

/**
 * Image data for a selected page of a JBIG2 image.
 */
public class Jbig2ImageData extends ImageData {

    private int page;

    /**
     * Creates JBIG2 image data to be loaded from a URL.
     *
     * @param url source URL, not {@code null}
     * @param page one-based JBIG2 page number
     *
     * @deprecated use {@link #Jbig2ImageData(URL, int, ImageMemoryLimit)} instead
     */
    @Deprecated
    protected Jbig2ImageData(URL url, int page) {
        this(url, page, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates JBIG2 image data to be loaded from a URL.
     *
     * @param url source URL, not {@code null}
     * @param page one-based JBIG2 page number
     * @param limits memory limits for the image
     */
    protected Jbig2ImageData(URL url, int page, ImageMemoryLimit limits) {
        super(url, ImageType.JBIG2, limits);
        this.page = page;
    }

    /**
     * Creates JBIG2 image data from encoded bytes.
     *
     * @param bytes encoded JBIG2 bytes; the array is retained
     * @param page one-based JBIG2 page number
     *
     * @deprecated use {@link #Jbig2ImageData(byte[], int, ImageMemoryLimit)} instead
     */
    @Deprecated
    protected Jbig2ImageData(byte[] bytes, int page) {
        this(bytes, page, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates JBIG2 image data from encoded bytes.
     *
     * @param bytes encoded JBIG2 bytes; the array is retained
     * @param page one-based JBIG2 page number
     * @param limits memory limits for the image
     */
    protected Jbig2ImageData(byte[] bytes, int page, ImageMemoryLimit limits) {
        super(bytes, ImageType.JBIG2, limits);
        this.page = page;
    }

    /**
     * Gets the selected page number.
     *
     * @return one-based JBIG2 page number
     */
    public int getPage() {
        return page;
    }

    /**
     * Gets the number of pages in a JBIG2 image.
     * @param bytes	a byte array containing a JBIG2 image
     * @return the number of pages
     */
    public static int getNumberOfPages(byte[] bytes) {
        IRandomAccessSource ras = new RandomAccessSourceFactory().createSource(bytes);
        return getNumberOfPages(new RandomAccessFileOrArray(ras));
    }

    /**
     * Gets the number of pages in a JBIG2 image.
     *
     * @param raf a {@code RandomAccessFileOrArray} containing a JBIG2 image
     *
     * @return the number of pages
     */
    public static int getNumberOfPages(RandomAccessFileOrArray raf) {
        try {
            Jbig2SegmentReader sr = new Jbig2SegmentReader(raf,
                    new ImageMemoryQuota(raf.length(), ImageMemoryLimit.DEFAULT));
            sr.read();
            return sr.numberOfPages();
        } catch (Exception e) {
            throw new IOException(IoExceptionMessageConstant.JBIG2_IMAGE_EXCEPTION, e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @return {@code false}, because JBIG2 images require a JBIG2Decode filter
     */
    @Override
    public boolean canImageBeInline() {
        LazyLogger logger = new LazyLogger(ImageData.class);
        logger.warn(() -> IoLogMessageConstant.IMAGE_HAS_JBIG2DECODE_FILTER);
        return false;
    }
}
