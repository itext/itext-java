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
 * Image data encoded as raw samples or CCITT-compressed bilevel samples.
 */
public class RawImageData extends ImageData {

    /**
     * Pure two-dimensional encoding (Group 4)
     */
    public static final int CCITTG4 = 0x100;

    /**
     * Pure one-dimensional encoding (Group 3, 1-D)
     */
    public static final int CCITTG3_1D = 0x101;

    /**
     * Mixed one- and two-dimensional encoding (Group 3, 2-D)
     */
    public static final int CCITTG3_2D = 0x102;

    /**
     * A flag indicating whether 1-bits are to be interpreted as black pixels
     * and 0-bits as white pixels,
     */
    public static final int CCITT_BLACKIS1 = 1;

    /**
     * A flag indicating whether the filter expects extra 0-bits before each
     * encoded line so that the line begins on a byte boundary.
     */
    public static final int CCITT_ENCODEDBYTEALIGN = 2;

    /**
     * A flag indicating whether end-of-line bit patterns are required to be
     * present in the encoding.
     */
    public static final int CCITT_ENDOFLINE = 4;

    /**
     * A flag indicating whether the filter expects the encoded data to be
     * terminated by an end-of-block pattern, overriding the Rows parameter. The
     * use of this flag will set the key /EndOfBlock to false.
     */
    public static final int CCITT_ENDOFBLOCK = 8;

    //NOTE in itext5 instead of typeCcitt bpc property was using for both bpc and type CCITT.
    /** CCITT compression type when the image uses CCITT encoding. */
    protected int typeCcitt;


    /**
     * Creates raw image data whose bytes are available from a URL.
     *
     * @param url source URL, not {@code null}
     * @param type declared source image type
     * @deprecated use {@link #RawImageData(URL, ImageType, ImageMemoryLimit)} instead
     */
    @Deprecated
    protected RawImageData(URL url, ImageType type) {
        this(url, type, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates raw image data whose bytes are available from a URL.
     *
     * @param url source URL, not {@code null}
     * @param type declared source image type
     * @param limits memory limits for the image
     */
    protected RawImageData(URL url, ImageType type, ImageMemoryLimit limits) {
        super(url, type, limits);
    }

    /**
     * Creates raw image data from encoded bytes.
     *
     * @param bytes encoded image bytes; the array is retained
     * @param type declared source image type
     * @deprecated use {@link #RawImageData(byte[], ImageType, ImageMemoryLimit)} instead
     */
    @Deprecated
    protected RawImageData(byte[] bytes, ImageType type) {
        this(bytes, type, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates raw image data from encoded bytes.
     *
     * @param bytes encoded image bytes; the array is retained
     * @param type declared source image type
     * @param limits memory limits for the image
     */
    protected RawImageData(byte[] bytes, ImageType type, ImageMemoryLimit limits) {
        super(bytes, type, limits);
    }

    /**
     * Creates raw image data from encoded bytes sharing an existing quota.
     *
     * @param bytes encoded image bytes; the array is retained
     * @param type declared source image type
     * @param quota quota to share with a parent image
     */
    protected RawImageData(byte[] bytes, ImageType type, ImageMemoryQuota quota) {
        super(bytes, type, quota);
    }

    /**
     * {@inheritDoc}
     *
     * @return {@code true}
     */
    @Override
    public boolean isRawImage(){
        return true;
    }

    /**
     * Gets the CCITT compression type.
     *
     * @return CCITT compression type
     */
    public int getTypeCcitt() {
        return typeCcitt;
    }

    /**
     * Sets the CCITT compression type.
     *
     * @param typeCcitt one of the CCITT type constants
     */
    public void setTypeCcitt(int typeCcitt) {
        this.typeCcitt = typeCcitt;
    }
}
