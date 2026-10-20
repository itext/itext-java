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

import com.itextpdf.styledxmlparser.node.IDocumentNode;
import com.itextpdf.styledxmlparser.node.IElementNode;
import com.itextpdf.styledxmlparser.node.INode;
import com.itextpdf.styledxmlparser.node.ITextNode;
import com.itextpdf.test.ExtendedITextTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Tag("UnitTest")
public class JsoupHtmlParserTest extends ExtendedITextTest {

    @Test
    public void parseSelfClosingNonVoidTagsAsSiblings() {
        String html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<div class=\"flexbox\"><div class=\"a\"></div><div class=\"b\"/></div>"
                + "<div class=\"flexbox\"><div class=\"a\"/><div class=\"c\"/></div>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(html);
        List<IElementNode> flexboxes = findElements(documentNode, "div");
        flexboxes.removeIf(element -> !"flexbox".equals(element.getAttribute("class")));

        Assertions.assertEquals(2, flexboxes.size());
        for (IElementNode flexbox : flexboxes) {
            long directDivChildren = flexbox.childNodes().stream()
                    .filter(node -> node instanceof IElementNode)
                    .map(node -> (IElementNode) node)
                    .filter(node -> "div".equals(node.name()))
                    .count();
            Assertions.assertEquals(2, directDivChildren,
                    "All flex item divs must remain siblings: " + flexbox.getAttribute("class"));
        }
    }

