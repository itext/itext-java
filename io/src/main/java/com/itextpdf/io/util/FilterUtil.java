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

import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.image.ImageMemoryLimit;
import com.itextpdf.io.image.ImageMemoryQuota;
import com.itextpdf.io.source.MemoryLimitOutputStream;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * This file is a helper class for internal usage only.
 * Be aware that its API and functionality may be changed in the future.
 */
public final class FilterUtil {

    private FilterUtil() {
    }

    /**
     * A helper to FlateDecode.
     *
     * @param input     the input data
     * @param strict <CODE>true</CODE> to read a correct stream. <CODE>false</CODE>
     *               to try to read a corrupted stream
     *
     * @return the decoded data
     *
     * @deprecated use {@link FilterUtil#flateDecode(byte[], boolean, ImageMemoryQuota)} instead
     */
    @Deprecated
    public static byte[] flateDecode(byte[] input, boolean strict) {
        return flateDecode(input, strict, new ImageMemoryQuota(input.length, ImageMemoryLimit.DEFAULT));
    }

    /**
     * Decodes deflate data using the same cumulative quota as the surrounding image decoder.
     *
     * @param input compressed bytes
     * @param strict whether malformed data should be rejected
     * @param quota image scoped quota
     *
     * @return decoded bytes, or {@code null} for malformed data in strict mode
     */
    public static byte[] flateDecode(byte[] input, boolean strict, ImageMemoryQuota quota) {
        ByteArrayInputStream stream = new ByteArrayInputStream(input);
        MemoryLimitOutputStream output = new MemoryLimitOutputStream(quota);
        int bufferSize = strict ? 1024 : 1;
        quota.acquireMemory(bufferSize);
        byte[] b = new byte[bufferSize];
        try (InflaterInputStream zip = new InflaterInputStream(stream)) {
            int n;
            while ((n = zip.read(b)) > 0) {
                output.write(b, 0, n);
            }
            return output.toByteArray();
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            return strict ? null : output.toByteArray();
        }
    }

    /**
     * Decodes a stream that has the FlateDecode filter.
     *
     * @param input the input data
     *
     * @return the decoded data
     *
     * @deprecated use {@link FilterUtil#flateDecode(byte[], boolean, ImageMemoryQuota)} instead
     */
    @Deprecated
    public static byte[] flateDecode(byte[] input) {
        if (input.length == 0) {
            return new byte[0];
        }

        ImageMemoryQuota quota = new ImageMemoryQuota(input.length, ImageMemoryLimit.DEFAULT);
        byte[] b = flateDecode(input, true, quota);
        if (b == null) {
            return flateDecode(input, false, quota);
        }
        return b;
    }

    /**
     * This method provides support for general purpose decompression using the
     * popular ZLIB compression library.
     *
     * @param deflated the input data bytes
     * @param inflated the buffer for the uncompressed data
     */
    public static void inflateData(byte[] deflated, byte[] inflated) {
        Inflater inflater = new Inflater();
        inflater.setInput(deflated);
        try {
            int inflatedBytes = inflater.inflate(inflated);
            if (inflatedBytes != inflated.length || !inflater.finished()) {
                throw new DataFormatException();
            }
        } catch (DataFormatException dfe) {
            throw new IOException(IoExceptionMessageConstant.CANNOT_INFLATE_TIFF_IMAGE);
        } finally {
            inflater.end();
        }
    }

    /**
     * Wraps an input stream in an inflater stream.
     *
     * @param input the compressed input stream
     *
     * @return a stream that decompresses data read from {@code input}
     */
    public static InputStream getInflaterInputStream(InputStream input) {
        return new InflaterInputStream(input, new Inflater());
    }
}
