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

import com.itextpdf.io.codec.CCITTG4Encoder;
import com.itextpdf.io.codec.TIFFFaxDecoder;
import com.itextpdf.io.exceptions.IOException;
import com.itextpdf.io.exceptions.IoExceptionMessageConstant;
import com.itextpdf.io.util.UrlUtil;

import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Creates {@link ImageData} instances from encoded image sources.
 *
 * <p>
 * Use the overloads that accept {@link ImageMemoryLimit} to set an image memory limit.
 */
public final class ImageDataFactory {
    private static AbstractWebPLoader webpLoader = null;
    private static final String WEBP_PACKAGE = "com.itextpdf.webpimagesupport.";
    private static final String WEBP_APPLIER = "WebPLoader";
    private static final String WEBP_APPLIER_INITIALIZE = "registerForIo";

    private ImageDataFactory() {
    }

    static {
        // Android-Conversion-Skip-Block-Start
        try {
            Class<?> type = getWebPClass(WEBP_PACKAGE + WEBP_APPLIER);
            if (type != null) {
                Method method = type.getMethod(WEBP_APPLIER_INITIALIZE, new Class[] {});
                if (method != null) {
                    method.setAccessible(true);
                    method.invoke(null, new Object[] {});
                }
            }
        } catch (Exception ignored) {
            // do nothing
        }
        // Android-Conversion-Skip-Block-End
        if (webpLoader == null) {
            webpLoader = new NoWebPLoader();
        }
    }

    /**
     * Sets the WebP loader used by this factory.
     *
     * @param newInstance WebP loader
     */
    public static void setWebPLoaderInstance(AbstractWebPLoader newInstance) {
        webpLoader = newInstance;
    }