    @Test
    public void parseSelfClosingFieldsetAsSibling() {
        String html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<div class=\"flexbox\"><fieldset style=\"flex: 5\"/><fieldset style=\"flex: 3\"/></div>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(html);
        IElementNode flexbox = findElements(documentNode, "div").stream()
                .filter(element -> "flexbox".equals(element.getAttribute("class")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected flexbox element in parsed document"));

        long fieldsetChildren = flexbox.childNodes().stream()
                .filter(node -> node instanceof IElementNode)
                .map(node -> (IElementNode) node)
                .filter(node -> "fieldset".equals(node.name()))
                .count();

        Assertions.assertEquals(2, fieldsetChildren,
                "All fieldset flex items must remain siblings inside the flex container");
    }

    @Test
    public void parseSelfClosingFieldsetAfterComment() {
        String html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<!-- B) Text and a fieldset (ensure they aren't merged into one flex item) -->"
                + "<div class=\"flexbox\">some words <fieldset/> </div>"
                + "<!-- C) Two fieldset elements -->"
                + "<div class=\"flexbox\"><fieldset style=\"flex: 5\"/><fieldset style=\"flex: 3\"/></div>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(html);
        List<IElementNode> flexboxes = findElements(documentNode, "div");
        flexboxes.removeIf(element -> !"flexbox".equals(element.getAttribute("class")));

        Assertions.assertEquals(2, flexboxes.size());
        for (IElementNode flexbox : flexboxes) {
            long fieldsetChildren = flexbox.childNodes().stream()
                    .filter(node -> node instanceof IElementNode)
                    .map(node -> (IElementNode) node)
                    .filter(node -> "fieldset".equals(node.name()))
                    .count();
            if (flexbox.childNodes().stream().anyMatch(node -> node instanceof IElementNode && "fieldset".equals(((IElementNode) node).name()))) {
                Assertions.assertTrue(fieldsetChildren >= 1,
                        "Fieldset children should remain direct flex items after comments");
            }
        }
        Assertions.assertEquals(1, flexboxes.get(0).childNodes().stream()
                .filter(node -> node instanceof IElementNode)
                .map(node -> (IElementNode) node)
                .filter(node -> "fieldset".equals(node.name()))
                .count());
        Assertions.assertEquals(2, flexboxes.get(1).childNodes().stream()
                .filter(node -> node instanceof IElementNode)
                .map(node -> (IElementNode) node)
                .filter(node -> "fieldset".equals(node.name()))
                .count());
    }

    @Test
    public void normalizeSelfClosingHtmlTagsSkipsRawTextNodes() {
        String html = "<html><head><style>abc <tag/> def</style><title>Title</title></head><body>x</body></html>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(html);
        IElementNode title = findElements(documentNode, "title").get(0);
        Assertions.assertEquals("head", ((IElementNode) title.parentNode()).name(),
                "Metadata should remain in the document head even when raw-text CSS contains tag-like content");
    }

    @Test
    public void parseHtmlWithUtf8BomKeepsHeadMetadata() {
        String html = "\uFEFF<!DOCTYPE html PUBLIC \"-//W3C//DTD//XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">"
                + "<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>Title</title><meta name=\"test\" content=\"v\" /></head>"
                + "<body><p>ok</p></body></html>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(html);
        List<IElementNode> titles = findElements(documentNode, "title");
        Assertions.assertFalse(titles.isEmpty(), "Document title should be present");
        Assertions.assertEquals("head", ((IElementNode) titles.get(0).parentNode()).name(),
                "BOM should not push document metadata into the body");
    }

    @Test
    public void parseInputStreamWithUtf8BomKeepsHeadMetadata() throws Exception {
        String html = "\uFEFF<!DOCTYPE html PUBLIC \"-//W3C//DTD//XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">"
                + "<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>Title</title><meta name=\"test\" content=\"v\" /></head>"
                + "<body><p>ok</p></body></html>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(
                new java.io.ByteArrayInputStream(html.getBytes(java.nio.charset.StandardCharsets.UTF_8)), null);
        List<IElementNode> titles = findElements(documentNode, "title");
        Assertions.assertFalse(titles.isEmpty(), "Document title should be present");
        Assertions.assertEquals("head", ((IElementNode) titles.get(0).parentNode()).name(),
                "BOM should not push document metadata into the body in InputStream parsing mode");
    }

    @Test
    public void parseSvgWithIncorrectXmlStructureKeepsShapesAsSiblings() {
        // rect tag is not closed, so the following line tag is swallowed as rect attributes
        String svg = "<?xml version=\"1.0\" standalone=\"no\"?>"
                + "<!DOCTYPE svg PUBLIC \"-//W3C//DTD SVG 1.1//EN\" \"http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd\">"
                + "<svg width=\"500\" height=\"400\" xmlns=\"http://www.w3.org/2000/svg\" version=\"1.1\">\n"
                // This rect tag is not closed, so the following line tag is swallowed as rect attributes.
                + "<rect width=\"500\" height=\"400\" fill=\"none\" stroke=\"black\"\n"
                + "<line x1=\"0\" y1=\"0\" x2=\"20\" y2=\"135\" stroke=\"black\"/>\n"
                + "<circle cx=\"20\" cy=\"135\" r=\"5\" fill=\"none\" stroke=\"black\"/>\n"
                + "<text x=\"20\" y=\"135\"  font-size=\"35\">\n"
                + "    Hello world\n"
                + "</text>\n"
                + "</svg>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(svg);
        List<IElementNode> svgElements = findElements(documentNode, "svg");
        Assertions.assertEquals(1, svgElements.size());

        List<String> svgChildren = new ArrayList<>();
        for (INode child : svgElements.get(0).childNodes()) {
            if (child instanceof IElementNode) {
                svgChildren.add(((IElementNode) child).name());
            }
        }
        Assertions.assertEquals(Arrays.asList("rect", "circle", "text"), svgChildren,
                "Shapes after the malformed rect must remain direct children of svg");
        Assertions.assertTrue(findElements(documentNode, "line").isEmpty(),
                "Line tag inside unclosed rect tag must not be parsed as an element");

        IElementNode rect = findElements(documentNode, "rect").get(0);
        Assertions.assertEquals("500", rect.getAttribute("width"));
        Assertions.assertTrue(rect.childNodes().isEmpty(), "Malformed rect must not contain child nodes");

        IElementNode text = findElements(documentNode, "text").get(0);
        Assertions.assertEquals("35", text.getAttribute("font-size"));
        Assertions.assertEquals(1, text.childNodes().size());
        Assertions.assertEquals("Hello world", ((ITextNode) text.childNodes().get(0)).wholeText().trim());
    }

    @Test
    public void parseInputStreamPlainHtml() throws IOException {
        String html = "<html><head><title>Test</title></head><body><p>Hello</p></body></html>";
        IDocumentNode documentNode = new JsoupHtmlParser().parse(
                new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)), "UTF-8");
        List<IElementNode> titles = findElements(documentNode, "title");
        Assertions.assertFalse(titles.isEmpty());
        Assertions.assertEquals("head", ((IElementNode) titles.get(0).parentNode()).name());
        List<IElementNode> paragraphs = findElements(documentNode, "p");
        Assertions.assertFalse(paragraphs.isEmpty());
        Assertions.assertEquals("Hello", ((ITextNode) paragraphs.get(0).childNodes().get(0)).wholeText());
    }

    @Test
    public void parseInputStreamWithNullCharset() throws IOException {
        String html = "<html><head><title>Test</title></head><body><p>Hello</p></body></html>";
        IDocumentNode documentNode = new JsoupHtmlParser().parse(
                new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)), null);
        List<IElementNode> titles = findElements(documentNode, "title");
        Assertions.assertFalse(titles.isEmpty());
        Assertions.assertEquals("head", ((IElementNode) titles.get(0).parentNode()).name());
    }

    @Test
    public void parseInputStreamXhtmlSelfClosingNonVoidTagsAsSiblings() throws IOException {
        String html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<div class=\"flexbox\"><div class=\"a\"></div><div class=\"b\"/></div>"
                + "<div class=\"flexbox\"><div class=\"a\"/><div class=\"c\"/></div>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(
                new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)), "UTF-8");
        List<IElementNode> flexboxes = findElements(documentNode, "div");
        flexboxes.removeIf(element -> !"flexbox".equals(element.getAttribute("class")));

        Assertions.assertEquals(2, flexboxes.size());
        for (IElementNode flexbox : flexboxes) {
            long directDivChildren = flexbox.childNodes().stream()
                    .filter(node -> node instanceof IElementNode)
                    .map(node -> (IElementNode) node)
                    .filter(node -> "div".equals(node.name()))
                    .count();
            Assertions.assertEquals(2, directDivChildren,
                    "All flex item divs must remain siblings: " + flexbox.getAttribute("class"));
        }
    }

    @Test
    public void parseInputStreamXhtmlSelfClosingFieldsetAsSibling() throws IOException {
        String html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<div class=\"flexbox\"><fieldset style=\"flex: 5\"/><fieldset style=\"flex: 3\"/></div>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(
                new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)), "UTF-8");
        IElementNode flexbox = findElements(documentNode, "div").stream()
                .filter(element -> "flexbox".equals(element.getAttribute("class")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected flexbox element in parsed document"));

        long fieldsetChildren = flexbox.childNodes().stream()
                .filter(node -> node instanceof IElementNode)
                .map(node -> (IElementNode) node)
                .filter(node -> "fieldset".equals(node.name()))
                .count();

        Assertions.assertEquals(2, fieldsetChildren,
                "All fieldset flex items must remain siblings inside the flex container");
    }

    @Test
    public void parseInputStreamXhtmlDoctype() throws IOException {
        String html = "<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" " +
                "\"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">"
                + "<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>Title</title></head>"
                + "<body><p>ok</p></body></html>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(
                new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)), "UTF-8");
        List<IElementNode> titles = findElements(documentNode, "title");
        Assertions.assertFalse(titles.isEmpty(), "Document title should be present");
        Assertions.assertEquals("head", ((IElementNode) titles.get(0).parentNode()).name(),
                "Title must remain in document head for XHTML doctype");
    }

    @Test
    public void parseInputStreamSkipsRawTextNodes() throws IOException {
        String html = "<html><head><style>abc <tag/> def</style><title>Title</title></head><body>x</body></html>";

        IDocumentNode documentNode = new JsoupHtmlParser().parse(
                new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)), "UTF-8");
        IElementNode title = findElements(documentNode, "title").get(0);
        Assertions.assertEquals("head", ((IElementNode) title.parentNode()).name(),
                "Metadata should remain in the document head even when raw-text CSS contains tag-like content");
    }

    private static List<IElementNode> findElements(INode node, String tagName) {
        List<IElementNode> result = new ArrayList<>();
        if (node instanceof IElementNode && tagName.equals(((IElementNode) node).name())) {
            result.add((IElementNode) node);
        }
        for (INode child : node.childNodes()) {
            result.addAll(findElements(child, tagName));
        }
        return result;
    }
}
