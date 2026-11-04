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

/**
 * Sets the memory limits used while reading an image.
 */
public final class ImageMemoryLimit {
    static final long MINIMUM_IMAGE_MEMORY_LIMIT = 200L * 1024 * 1024;
    private static final long DEFAULT_MAX_ALLOCATION_SIZE = 1024L * 1024 * 1024;
    private static final int SMALL_SCALE_MEMORY_COEFFICIENT = 10;
    private static final int MEDIUM_SCALE_MEMORY_COEFFICIENT = 300;
    private static final int LARGE_SCALE_MEMORY_COEFFICIENT = 6500;
    private final long maxAllocationSize;
    private final boolean useDefaultScaling;

    /**
     * Default Limit.
     */
    public static final ImageMemoryLimit DEFAULT =
            new ImageMemoryLimit(DEFAULT_MAX_ALLOCATION_SIZE, true);

    /**
     * Unlimited image memory.
     */
    public static final ImageMemoryLimit UNLIMITED =
            new ImageMemoryLimit(Long.MAX_VALUE, false);

    /**
     * Creates a new {@link ImageMemoryLimit}.
     *
     * <p>
     * Notice that iText can use more memory to process the image than its original size due to compressed data handling
     * and other processes. High-resolution images might require a higher setting than 1GB which is default top limit.
     * Rapidly expanding formats like WEBP or PNG can also exceed this limit.
     *
     * @param maxAllocationSize maximum size for image's cumulative quota
     */
    public ImageMemoryLimit(long maxAllocationSize) {
        this(maxAllocationSize, false);
    }

    private ImageMemoryLimit(long maxAllocationSize, boolean useDefaultScaling) {
        if (maxAllocationSize <= 0) {
            throw new IllegalArgumentException("Image allocation limit must be positive");
        }
        this.maxAllocationSize = maxAllocationSize;
        this.useDefaultScaling = useDefaultScaling;
    }

    /**
     * Gets maximum size for an image's cumulative memory quota.
     * The effective limit also depends on the encoded source size.
     *
     * @return maximum size in bytes
     */
    public long getMaxAllocationSize() {
        return maxAllocationSize;
    }

    boolean usesDefaultScaling() {
        return useDefaultScaling;
    }

    static int getMemoryScaleCoefficient(ImageType imageType) {
        switch (imageType) {
            case BMP:
            case JPEG:
            case JPEG2000:
            case JBIG2:
            case WMF:
                return SMALL_SCALE_MEMORY_COEFFICIENT;
            case GIF:
            case PNG:
            case TIFF:
                return MEDIUM_SCALE_MEMORY_COEFFICIENT;
            case WEBP:
            default:
                return LARGE_SCALE_MEMORY_COEFFICIENT;
        }
    }
}