    /**
     * Create an ImageData instance representing the image from the image bytes.
     *
     * @param bytes byte representation of the image.
     * @param recoverImage whether to recover from a image error (for TIFF-images)
     *
     * @return The created ImageData object.
     */
    public static ImageData create(byte[] bytes, boolean recoverImage) {
        return create(bytes, recoverImage, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads an encoded image using allocation limits.
     *
     * @param bytes encoded image bytes
     * @param limits allocation limit
     *
     * @return decoded or embeddable image data
     */
    public static ImageData create(byte[] bytes, ImageMemoryLimit limits) {
        return create(bytes, false, limits);
    }

    /**
     * Reads an encoded image using allocation limits.
     *
     * @param bytes encoded image bytes
     * @param recoverImage whether to recover TIFF decoding errors
     * @param limits allocation limit
     *
     * @return decoded or embeddable image data
     */
    public static ImageData create(byte[] bytes, boolean recoverImage, ImageMemoryLimit limits) {
        return createImageInstance(bytes, recoverImage, limits);
    }

    /**
     * Create an ImageData instance representing the image from the image bytes.
     *
     * @param bytes byte representation of the image.
     *
     * @return The created ImageData object.
     */
    public static ImageData create(byte[] bytes) {
        return create(bytes, false);
    }

    /**
     * Create an ImageData instance representing the image from the file located at the specified url.
     *
     * @param url location of the image
     * @param recoverImage whether to recover from a image error (for TIFF-images)
     *
     * @return The created ImageData object.
     */
    public static ImageData create(URL url, boolean recoverImage) {
        return create(url, recoverImage, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads an image URL using allocation limits.
     *
     * @param url source URL
     * @param limits allocation limit
     *
     * @return decoded or embeddable image data
     */
    public static ImageData create(URL url, ImageMemoryLimit limits) {
        return create(url, false, limits);
    }

    /**
     * Reads an image URL using allocation limits.
     *
     * @param url source URL
     * @param recoverImage whether to recover TIFF decoding errors
     * @param limits allocation limit
     *
     * @return decoded or embeddable image data
     */
    public static ImageData create(URL url, boolean recoverImage, ImageMemoryLimit limits) {
        return createImageInstance(url, recoverImage, limits);
    }

    /**
     * Create an ImageData instance representing the image from the file located at the specified url.
     *
     * @param url location of the image
     *
     * @return The created ImageData object.
     */
    public static ImageData create(URL url) {
        return create(url, false);
    }

    /**
     * Create an ImageData instance representing the image from the specified file.
     *
     * @param filename filename of the file containing the image
     * @param recoverImage whether to recover from a image error (for TIFF-images)
     *
     * @return The created ImageData object.
     * @throws MalformedURLException if an error occurred generating the URL.
     */
    public static ImageData create(String filename, boolean recoverImage) throws MalformedURLException {
        return create(UrlUtil.toURL(filename), recoverImage);
    }

    /**
     * Create an ImageData instance representing the image from the specified file.
     * @param filename filename of the file containing the image
     *
     * @return The created ImageData object.
     * @throws MalformedURLException if an error occurred generating the URL.
     */
    public static ImageData create(String filename) throws MalformedURLException {
        return create(filename, false);
    }

    /**
     * Reads an image file using allocation limits.
     *
     * @param filename source filename
     * @param limits allocation limit
     *
     * @return decoded or embeddable image data
     *
     * @throws MalformedURLException if an error occurred generating the URL.
     */
    public static ImageData create(String filename, ImageMemoryLimit limits) throws MalformedURLException {
        return create(filename, false, limits);
    }

    /**
     * Reads an image file using per-operation allocation limits.
     *
     * @param filename source filename
     * @param recoverImage whether to recover TIFF decoding errors
     * @param limits allocation limit
     *
     * @return decoded or embeddable image data
     *
     * @throws MalformedURLException if an error occurred generating the URL.
     */
    public static ImageData create(String filename, boolean recoverImage, ImageMemoryLimit limits)
            throws MalformedURLException {
        return create(UrlUtil.toURL(filename), recoverImage, limits);
    }

    /**
     * Create an ImageData instance from the passed parameters.
     *
     * @param width width of the image in pixels
     * @param height height of the image in pixels
     * @param reverseBits whether to reverse the bits stored in data (TIFF images).
     * @param typeCCITT Type of CCITT encoding
     * @param parameters colour space parameters
     * @param data array containing raw image data
     * @param transparency array containing transparency information
     *
     * @return created ImageData object.
     */
    public static ImageData create(int width, int height, boolean reverseBits,
                                   int typeCCITT, int parameters, byte[] data,
                                   int[] transparency) {
        if (transparency != null && transparency.length != 2)
            throw new IOException(IoExceptionMessageConstant.TRANSPARENCY_LENGTH_MUST_BE_EQUAL_TO_2_WITH_CCITT_IMAGES);
        if (typeCCITT != RawImageData.CCITTG4 && typeCCITT != RawImageData.CCITTG3_1D && typeCCITT != RawImageData.CCITTG3_2D)
            throw new IOException(IoExceptionMessageConstant.CCITT_COMPRESSION_TYPE_MUST_BE_CCITTG4_CCITTG3_1D_OR_CCITTG3_2D);
        if (reverseBits)
            TIFFFaxDecoder.reverseBits(data);
        RawImageData image = new RawImageData(data, ImageType.RAW, ImageMemoryLimit.DEFAULT);
        image.setTypeCcitt(typeCCITT);
        image.height = height;
        image.width = width;
        image.colorEncodingComponentsNumber = parameters;
        image.transparency = transparency;
        return image;
    }

    /**
     * Create an ImageData instance from the passed parameters.
     *
     * @param width width of the image in pixels
     * @param height height of the image in pixels
     * @param components colour space components
     * @param bpc bits per colour.
     * @param data array containing raw image data
     * @param transparency array containing transparency information
     *
     * @return created ImageData object.
     */
    public static ImageData create(int width, int height, int components,
                                   int bpc, byte[] data, int[] transparency) {
        if (transparency != null && transparency.length != components * 2)
            throw new IOException(IoExceptionMessageConstant.TRANSPARENCY_LENGTH_MUST_BE_EQUAL_TO_2_WITH_CCITT_IMAGES);
        if (components == 1 && bpc == 1) {
            byte[] g4 = CCITTG4Encoder.compress(data, width, height);
            return ImageDataFactory.create(width, height, false, RawImageData.CCITTG4, RawImageData.CCITT_BLACKIS1, g4, transparency);
        }
        RawImageData image = new RawImageData(data, ImageType.RAW, ImageMemoryLimit.DEFAULT);
        image.height = height;
        image.width = width;
        if (components != 1 && components != 3 && components != 4)
            throw new IOException(IoExceptionMessageConstant.COMPONENTS_MUST_BE_1_3_OR_4);
        if (bpc != 1 && bpc != 2 && bpc != 4 && bpc != 8)
            throw new IOException(IoExceptionMessageConstant.BITS_PER_COMPONENT_MUST_BE_1_2_4_OR_8);
        image.colorEncodingComponentsNumber = components;
        image.bpc = bpc;
        image.data = data;
        image.transparency = transparency;
        return image;
    }

    // Android-Conversion-Skip-Block-Start (java.awt library isn't available on Android)
    /**
     * Gets an instance of an Image from a java.awt.Image.
     *
     * @param image the java.awt.Image to convert
     * @param color if different from <CODE>null</CODE> the transparency pixels are replaced by this color
     * @return RawImage
     * @throws java.io.IOException if an I/O error occurs.
     */
    public static ImageData create(java.awt.Image image, java.awt.Color color) throws java.io.IOException {
        return ImageDataFactory.create(image, color, false);
    }

    /**
     * Gets an instance of an Image from a java.awt.Image.
     *
     * @param image   the <CODE>java.awt.Image</CODE> to convert
     * @param color   if different from <CODE>null</CODE> the transparency pixels are replaced by this color
     * @param forceBW if <CODE>true</CODE> the image is treated as black and white
     *
     * @return RawImage
     * @throws java.io.IOException if an I/O error occurs.
     */
    public static ImageData create(java.awt.Image image, java.awt.Color color, boolean forceBW) throws java.io.IOException {
        return AwtImageDataFactory.create(image, color, forceBW);
    }
    // Android-Conversion-Skip-Block-End

    /**
     * Gets a bitmap ImageData instance from the specified URL.
     *
     * @param url location of the image
     * @param noHeader whether the image contains a header
     *
     * @return created ImageData
     */
    public static ImageData createBmp(URL url, boolean noHeader) {
        return createBmp(url, noHeader, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads BMP data with explicit allocation limits.
     *
     * @param url source URL
     * @param noHeader whether the file header is absent
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createBmp(URL url, boolean noHeader, ImageMemoryLimit limits) {
        validateImageType(url, ImageType.BMP);
        final ImageData image = new BmpImageData(url, noHeader, limits);
        BmpImageHelper.processImage(image);
        return image;
    }

    /**
     * Gets a bitmap ImageData instance from the provided bytes.
     *
     * @param bytes array containing the raw image data
     * @param noHeader Whether the image contains a header.
     *
     * @return created ImageData
     */
    public static ImageData createBmp(byte[] bytes, boolean noHeader) {
        return createBmp(bytes, noHeader, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads BMP bytes with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param noHeader whether the file header is absent
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createBmp(byte[] bytes, boolean noHeader, ImageMemoryLimit limits) {
        if (noHeader || ImageTypeDetector.detectImageType(bytes) == ImageType.BMP) {
            ImageData image = new BmpImageData(bytes, noHeader, limits);
            BmpImageHelper.processImage(image);
            return image;
        }
        throw new IllegalArgumentException("BMP image expected.");
    }

    /**
     * Return a GifImage object. This object cannot be added to a document
     *
     * @param bytes array containing the raw image data
     *
     * @return GifImageData instance.
     */
    public static GifImageData createGif(byte[] bytes) {
        return createGif(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads all GIF frames with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param limits allocation limit
     *
     * @return GIF data
     */
    public static GifImageData createGif(byte[] bytes, ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.GIF);
        GifImageData image = new GifImageData(bytes, limits);
        GifImageHelper.processImage(image);
        return image;
    }

    /**
     * Returns a specified frame of the gif image.
     *
     * @param url   url of gif image
     * @param frame number of frame to be returned, 1-based
     *
     * @return GifImageData instance.
     */
    public static ImageData createGifFrame(URL url, int frame) {
        return createGifFrames(url, new int[] {frame}).get(0);
    }

    /**
     * Reads a GIF frame with explicit allocation limits.
     *
     * @param url input URL
     * @param frame one-based frame number
     * @param limits allocation limit
     *
     * @return frame image
     */
    public static ImageData createGifFrame(URL url, int frame, ImageMemoryLimit limits) {
        return createGifFrames(url, new int[] {frame}, limits).get(0);
    }

    /**
     * Returns a specified frame of the gif image.
     *
     * @param bytes byte array of gif image
     * @param frame number of frame to be returned, 1-based
     *
     * @return GifImageData instance
     */
    public static ImageData createGifFrame(byte[] bytes, int frame) {
        return createGifFrames(bytes, new int[] {frame}).get(0);
    }

    /**
     * Reads a GIF frame with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param frame one-based frame number
     * @param limits allocation limit
     *
     * @return frame image
     */
    public static ImageData createGifFrame(byte[] bytes, int frame, ImageMemoryLimit limits) {
        return createGifFrames(bytes, new int[] {frame}, limits).get(0);
    }

    /**
     * Returns <CODE>List</CODE> of gif image frames.
     *
     * @param bytes        byte array of gif image
     * @param frameNumbers array of frame numbers of gif image, 1-based
     * @return all frames of gif image
     */
    public static List<ImageData> createGifFrames(byte[] bytes, int[] frameNumbers) {
        return createGifFrames(bytes, frameNumbers, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads selected GIF frames with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param frameNumbers one-based frame numbers
     * @param limits allocation limit
     *
     * @return selected frames
     */
    public static List<ImageData> createGifFrames(byte[] bytes, int[] frameNumbers, ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.GIF);
        GifImageData image = new GifImageData(bytes, limits);
        return processGifImageAndExtractFrames(frameNumbers, image);
    }

    /**
     * Returns <CODE>List</CODE> of gif image frames.
     *
     * @param url          url of gif image
     * @param frameNumbers array of frame numbers of gif image, 1-based
     *
     * @return all frames of gif image
     */
    public static List<ImageData> createGifFrames(URL url, int[] frameNumbers) {
        return createGifFrames(url, frameNumbers, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads selected GIF frames with explicit allocation limits.
     *
     * @param url input URL
     * @param frameNumbers one-based frame numbers
     * @param limits allocation limit
     *
     * @return selected frames
     */
    public static List<ImageData> createGifFrames(URL url, int[] frameNumbers, ImageMemoryLimit limits) {
        validateImageType(url, ImageType.GIF);
        GifImageData image = new GifImageData(url, limits);
        return processGifImageAndExtractFrames(frameNumbers, image);
    }

    /**
     * Returns <CODE>List</CODE> of gif image frames.
     *
     * @param bytes byte array of gif image
     *
     * @return all frames of gif image
     */
    public static List<ImageData> createGifFrames(byte[] bytes) {
        return createGifFrames(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads all GIF frames with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param limits allocation limit
     *
     * @return decoded frames
     */
    public static List<ImageData> createGifFrames(byte[] bytes, ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.GIF);
        GifImageData image = new GifImageData(bytes, limits);
        GifImageHelper.processImage(image);
        return image.getFrames();
    }

    /**
     * Returns <CODE>List</CODE> of gif image frames.
     *
     * @param url url of gif image
     *
     * @return all frames of gif image
     */
    public static List<ImageData> createGifFrames(URL url) {
        return createGifFrames(url, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads all GIF frames with explicit allocation limits.
     *
     * @param url input URL
     * @param limits allocation limit
     *
     * @return decoded frames
     */
    public static List<ImageData> createGifFrames(URL url, ImageMemoryLimit limits) {
        validateImageType(url, ImageType.GIF);
        GifImageData image = new GifImageData(url, limits);
        GifImageHelper.processImage(image);
        return image.getFrames();
    }

    /**
     * Creates image data for a page in a JBIG2 image from a URL.
     *
     * @param url  URL of the JBIG2 image
     * @param page page number
     *
     * @return processed image data for the requested page
     */
    public static ImageData createJbig2(URL url, int page) {
        return createJbig2(url, page, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads a JBIG2 page with explicit allocation limits.
     *
     * @param url input URL
     * @param page one-based page number
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createJbig2(URL url, int page, ImageMemoryLimit limits) {
        if (page < 1)
            throw new IllegalArgumentException("The page number must be greater than 0");
        validateImageType(url, ImageType.JBIG2);
        ImageData image = new Jbig2ImageData(url, page, limits);
        Jbig2ImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates image data for a page in a JBIG2 image from encoded bytes.
     *
     * @param bytes encoded JBIG2 bytes
     * @param page  one-based page number
     *
     * @return processed image data for the requested page
     */
    public static ImageData createJbig2(byte[] bytes, int page) {
        return createJbig2(bytes, page, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads a JBIG2 page with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param page one-based page number
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createJbig2(byte[] bytes, int page, ImageMemoryLimit limits) {
        if (page < 1)
            throw new IllegalArgumentException("The page number must be greater than 0");
        validateImageType(bytes, ImageType.JBIG2);
        ImageData image = new Jbig2ImageData(bytes, page, limits);
        Jbig2ImageHelper.processImage(image);
        return image;

    }

    /**
     * Create an {@link ImageData} instance from a JPEG image URL.
     *
     * @param url URL to create JPEG image data from
     *
     * @return the created JPEG image
     */
    public static ImageData createJpeg(URL url) {
        return createJpeg(url, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads JPEG data with explicit allocation limits.
     *
     * @param url input URL
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createJpeg(URL url, ImageMemoryLimit limits) {
        validateImageType(url, ImageType.JPEG);
        ImageData image = new JpegImageData(url, limits);
        JpegImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates an {@link ImageData} instance from a JPEG image raw bytes.
     *
     * @param bytes raw bytes to create JPEG image data from
     *
     * @return the created JPEG image
     */
    public static ImageData createJpeg(byte[] bytes) {
        return createJpeg(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads JPEG data with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createJpeg(byte[] bytes, ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.JPEG);
        ImageData image = new JpegImageData(bytes, limits);
        JpegImageHelper.processImage(image);
        return image;

    }

    /**
     * Creates an {@link ImageData} instance from a JPEG2000 image URL.
     *
     * @param url URL to create JPEG2000 image data from
     *
     * @return the created JPEG2000 image
     */
    public static ImageData createJpeg2000(URL url) {
        return createJpeg2000(url, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads JPEG 2000 data with explicit allocation limits.
     *
     * @param url input URL
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createJpeg2000(URL url, ImageMemoryLimit limits) {
        validateImageType(url, ImageType.JPEG2000);
        ImageData image = new Jpeg2000ImageData(url, limits);
        Jpeg2000ImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates an {@link ImageData} instance from a JPEG2000 image raw bytes.
     *
     * @param bytes raw bytes to create JPEG2000 image data from
     *
     * @return the created JPEG2000 image
     */
    public static ImageData createJpeg2000(byte[] bytes) {
        return createJpeg2000(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads JPEG 2000 data with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createJpeg2000(byte[] bytes, ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.JPEG2000);
        ImageData image = new Jpeg2000ImageData(bytes, limits);
        Jpeg2000ImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates an {@link ImageData} instance from a PNG image URL.
     *
     * @param url URL to create PNG image data from
     *
     * @return the created PNG image
     */
    public static ImageData createPng(URL url) {
        return createPng(url, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads PNG data with explicit allocation limits.
     *
     * @param url input URL
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createPng(URL url, ImageMemoryLimit limits) {
        validateImageType(url, ImageType.PNG);
        ImageData image = new PngImageData(url, limits);
        PngImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates an {@link ImageData} instance from a PNG image raw bytes.
     *
     * @param bytes raw bytes to create PNG image data from
     *
     * @return the created PNG image
     */
    public static ImageData createPng(byte[] bytes) {
        return createPng(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads PNG data with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createPng(byte[] bytes, ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.PNG);
        ImageData image = new PngImageData(bytes, limits);
        PngImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates image data for a TIFF page from a URL.
     *
     * @param url                   URL of the TIFF image
     * @param recoverFromImageError whether to recover from malformed image data
     * @param page                  page number
     * @param direct                whether to preserve directly embeddable TIFF data
     *
     * @return processed image data for the requested page
     */
    public static ImageData createTiff(URL url, boolean recoverFromImageError, int page, boolean direct) {
        return createTiff(url, recoverFromImageError, page, direct, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads a TIFF page with explicit allocation limits.
     *
     * @param url input URL
     * @param recoverFromImageError whether to recover decoding errors
     * @param page one-based page number
     * @param direct whether to retain directly embeddable data
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createTiff(URL url, boolean recoverFromImageError, int page, boolean direct,
            ImageMemoryLimit limits) {
        validateImageType(url, ImageType.TIFF);
        ImageData image = new TiffImageData(url, recoverFromImageError, page, direct, limits);
        TiffImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates image data for a TIFF page from encoded bytes.
     *
     * @param bytes                 encoded TIFF bytes
     * @param recoverFromImageError whether to recover from malformed image data
     * @param page                  one-based page number
     * @param direct                whether to preserve directly embeddable TIFF data
     *
     * @return processed image data for the requested page
     */
    public static ImageData createTiff(byte[] bytes, boolean recoverFromImageError, int page, boolean direct) {
        return createTiff(bytes, recoverFromImageError, page, direct, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads a TIFF page with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param recoverFromImageError whether to recover decoding errors
     * @param page one-based page number
     * @param direct whether to retain directly embeddable data
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createTiff(byte[] bytes, boolean recoverFromImageError, int page, boolean direct,
            ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.TIFF);
        ImageData image = new TiffImageData(bytes, recoverFromImageError, page, direct, limits);
        TiffImageHelper.processImage(image);
        return image;
    }

    /**
     * Creates unprocessed raw image data.
     *
     * @param bytes raw image bytes; the array is retained
     *
     * @return raw image data with no dimensions or color information set
     */
    public static ImageData createRawImage(byte[] bytes) {
        return createRawImage(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Creates unprocessed raw data retaining limits for subsequent image processing.
     *
     * @param bytes raw image bytes; may be null until populated
     * @param limits allocation limit
     *
     * @return raw image data
     */
    public static ImageData createRawImage(byte[] bytes, ImageMemoryLimit limits) {
        return new RawImageData(bytes, ImageType.RAW, limits);
    }

    /**
     * Creates unprocessed raw data sharing an existing quota with a parent image.
     *
     * @param bytes raw image bytes; the array is retained
     * @param quota quota to share with the parent image
     *
     * @return raw image data
     */
    public static ImageData createRawImage(byte[] bytes, ImageMemoryQuota quota) {
        return new RawImageData(bytes, ImageType.RAW, quota);
    }

    /**
     * Creates an {@link ImageData} instance from a WebP image URL.
     *
     * @param url URL to create WebP image data from
     *
     * @return the created WebP image
     */
    public static ImageData createWebP(URL url) {
        return createWebP(url, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads WebP data with explicit allocation limits.
     *
     * @param url input URL
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createWebP(URL url, ImageMemoryLimit limits) {
        validateImageType(url, ImageType.WEBP);
        return webpLoader.getImageData(url, limits);
    }

    /**
     * Creates an {@link ImageData} instance from a WebP image raw bytes.
     *
     * @param bytes raw bytes to create WebP image data from
     *
     * @return the created WebP image
     */
    public static ImageData createWebP(byte[] bytes) {
        return createWebP(bytes, ImageMemoryLimit.DEFAULT);
    }

    /**
     * Reads WebP data with explicit allocation limits.
     *
     * @param bytes encoded image
     * @param limits allocation limit
     *
     * @return image data
     */
    public static ImageData createWebP(byte[] bytes, ImageMemoryLimit limits) {
        validateImageType(bytes, ImageType.WEBP);
        return webpLoader.getImageData(bytes, limits);
    }

    /**
     * Checks if the type of image (based on first 8 bytes) is supported by factory.
     * <br>
     * <b>Note:</b> if this method returns {@code true} it doesn't means that {@link #create(byte[])} won't throw exception
     *
     * @param source image raw bytes
     *
     * @return {@code true} if first eight bytes are recognised by factory as valid image type and {@code false} otherwise
     */
    public static boolean isSupportedType(byte[] source) {
        if (source == null) {
            return false;
        }
        ImageType imageType = ImageTypeDetector.detectImageType(source);
        return isSupportedType(imageType);
    }

    /**
     * Checks if the type of image (based on first 8 bytes) is supported by factory.
     * <br>
     * <b>Note:</b> if this method returns {@code true} it doesn't means that {@link #create(byte[])} won't throw exception
     *
     * @param source image URL
     * @return {@code true} if first eight bytes are recognised by factory as valid image type and {@code false} otherwise
     */
    public static boolean isSupportedType(URL source) {
        if (source == null) {
            return false;
        }
        ImageType imageType = ImageTypeDetector.detectImageType(source);
        return isSupportedType(imageType);
    }

    /**
     * Checks if the type of image is supported by factory.
     * <br>
     * <b>Note:</b> if this method returns {@code true} it doesn't means that {@link #create(byte[])} won't throw exception
     *
     * @param imageType image type
     * @return {@code true} if image type is supported and {@code false} otherwise
     */
    public static boolean isSupportedType(ImageType imageType) {
        return imageType == ImageType.GIF || imageType == ImageType.JPEG || imageType == ImageType.JPEG2000
                || imageType == ImageType.PNG || imageType == ImageType.BMP || imageType == ImageType.TIFF
                || imageType == ImageType.JBIG2 || (imageType == ImageType.WEBP && webpLoader.isWebPSupported());
    }

    private static ImageData createImageInstance(URL source, boolean recoverImage, ImageMemoryLimit limits) {
        ImageType imageType = ImageTypeDetector.detectImageType(source);
        switch (imageType) {
            case GIF: {
                GifImageData image = new GifImageData(source, limits);
                GifImageHelper.processImage(image, 0);
                return image.getFrames().get(0);
            }
            case JPEG: {
                ImageData image = new JpegImageData(source, limits);
                JpegImageHelper.processImage(image);
                return image;
            }
            case JPEG2000: {
                ImageData image = new Jpeg2000ImageData(source, limits);
                Jpeg2000ImageHelper.processImage(image);
                return image;
            }
            case PNG: {
                ImageData image = new PngImageData(source, limits);
                PngImageHelper.processImage(image);
                return image;
            }
            case BMP: {
                ImageData image = new BmpImageData(source, false, limits);
                BmpImageHelper.processImage(image);
                return image;
            }
            case TIFF: {
                ImageData image = new TiffImageData(source, recoverImage, 1, false, limits);
                TiffImageHelper.processImage(image);
                return image;
            }
            case JBIG2: {
                ImageData image = new Jbig2ImageData(source, 1, limits);
                Jbig2ImageHelper.processImage(image);
                return image;
            }
            case WEBP: {
                return webpLoader.getImageData(source, limits);
            }
            default:
                throw new IOException(IoExceptionMessageConstant.IMAGE_FORMAT_CANNOT_BE_RECOGNIZED);
        }
    }

    private static ImageData createImageInstance(byte[] bytes, boolean recoverImage, ImageMemoryLimit limits) {
        ImageType imageType = ImageTypeDetector.detectImageType(bytes);
        switch (imageType) {
            case GIF: {
                GifImageData image = new GifImageData(bytes, limits);
                GifImageHelper.processImage(image, 0);
                return image.getFrames().get(0);
            }
            case JPEG: {
                ImageData image = new JpegImageData(bytes, limits);
                JpegImageHelper.processImage(image);
                return image;
            }
            case JPEG2000: {
                ImageData image = new Jpeg2000ImageData(bytes, limits);
                Jpeg2000ImageHelper.processImage(image);
                return image;
            }
            case PNG: {
                ImageData image = new PngImageData(bytes, limits);
                PngImageHelper.processImage(image);
                return image;
            }
            case BMP: {
                ImageData image = new BmpImageData(bytes, false, limits);
                BmpImageHelper.processImage(image);
                return image;
            }
            case TIFF: {
                ImageData image = new TiffImageData(bytes, recoverImage, 1, false, limits);
                TiffImageHelper.processImage(image);
                return image;
            }
            case JBIG2: {
                ImageData image = new Jbig2ImageData(bytes, 1, limits);
                Jbig2ImageHelper.processImage(image);
                return image;
            }
            case WEBP: {
                return webpLoader.getImageData(bytes, limits);
            }
            default:
                throw new IOException(IoExceptionMessageConstant.IMAGE_FORMAT_CANNOT_BE_RECOGNIZED);
        }
    }

    private static List<ImageData> processGifImageAndExtractFrames(int[] frameNumbers, GifImageData image) {
        Arrays.sort(frameNumbers);
        GifImageHelper.processImage(image, frameNumbers[frameNumbers.length - 1] - 1);
        List<ImageData> frames = new ArrayList<>();
        for (int frame : frameNumbers) {
            frames.add(image.getFrames().get(frame - 1));
        }
        return frames;
    }

    private static void validateImageType(byte[] image, ImageType expectedType) {
        ImageType detectedType = ImageTypeDetector.detectImageType(image);
        if (detectedType != expectedType) {
            throw new IllegalArgumentException(expectedType.name() +
                    " image expected. Detected image type: " + detectedType.name());
        }
    }

    private static void validateImageType(URL imageUrl, ImageType expectedType) {
        ImageType detectedType = ImageTypeDetector.detectImageType(imageUrl);
        if (detectedType != expectedType) {
            throw new IllegalArgumentException(expectedType.name() +
                    " image expected. Detected image type: " + detectedType.name());
        }
    }

    private static Class<?> getWebPClass(String typographyClassName) throws ClassNotFoundException {
        return Class.forName(typographyClassName);
    }
}
