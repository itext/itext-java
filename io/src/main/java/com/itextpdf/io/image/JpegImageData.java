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

import java.net.URL;

/**
 * Image data originating from a JPEG image.
 */
public class JpegImageData extends ImageData {

    /**
     * Creates JPEG image data to be loaded from a URL.
     *
     * @param url source URL, not {@code null}
     *
     * @deprecated use {@link #JpegImageData(URL, ImageMemoryLimit)} instead
     */
    @Deprecated
    protected JpegImageData(URL url) {
        this(url, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates JPEG image data to be loaded from a URL.
     *
     * @param url source URL, not {@code null}
     * @param limits memory limits for the image
     */
    protected JpegImageData(URL url, ImageMemoryLimit limits) {
        super(url, ImageType.JPEG, limits);
    }

    /**
     * Creates JPEG image data from encoded bytes.
     *
     * @param bytes encoded JPEG bytes; the array is retained
     *
     * @deprecated use {@link #JpegImageData(byte[], ImageMemoryLimit)} instead
     */
    @Deprecated
    protected JpegImageData(byte[] bytes) {
        this(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates JPEG image data from encoded bytes.
     *
     * @param bytes encoded JPEG bytes; the array is retained
     * @param limits memory limits for the image
     */
    protected JpegImageData(byte[] bytes, ImageMemoryLimit limits) {
        super(bytes, ImageType.JPEG, limits);
    }
}
