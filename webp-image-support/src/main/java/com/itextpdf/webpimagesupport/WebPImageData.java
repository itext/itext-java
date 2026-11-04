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
package com.itextpdf.webpimagesupport;

import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.io.image.ImageType;
import com.itextpdf.io.image.ImageMemoryLimit;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Transparency;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.util.Iterator;

/**
 * This class is a wrapper around WebP image format.
 */
public class WebPImageData extends ImageData {

    /**
     * Creates an {@link ImageData} instance from WebP image bytes.
     *
     * @param bytes raw bytes to create WebP image data from
     *
     * @deprecated use {@link WebPImageData#WebPImageData(byte[], ImageMemoryLimit)}  instead
     */
    @Deprecated
    public WebPImageData(byte[] bytes) {
        this(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates an {@link ImageData} instance from WebP image bytes using the given limits.
     *
     * @param bytes WebP image bytes
     * @param limits image allocation settings
     */
    public WebPImageData(byte[] bytes, ImageMemoryLimit limits) {
        super(bytes, ImageType.WEBP, limits);
        processImage();
    }

    /**
     * Creates an {@link ImageData} instance from a WebP image URL.
     *
     * @param url URL to create WebP image data from
     *
     * @deprecated use {@link WebPImageData#WebPImageData(URL, ImageMemoryLimit)}  instead
     */
    @Deprecated
    public WebPImageData(URL url) {
        this(url, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates an {@link ImageData} instance from a WebP image URL using the given limits.
     *
     * @param url WebP image URL
     * @param limits image allocation settings
     */
    public WebPImageData(URL url, ImageMemoryLimit limits) {
        super(url, ImageType.WEBP, limits);
        processImage();
    }

    /**
     * Processes the ImageData as a WebP image.
     */
    private void processImage() {
        try {
            if (this.getData() == null) {
                this.loadData();
            }

            BufferedImage bufferedImage;
            try (ImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(this.getData()))) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    throw new com.itextpdf.io.exceptions.IOException(IoExceptionMessageConstant.WEBP_IMAGE_EXCEPTION);
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    getImageMemoryQuota().acquireMemory((long) width * height, 4);
                    bufferedImage = reader.read(0);
                } finally {
                    reader.dispose();
                }
            }
            if (bufferedImage == null) {
                throw new com.itextpdf.io.exceptions.IOException(IoExceptionMessageConstant.WEBP_IMAGE_EXCEPTION);
            }

            boolean hasAlpha = bufferedImage.getColorModel().getTransparency() != Transparency.OPAQUE;
            int width = bufferedImage.getWidth();
            int height = bufferedImage.getHeight();

            getImageMemoryQuota().acquireMemory((long) width * height, 4);
            BufferedImage abgr = new BufferedImage(
                    width,
                    height,
                    BufferedImage.TYPE_4BYTE_ABGR
            );

            Graphics2D g = abgr.createGraphics();
            g.setComposite(AlphaComposite.Src);
            // Whatever image type was there originally, we redraw it as ABGR
            g.drawImage(bufferedImage, 0, 0, null);
            g.dispose();

            byte[] abgrRaster = ((DataBufferByte) abgr.getRaster().getDataBuffer()).getData();
            int rasterSize = abgrRaster.length / 4;
            int rasterSizeRgb = getImageMemoryQuota().acquireMemory((long) rasterSize * 3);
            this.data = new byte[rasterSizeRgb];
            byte[] alpha = null;
            if (hasAlpha) {
                getImageMemoryQuota().acquireMemory(rasterSize);
                alpha = new byte[rasterSize];
            }
            // Out of ABGR raster we create RGB raster and alpha array
            for (int i = 0, j = 0, t = 0; i < abgrRaster.length; i += 4, t++) {
                this.data[j] = abgrRaster[i + 3];
                ++j;
                this.data[j] = abgrRaster[i + 2];
                ++j;
                this.data[j] = abgrRaster[i + 1];
                ++j;
                if (hasAlpha) {
                    alpha[t] = abgrRaster[i];
                }
            }

            this.imageSize = this.data.length;
            this.setHeight(bufferedImage.getHeight());
            this.setWidth(bufferedImage.getWidth());
            this.setBpc(bufferedImage.getColorModel().getComponentSize(0));
            this.setColorEncodingComponentsNumber(3);
            if (hasAlpha) {
                ImageData mask = ImageDataFactory.createRawImage(alpha, getImageMemoryQuota());
                mask.setWidth(bufferedImage.getWidth());
                mask.setHeight(bufferedImage.getHeight());
                mask.setColorEncodingComponentsNumber(1);
                mask.setBpc(8);
                mask.makeMask();
                this.setImageMask(mask);
            }
        } catch (IOException e) {
            throw new com.itextpdf.io.exceptions.IOException(IoExceptionMessageConstant.WEBP_IMAGE_EXCEPTION, e);
        }
    }
}
