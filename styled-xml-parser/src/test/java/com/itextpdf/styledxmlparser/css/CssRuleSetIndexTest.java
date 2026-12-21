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
package com.itextpdf.styledxmlparser.css;

import com.itextpdf.styledxmlparser.CssRuleSetComparator;
import com.itextpdf.styledxmlparser.css.media.MediaDeviceDescription;
import com.itextpdf.styledxmlparser.css.media.MediaType;
import com.itextpdf.styledxmlparser.css.parse.CssStyleSheetParser;
import com.itextpdf.styledxmlparser.css.pseudo.CssPseudoElementNode;
import com.itextpdf.styledxmlparser.css.selector.CssSelector;
import com.itextpdf.styledxmlparser.node.IDocumentNode;
import com.itextpdf.styledxmlparser.node.IElementNode;
import com.itextpdf.styledxmlparser.node.INode;
import com.itextpdf.styledxmlparser.node.impl.jsoup.JsoupHtmlParser;
import com.itextpdf.test.ExtendedITextTest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class CssRuleSetIndexTest extends ExtendedITextTest {
    private static final String[] PSEUDO_ELEMENTS = new String[] {"before", "after", "placeholder"};

    private static final String HTML = "<html><head><title>t</title></head><body class='body'>"
            + "<div id='main' class='container  wide'>"
            + "<p class='a a b' title='x'>one<span class='c'>two</span></p>"
            + "<p id='second' class='b'><a href='#'>link</a><em>emph</em></p>"
            + "<ul><li class='item'>1</li><li class='item active'>2</li><li>3</li></ul>"
            + "<ol lang='en-US'><li data-state='open' data-n='12'>a</li><li data-state='closed open' data-n='21'>b</li>"
            + "<li data-state='' title=''>c</li><li DATA-STATE='Open'>d</li></ol>"
            + "</div>"
            + "<div class='CONTAINER'><P>upper</P><input type='text' disabled/><input/></div>"
            + "<section><article><h1 id='Main'>h</h1></article></section>"
            + "</body></html>";

    private static final String CSS = "* { color: black }"
            + "p { margin: 1px }"
            + "P { margin: 2px }"
            + ".a { color: red }"
            + "[title] { color: green }"
            + ".b.a { color: blue }"
            + "#main { padding: 1px }"
            + "div#main.container { padding: 2px }"
            + "#Main { padding: 3px }"
            + ".container p > span.c { color: navy }"
            + "ul li + li { color: olive }"
            + "li ~ li.active { color: teal }"
            + "#main .item:first-child { color: lime }"
            + ".item:not(.active) { color: aqua }"
            + "li:nth-child(2n+1) { color: gray }"
            + ":is(.a, em) { color: maroon }"
            + "div:has(> p.b) { color: silver }"
            + "input[type='text'] { width: 10px }"
            + "input:disabled { width: 20px }"
            + "p::before { content: 'b' }"
            + ".a::after { content: 'a' }"
            + "#main p.b::before { content: 'c' }"
            + "::placeholder { color: gray }"
            + "*::before { content: 'all' }"
            + ":root { color: white }"
            + "html > body.body { margin: 0 }"
            + "a { color: purple }"
            + "[data-state] { color: red }"
            + "[data-state='open'] { color: green }"
            + "[data-state=\"closed open\"] { color: blue }"
            + "[data-state=''] { color: navy }"
            + "[data-state='Open'] { color: olive }"
            + "[DATA-STATE] { color: teal }"
            + "[data-state~='open'] { color: lime }"
            + "[data-n^='1'] { color: aqua }"
            + "[data-n$='1'] { color: gray }"
            + "[data-n*='2'] { color: maroon }"
            + "[data-n^=''] { color: silver }"
            + "[lang|='en'] { color: white }"
            + "a[href] { color: yellow }"
            + "li[data-state='open'] { color: pink }"
            + "[title=''] { color: brown }"
            + "[type='text'][disabled] { width: 30px }"
            + "[data-state='open'].item { color: crimson }"
            + "ol > [data-n] + [data-n] { color: coral }"
            + "@media print { [data-state='closed open'] { color: gold } }"
            + "@media print { .a { color: yellow } @media (min-width: 100px) { p { color: pink } } }"
            + "@media screen { .a { color: orange } }"
            + "@font-face { font-family: f; src: url(f.ttf) }"
            + "@page { margin: 1cm }"
            + "@page :first { margin: 2cm }"
            + ".a { color: crimson }";

    @Test
    public void syntheticStyleSheetMatchesLinearScanTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(CSS);
        // The parser doesn't produce generic nested at-rules with rule sets inside, so add one manually
        CssNestedAtRule nestedAtRule = new CssNestedAtRule("custom", "");
        nestedAtRule.addStatementsToBody(CssStyleSheetParser.parse(
                ".b { color: brown } li { color: red } @media print { #main { color: blue } }").getStatements());
        styleSheet.addStatement(nestedAtRule);
        styleSheet.appendCssStyleSheet(CssStyleSheetParser.parse(CSS));
        IDocumentNode document = new JsoupHtmlParser().parse(HTML);
        assertSameAsLinearScan(styleSheet, document);
    }

    @Test
    public void sameSpecificityKeepsSourceOrderAcrossBucketsTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(
                "[title] { color: green } .a { color: red } :first-child { color: blue } p { color: black }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p class='a' title='t'>x</p>"), "p");
        List<CssRuleSet> ruleSets = styleSheet.getCssRuleSets(p, new MediaDeviceDescription(MediaType.ALL));
        Assertions.assertEquals(4, ruleSets.size());
        Assertions.assertEquals("p", ruleSets.get(0).getSelector().toString());
        Assertions.assertEquals("[title]", ruleSets.get(1).getSelector().toString());
        Assertions.assertEquals(".a", ruleSets.get(2).getSelector().toString());
        Assertions.assertEquals(":first-child", ruleSets.get(3).getSelector().toString());
    }

    @Test
    public void attributeSelectorsTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse("[data-x] { color: red } [data-x='1'] { color: green } "
                + "[data-x='2'] { color: blue } [data-x^='1'] { color: navy } [data-y] { color: gray }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p data-x='1'>x</p>"), "p");
        List<CssRuleSet> ruleSets = styleSheet.getCssRuleSets(p, new MediaDeviceDescription(MediaType.ALL));
        Assertions.assertEquals(3, ruleSets.size());
        Assertions.assertEquals("[data-x]", ruleSets.get(0).getSelector().toString());
        Assertions.assertEquals("[data-x=\"1\"]", ruleSets.get(1).getSelector().toString());
        Assertions.assertEquals("[data-x^=\"1\"]", ruleSets.get(2).getSelector().toString());
    }

    @Test
    public void duplicatedClassNamesDoNotDuplicateRuleSetsTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(".a { color: red }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p class='a a  a'>x</p>"), "p");
        Assertions.assertEquals(1, styleSheet.getCssRuleSets(p, new MediaDeviceDescription(MediaType.ALL)).size());
    }

    @Test
    public void mediaQueriesAreEvaluatedPerLookupTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(
                "@media print { .a { color: red } @media (min-width: 500px) { .a { color: blue } } }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p class='a'>x</p>"), "p");
        Assertions.assertEquals(0, styleSheet.getCssRuleSets(p, new MediaDeviceDescription(MediaType.SCREEN)).size());
        Assertions.assertEquals(1, styleSheet.getCssRuleSets(p,
                new MediaDeviceDescription(MediaType.PRINT, 100, 100)).size());
        Assertions.assertEquals(2, styleSheet.getCssRuleSets(p,
                new MediaDeviceDescription(MediaType.PRINT, 600, 100)).size());
    }

    @Test
    public void pseudoElementRuleSetsTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(
                "p.a::before { content: 'a' } .b::before { content: 'b' } p::after { content: 'c' } p { color: red }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p class='a'>x</p>"), "p");
        MediaDeviceDescription device = new MediaDeviceDescription(MediaType.ALL);
        List<CssRuleSet> before = styleSheet.getCssRuleSets(new CssPseudoElementNode(p, "before"), device);
        Assertions.assertEquals(1, before.size());
        Assertions.assertEquals("p.a::before", before.get(0).getSelector().toString());
        List<CssRuleSet> after = styleSheet.getCssRuleSets(new CssPseudoElementNode(p, "after"), device);
        Assertions.assertEquals(1, after.size());
        Assertions.assertEquals("p::after", after.get(0).getSelector().toString());
        Assertions.assertEquals(1, styleSheet.getCssRuleSets(p, device).size());
    }

    @Test
    public void indexIsUpdatedOnStyleSheetModificationTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(".a { color: red }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p class='a' id='x'>x</p>"), "p");
        MediaDeviceDescription device = new MediaDeviceDescription(MediaType.ALL);
        Assertions.assertEquals(1, styleSheet.getCssRuleSets(p, device).size());

        styleSheet.addStatement(new CssRuleSet(new CssSelector("#x"),
                Collections.singletonList(new CssDeclaration("color", "blue"))));
        Assertions.assertEquals(2, styleSheet.getCssRuleSets(p, device).size());

        styleSheet.appendCssStyleSheet(CssStyleSheetParser.parse("p { color: green }"));
        Assertions.assertEquals(3, styleSheet.getCssRuleSets(p, device).size());
    }

    @Test
    public void syntheticStyleSheetModifiedAfterLookupMatchesLinearScanTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(CSS);
        IDocumentNode document = new JsoupHtmlParser().parse(HTML);
        assertSameAsLinearScan(styleSheet, document);

        CssNestedAtRule nestedAtRule = new CssNestedAtRule("custom", "");
        nestedAtRule.addStatementsToBody(CssStyleSheetParser.parse(
                ".b { color: brown } li { color: red } @media print { #main { color: blue } }").getStatements());
        styleSheet.addStatement(nestedAtRule);
        assertSameAsLinearScan(styleSheet, document);

        styleSheet.appendCssStyleSheet(CssStyleSheetParser.parse(CSS));
        assertSameAsLinearScan(styleSheet, document);
    }

    @Test
    public void appendedStatementsKeepSourceOrderTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(".a { color: red }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p class='a' title='t'>x</p>"), "p");
        MediaDeviceDescription device = new MediaDeviceDescription(MediaType.ALL);
        Assertions.assertEquals(1, styleSheet.getCssRuleSets(p, device).size());

        // Same specificity as .a, so the order is defined by the source order only
        styleSheet.addStatement(createRuleSet("[title]"));
        styleSheet.appendCssStyleSheet(CssStyleSheetParser.parse(".a { color: green }"));
        List<CssRuleSet> ruleSets = styleSheet.getCssRuleSets(p, device);
        Assertions.assertEquals(3, ruleSets.size());
        Assertions.assertEquals(".a", ruleSets.get(0).getSelector().toString());
        Assertions.assertEquals("[title]", ruleSets.get(1).getSelector().toString());
        Assertions.assertEquals(".a", ruleSets.get(2).getSelector().toString());
        Assertions.assertNotSame(ruleSets.get(0), ruleSets.get(2));
    }

    @Test
    public void styleSheetWithSameStatementsAppendedAfterLookupTest() {
        CssStyleSheet styleSheet = CssStyleSheetParser.parse(".a { color: red } @media print { p { color: blue } }");
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p class='a'>x</p>"), "p");
        MediaDeviceDescription device = new MediaDeviceDescription(MediaType.PRINT);
        Assertions.assertEquals(2, styleSheet.getCssRuleSets(p, device).size());

        // A different style sheet holding the very same statement objects
        CssStyleSheet sameStatements = new CssStyleSheet();
        sameStatements.appendCssStyleSheet(styleSheet);
        styleSheet.appendCssStyleSheet(sameStatements);
        Assertions.assertEquals(4, styleSheet.getCssRuleSets(p, device).size());
        assertSameAsLinearScan(styleSheet, p);
    }

    @Test
    public void customStatementIsEvaluatedForEveryNodeTest() {
        final CssRuleSet ruleSet = new CssRuleSet(new CssSelector(".never"),
                Collections.singletonList(new CssDeclaration("color", "blue")));
        CssStyleSheet styleSheet = new CssStyleSheet();
        styleSheet.addStatement(new CustomStatement(ruleSet));
        IElementNode p = findElement(new JsoupHtmlParser().parse("<p>x</p>"), "p");
        List<CssRuleSet> ruleSets = styleSheet.getCssRuleSets(p, new MediaDeviceDescription(MediaType.ALL));
        Assertions.assertEquals(1, ruleSets.size());
        Assertions.assertSame(ruleSet, ruleSets.get(0));
    }

    private static void assertSameAsLinearScan(CssStyleSheet styleSheet, INode node) {
        MediaDeviceDescription[] devices = new MediaDeviceDescription[] {
                MediaDeviceDescription.createDefault(),
                new MediaDeviceDescription(MediaType.SCREEN, 300, 300),
                new MediaDeviceDescription(MediaType.PRINT, 1000, 1000)
        };
        List<INode> nodes = new ArrayList<>();
        collectNodes(node, nodes);
        for (INode currentNode : nodes) {
            for (MediaDeviceDescription device : devices) {
                List<CssRuleSet> expected = getCssRuleSetsLinearly(styleSheet, currentNode, device);
                List<CssRuleSet> actual = styleSheet.getCssRuleSets(currentNode, device);
                Assertions.assertEquals(expected.size(), actual.size());
                for (int i = 0; i < expected.size(); ++i) {
                    Assertions.assertSame(expected.get(i), actual.get(i));
                }
            }
        }
    }

    private static void collectNodes(INode node, List<INode> nodes) {
        nodes.add(node);
        if (node instanceof IElementNode) {
            for (String pseudoElement : PSEUDO_ELEMENTS) {
                nodes.add(new CssPseudoElementNode(node, pseudoElement));
            }
        }
        for (INode child : node.childNodes()) {
            collectNodes(child, nodes);
        }
    }

    /**
     * The way {@link CssStyleSheet#getCssRuleSets(INode, MediaDeviceDescription)} worked before the index.
     */
    private static List<CssRuleSet> getCssRuleSetsLinearly(CssStyleSheet styleSheet, INode node,
            MediaDeviceDescription deviceDescription) {
        List<CssRuleSet> ruleSets = new ArrayList<>();
        for (CssStatement statement : styleSheet.getStatements()) {
            ruleSets.addAll(statement.getCssRuleSets(node, deviceDescription));
        }
        Collections.sort(ruleSets, new CssRuleSetComparator());
        return ruleSets;
    }

    private static CssRuleSet createRuleSet(String selector) {
        return new CssRuleSet(new CssSelector(selector),
                Collections.singletonList(new CssDeclaration("color", "blue")));
    }

    private static IElementNode findElement(INode node, String name) {
        if (node instanceof IElementNode && name.equals(((IElementNode) node).name())) {
            return (IElementNode) node;
        }
        for (INode child : node.childNodes()) {
            IElementNode found = findElement(child, name);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static final class CustomStatement extends CssStatement {
        private final CssRuleSet ruleSet;

        CustomStatement(CssRuleSet ruleSet) {
            this.ruleSet = ruleSet;
        }

        @Override
        public List<CssRuleSet> getCssRuleSets(INode node, MediaDeviceDescription deviceDescription) {
            return Collections.singletonList(ruleSet);
        }
    }
}
