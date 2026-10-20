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
package com.itextpdf.styledxmlparser.node.impl.jsoup;

import com.itextpdf.commons.logs.LazyLogger;
import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.styledxmlparser.IXmlParser;
import com.itextpdf.styledxmlparser.node.IDocumentNode;
import com.itextpdf.styledxmlparser.node.INode;
import com.itextpdf.styledxmlparser.node.impl.jsoup.node.JsoupDataNode;
import com.itextpdf.styledxmlparser.node.impl.jsoup.node.JsoupDocumentNode;
import com.itextpdf.styledxmlparser.node.impl.jsoup.node.JsoupDocumentTypeNode;
import com.itextpdf.styledxmlparser.node.impl.jsoup.node.JsoupElementNode;
import com.itextpdf.styledxmlparser.node.impl.jsoup.node.JsoupTextNode;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Comment;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.DocumentType;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;
import org.jsoup.parser.Tag;

import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Class that uses JSoup to parse HTML.
 */
public class JsoupHtmlParser implements IXmlParser {

    /** The logger. */
    private static final LazyLogger LOGGER = new LazyLogger(JsoupHtmlParser.class);

    /* (non-Javadoc)
     * @see com.itextpdf.styledxmlparser.html.IXmlParser#parse(java.io.InputStream, java.lang.String)
     */
    @Override
    public IDocumentNode parse(InputStream htmlStream, String charset) throws IOException {
        // Based on some brief investigations, it seems that Jsoup uses baseUri for resolving relative uri's into absolute
        // on user demand. We perform such resolving in ResourceResolver class, therefore it is not needed here.
        String baseUri = "";
        Parser parser = Parser.htmlParser();
        PushbackInputStream pbHtmlStream = new PushbackInputStream(htmlStream, 50);
        if (isXml(pbHtmlStream, charset)) {
            // Workaround for https://github.com/jhy/jsoup/releases#release-jsoup-1.20.1 in case of xhtml or xht files.
            parser.tagSet().onNewTag(tag -> tag.set(Tag.SelfClose));
        }
        Document doc = Jsoup.parse(pbHtmlStream, charset, baseUri, parser);
        INode result = wrapJsoupHierarchy(doc);
        if (result instanceof IDocumentNode) {
            return (IDocumentNode) result;
        } else {
            throw new IllegalStateException();
        }
    }

    /* (non-Javadoc)
     * @see com.itextpdf.styledxmlparser.html.IXmlParser#parse(java.lang.String)
     */
    @Override
    public IDocumentNode parse(String html) {
        // Workaround for jsoup bug (which is fixed for input stream).
        String fixedHtml = html.replace("\uFEFF", "");
        Parser parser = Parser.htmlParser();
        if (isXml(fixedHtml)) {
            // Workaround for https://github.com/jhy/jsoup/releases#release-jsoup-1.20.1 in case of xhtml or xht files.
            parser.tagSet().onNewTag(tag -> tag.set(Tag.SelfClose));
        }
        Document doc = Jsoup.parse(fixedHtml, parser);
        INode result = wrapJsoupHierarchy(doc);
        if (result instanceof IDocumentNode) {
            return (IDocumentNode) result;
        } else {
            throw new IllegalStateException();
        }
    }

    private static boolean isXml(PushbackInputStream htmlStream, String charset) {
        byte[] headerBytes = new byte[50];
        int bytesRead;
        try {
            bytesRead = htmlStream.read(headerBytes);
        } catch (IOException e) {
            return false;
        }

        Charset headerCharset = charset != null ? Charset.forName(charset) : StandardCharsets.UTF_8;
        String header = new String(headerBytes, 0, Math.max(bytesRead, 0), headerCharset).trim();
        boolean isXml = isXml(header);

        try {
            if (bytesRead > 0) {
                htmlStream.unread(headerBytes, 0, bytesRead);
            }
        } catch (IOException e) {
            throw new RuntimeException(e.toString(), e);
        }
        return isXml;
    }

    private static boolean isXml(String header) {
        return header.startsWith("<?xml") || header.startsWith("<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML");
    }

    /**
     * Wraps JSoup nodes into pdfHTML {@link INode} classes.
     *
     * @param jsoupNode the JSoup node instance
     *
     * @return the {@link INode} instance
     */
    private INode wrapJsoupHierarchy(Node jsoupNode) {
        INode resultNode = null;
        if (jsoupNode instanceof Document) {
            resultNode = new JsoupDocumentNode((Document) jsoupNode);
        } else if (jsoupNode instanceof TextNode) {
            resultNode = new JsoupTextNode((TextNode) jsoupNode);
        } else if (jsoupNode instanceof Element) {
            resultNode = new JsoupElementNode((Element) jsoupNode);
        } else if (jsoupNode instanceof DataNode) {
            resultNode = new JsoupDataNode((DataNode) jsoupNode);
        } else if (jsoupNode instanceof DocumentType) {
            resultNode = new JsoupDocumentTypeNode((DocumentType) jsoupNode);
        } else if (jsoupNode instanceof Comment) {
        } else {
            LOGGER.error(() -> MessageFormatUtil.format("Could not map node type: {0}", jsoupNode.getClass()));
        }

        for (Node node : jsoupNode.childNodes()) {
            INode childNode = wrapJsoupHierarchy(node);
            if (childNode != null) {
                resultNode.addChild(childNode);
            }
        }

        return resultNode;
    }
}
