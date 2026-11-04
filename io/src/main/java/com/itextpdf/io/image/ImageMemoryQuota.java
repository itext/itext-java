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

import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;

/**
 * Tracks the memory charged while one image is being read.
 */
public final class ImageMemoryQuota {
    private final long maxSize;
    private long used = 0;

    /**
     * Creates an independent quota.
     *
     * @param encodedSize complete encoded source size in bytes
     * @param limits settings containing the absolute ceiling
     */
    public ImageMemoryQuota(long encodedSize, ImageMemoryLimit limits) {
        this(encodedSize, limits, ImageType.NONE);
    }

    /**
     * Creates an independent quota.
     *
     * @param encodedSize complete encoded source size in bytes
     * @param limits settings containing the absolute ceiling
     * @param imageType image type
     */
    public ImageMemoryQuota(long encodedSize, ImageMemoryLimit limits, ImageType imageType) {
        maxSize = limits.usesDefaultScaling()
                ? calculateImageMemoryLimit(encodedSize,
                ImageMemoryLimit.MINIMUM_IMAGE_MEMORY_LIMIT, limits.getMaxAllocationSize(),
                ImageMemoryLimit.getMemoryScaleCoefficient(imageType))
                : limits.getMaxAllocationSize();
        acquireMemory(encodedSize);
    }

    /**
     * Creates an independent quota with default 1 GB limit.
     */
    public ImageMemoryQuota() {
        this(ImageMemoryLimit.DEFAULT.getMaxAllocationSize());
    }

    /**
     * Creates an independent quota with the provided max allocation size.
     *
     * @param maxSize maximum memory in bytes
     */
    public ImageMemoryQuota(long maxSize) {
        this.maxSize = maxSize;
    }

    /**
     * Gets the maximum cumulative memory allowed for the image.
     *
     * @return maximum memory in bytes
     */
    public long getMaxSize() {
        return maxSize;
    }

    /**
     * Gets the memory charged so far.
     *
     * @return charged memory in bytes
     */
    public long getUsedSize() {
        return used;
    }

    /**
     * Acquires memory.
     *
     * @param size bytes to acquire
     *
     * @return the acquired size
     */
    public int acquireMemory(long size) {
        isIntegerExceeded(size);
        allocateMemory(size);
        return (int) size;
    }

    /**
     * Acquires memory for an array of elements.
     *
     * @param count number of elements
     * @param bytesPerElement bytes per element
     *
     * @return count
     */
    public int acquireMemory(long count, long bytesPerElement) {
        isIntegerExceeded(count);
        isIntegerExceeded(bytesPerElement);
        allocateMemory(count * bytesPerElement);
        return (int) count;
    }

    static ImageMemoryQuota forSourceRead(ImageMemoryLimit limits) {
        return new ImageMemoryQuota(limits.getMaxAllocationSize());
    }

    ImageMemoryQuota finishSourceRead(int encodedSize, ImageMemoryLimit limits, ImageType imageType) {
        ImageMemoryQuota result = new ImageMemoryQuota(encodedSize, limits, imageType);
        // - encodedSize because it is already allocated in the constructor above
        result.acquireMemory(getUsedSize() - encodedSize);
        return result;
    }

    private static void isIntegerExceeded(long value) {
        if (value > Integer.MAX_VALUE || value < 0) {
            throw new IOException(IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_INT_CALCULATION);
        }
    }

    private void allocateMemory(long size) {
        if (size > maxSize - used) {
            throw new IOException(IoExceptionMessageConstant.IMAGE_ALLOCATION_EXCEEDS_LIMIT).setMessageParams(maxSize);
        }

        used += size;
    }

    /**
     * Calculates an image quota with a lower floor and an upper limit.
     *
     * @param encodedSize encoded image size in bytes
     * @param minimumLimit minimum image quota in bytes
     * @param absoluteLimit maximum image quota in bytes
     * @param scaleCoefficient a multiplier
     *
     * @return the scaled quota bounded by the minimum and maximum limits
     */
    private static long calculateImageMemoryLimit(long encodedSize, long minimumLimit, long absoluteLimit,
                                                 int scaleCoefficient) {
        long scaledLimit = encodedSize * scaleCoefficient;
        return Math.min(absoluteLimit, Math.max(minimumLimit, scaledLimit));
    }
}
