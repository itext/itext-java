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
package com.itextpdf.io.codec;

import com.itextpdf.io.image.ImageMemoryQuota;
import com.itextpdf.io.source.RandomAccessFileOrArray;
import com.itextpdf.io.source.RandomAccessSourceFactory;
import com.itextpdf.test.ExtendedITextTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.InflaterInputStream;

@Tag("UnitTest")
public class PngWriterTest extends ExtendedITextTest {

    @Test
    public void constructorWritesPngSignatureTest() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new PngWriter(output, new ImageMemoryQuota());

        Assertions.assertArrayEquals(new byte[] {(byte) 0x89,(byte) 'P',(byte)  'N',(byte)  'G', 13, 10, 26, 10},
                output.toByteArray());
    }

    @Test
    @SuppressWarnings("deprecation")
    public void deprecatedConstructorWritesPngSignatureTest() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new PngWriter(output);

        Assertions.assertEquals(8, output.size());
    }

    @Test
    public void headerPaletteAndEndChunksExpectedContentsAndCrcTest() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PngWriter writer = new PngWriter(output, new ImageMemoryQuota());

        writer.writeHeader(0x01020304, 0x05060708, 8, 6);
        writer.writePalette(new byte[] {1, 2, 3, 4, 5, 6});
        writer.writeEnd();

        List<Chunk> chunks = chunks(output.toByteArray());
        Assertions.assertEquals(3, chunks.size());
        Assertions.assertEquals("IHDR", chunks.get(0).type);
        Assertions.assertArrayEquals(new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 8, 6, 0, 0, 0},
                chunks.get(0).data);
        Assertions.assertEquals("PLTE", chunks.get(1).type);
        Assertions.assertArrayEquals(new byte[] {1, 2, 3, 4, 5, 6}, chunks.get(1).data);
        Assertions.assertEquals("IEND", chunks.get(2).type);
        Assertions.assertArrayEquals(new byte[0], chunks.get(2).data);
        Assertions.assertEquals(0x3F230D58, chunks.get(0).crc);
        Assertions.assertEquals(0x95536F48, chunks.get(1).crc);
    }

    @Test
    public void outputIntWritesBigEndianBytesTest() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PngWriter writer = new PngWriter(output, new ImageMemoryQuota());

        writer.outputInt(0x10203040);
        PngWriter.outputInt(-1599029040, output);

        byte[] bytes = output.toByteArray();
        Assertions.assertArrayEquals(new byte[] {
                (byte) 0x89,(byte)  'P',(byte)  'N',(byte)  'G', 13, 10, 26, 10,
                0x10, 0x20, 0x30, 0x40,
                (byte) 0xA0, (byte) 0xB0, (byte) 0xC0, (byte) 0xD0
        }, bytes);
    }

    @Test
    public void dataChunkContainsOneNoFilterBytePerRowAndOriginalDataTest() throws IOException {
        byte[] data = {10, 11, 12, 13, 14};
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PngWriter writer = new PngWriter(output, new ImageMemoryQuota());

        writer.writeData(data, 2);

        Chunk idat = chunks(output.toByteArray()).get(0);
        Assertions.assertEquals("IDAT", idat.type);
        Assertions.assertArrayEquals(new byte[] {0, 10, 11, 0, 12, 13, 0, 14}, inflate(idat.data));
    }

    @Test
    public void dataChunkSupportsExactStrideAndEmptyDataTest() throws IOException {
        ByteArrayOutputStream exactOutput = new ByteArrayOutputStream();
        new PngWriter(exactOutput, new ImageMemoryQuota()).writeData(new byte[] {1, 2, 3, 4}, 4);
        Assertions.assertArrayEquals(new byte[] {0, 1, 2, 3, 4}, inflate(chunks(exactOutput.toByteArray()).get(0).data));

        ByteArrayOutputStream emptyOutput = new ByteArrayOutputStream();
        new PngWriter(emptyOutput, new ImageMemoryQuota()).writeData(new byte[0], 4);
        Assertions.assertArrayEquals(new byte[0], inflate(chunks(emptyOutput.toByteArray()).get(0).data));
    }

    @Test
    public void iccProfileChunkContainsProfileHeaderAndCompressedDataTest() throws IOException {
        byte[] profile = {9, 8, 7, 6};
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new PngWriter(output, new ImageMemoryQuota()).writeIccProfile(profile);

        Chunk chunk = chunks(output.toByteArray()).get(0);
        Assertions.assertEquals("iCCP", chunk.type);
        Assertions.assertEquals(0, chunk.data[3]);
        Assertions.assertEquals(0, chunk.data[4]);
        Assertions.assertArrayEquals(profile, inflate(Arrays.copyOfRange(chunk.data, 5, chunk.data.length)));
    }

    private static List<Chunk> chunks(byte[] png) throws IOException {
        List<Chunk> result = new ArrayList<>();
        RandomAccessFileOrArray input = new RandomAccessFileOrArray(
                new RandomAccessSourceFactory().createSource(png));
        try {
            input.skipBytes(8);
            while (input.getPosition() < png.length) {
                int length = input.readInt();
                byte[] typeBytes = new byte[4];
                input.readFully(typeBytes);
                byte[] data = new byte[length];
                input.readFully(data);
                int crc = input.readInt();
                result.add(new Chunk(new String(typeBytes, StandardCharsets.US_ASCII), typeBytes, data, crc));
            }
        } finally {
            input.close();
        }
        return result;
    }

    private static byte[] inflate(byte[] compressed) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        InputStream input = new InflaterInputStream(new ByteArrayInputStream(compressed));
        byte[] buffer = new byte[1024];
        int bytesRead;
        while ((bytesRead = input.read(buffer)) != -1) {
            output.write(buffer, 0, bytesRead);
        }
        return output.toByteArray();
    }

    private static final class Chunk {
        private final String type;
        private final byte[] typeBytes;
        private final byte[] data;
        private final int crc;

        private Chunk(String type, byte[] typeBytes, byte[] data, int crc) {
            this.type = type;
            this.typeBytes = typeBytes;
            this.data = data;
            this.crc = crc;
        }
    }
}
