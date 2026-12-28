/*
    This file is part of the iText (R) project.
    Copyright (c) 1998-2027 Apryse Group NV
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

import com.itextpdf.styledxmlparser.CommonAttributeConstants;
import com.itextpdf.styledxmlparser.css.media.CssMediaRule;
import com.itextpdf.styledxmlparser.css.media.MediaDeviceDescription;
import com.itextpdf.styledxmlparser.css.pseudo.CssPseudoElementNode;
import com.itextpdf.styledxmlparser.css.selector.CssSelector;
import com.itextpdf.styledxmlparser.css.selector.ICssSelector;
import com.itextpdf.styledxmlparser.css.selector.item.CssAttributeSelectorItem;
import com.itextpdf.styledxmlparser.css.selector.item.CssClassSelectorItem;
import com.itextpdf.styledxmlparser.css.selector.item.CssIdSelectorItem;
import com.itextpdf.styledxmlparser.css.selector.item.CssPseudoElementSelectorItem;
import com.itextpdf.styledxmlparser.css.selector.item.CssSeparatorSelectorItem;
import com.itextpdf.styledxmlparser.css.selector.item.CssTagSelectorItem;
import com.itextpdf.styledxmlparser.css.selector.item.ICssSelectorItem;
import com.itextpdf.styledxmlparser.node.ICustomElementNode;
import com.itextpdf.styledxmlparser.node.IDocumentNode;
import com.itextpdf.styledxmlparser.node.IElementNode;
import com.itextpdf.styledxmlparser.node.INode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Index of the rule sets of a {@link CssStyleSheet} which allows to quickly find the rule sets that may match a node.
 *
 * <p>
 * Each rule set with a {@link CssSelector} is placed into exactly one bucket, keyed by the most selective
 * simple selector of its rightmost compound selector (id, then class, then exact attribute value {@code [attr=value]},
 * then tag, then any other attribute selector by the attribute name), or by the pseudo-element name if the selector
 * ends with a pseudo-element. Rule sets which can't be keyed are tested for every node.
 * A bucket key is only a necessary condition: the candidates are still fully matched by
 * {@link CssStatement#getCssRuleSets(INode, MediaDeviceDescription)}.
 */
final class CssRuleSetIndex {

    private static final Comparator<Entry> ENTRY_ORDER_COMPARATOR = new EntryOrderComparator();

    private final Map<String, List<Entry>> idBuckets = new HashMap<>();

    private final Map<String, List<Entry>> classBuckets = new HashMap<>();

    private final Map<String, List<Entry>> tagBuckets = new HashMap<>();

    private final Map<String, List<Entry>> pseudoElementBuckets = new HashMap<>();

    private final Map<String, Map<String, List<Entry>>> attributeValueBuckets = new HashMap<>();

    private final Map<String, List<Entry>> attributeNameBuckets = new HashMap<>();

    private final Set<String> attributeNames = new LinkedHashSet<>();

    private final List<Entry> universalEntries = new ArrayList<>();

    /**
     * Statements which are evaluated for every node as is.
     */
    private final List<Entry> opaqueEntries = new ArrayList<>();

    private int entriesCount = 0;

    /**
     * Creates the index for the provided statements.
     *
     * @param statements the statements of the style sheet
     */
    CssRuleSetIndex(List<CssStatement> statements) {
        addStatements(statements);
    }

    List<CssRuleSet> getCssRuleSets(INode node, MediaDeviceDescription deviceDescription) {
        List<Entry> candidates = new ArrayList<>();
        if (node instanceof IElementNode) {
            // Other nodes have neither of the bucket keys
            collectKeyedCandidates((IElementNode) node, candidates);
        }
        candidates.addAll(universalEntries);
        candidates.addAll(opaqueEntries);
        Collections.sort(candidates, ENTRY_ORDER_COMPARATOR);

        List<CssRuleSet> ruleSets = new ArrayList<>();
        int previousOrder = -1;
        for (Entry candidate : candidates) {
            // The same entry is collected twice if e.g. an element has duplicated class names
            if (candidate.order == previousOrder) {
                continue;
            }
            previousOrder = candidate.order;
            if (candidate.mediaMatches(deviceDescription)) {
                ruleSets.addAll(candidate.statement.getCssRuleSets(node, deviceDescription));
            }
        }
        return ruleSets;
    }

    void addStatements(List<CssStatement> statements) {
        addStatements(statements, Collections.<CssMediaRule>emptyList());
    }

    private void addStatements(List<CssStatement> statements, List<CssMediaRule> mediaRules) {
        for (CssStatement statement : statements) {
            addStatement(statement, mediaRules);
        }
    }

    private void addStatement(CssStatement statement, List<CssMediaRule> mediaRules) {
        // Exact class checks: subclasses may override the matching logic, so they are kept opaque
        if (statement.getClass() == CssRuleSet.class && isIndexableSelector(((CssRuleSet) statement).getSelector())) {
            addRuleSet((CssRuleSet) statement, mediaRules);
        } else if (statement.getClass() == CssMediaRule.class) {
            List<CssMediaRule> nestedMediaRules = new ArrayList<>(mediaRules);
            nestedMediaRules.add((CssMediaRule) statement);
            addNestedAtRuleBody((CssMediaRule) statement, nestedMediaRules);
        } else if (statement.getClass() == CssNestedAtRule.class) {
            addNestedAtRuleBody((CssNestedAtRule) statement, mediaRules);
        } else {
            opaqueEntries.add(new Entry(statement, entriesCount, mediaRules));
            entriesCount++;
        }
    }

    private void collectKeyedCandidates(IElementNode element, List<Entry> candidates) {
        if (element instanceof CssPseudoElementNode) {
            collectCandidatesFromBucket(pseudoElementBuckets,
                    ((CssPseudoElementNode) element).getPseudoElementName(), candidates);
            return;
        }
        // Id, class and tag selector items never match such nodes
        if (element instanceof ICustomElementNode || element instanceof IDocumentNode) {
            return;
        }
        collectCandidatesFromBucket(idBuckets, element.getAttribute(CommonAttributeConstants.ID), candidates);
        for (String className : CssClassSelectorItem.splitClassNames(
                element.getAttribute(CommonAttributeConstants.CLASS))) {
            collectCandidatesFromBucket(classBuckets, className, candidates);
        }
        collectCandidatesFromBucket(tagBuckets, element.name(), candidates);
        for (String attributeName : attributeNames) {
            String attributeValue = element.getAttribute(attributeName);
            if (attributeValue != null) {
                collectCandidatesFromBucket(attributeNameBuckets, attributeName, candidates);
                Map<String, List<Entry>> valueBuckets = attributeValueBuckets.get(attributeName);
                if (valueBuckets != null) {
                    collectCandidatesFromBucket(valueBuckets, attributeValue, candidates);
                }
            }
        }
    }

    private void addNestedAtRuleBody(CssNestedAtRule atRule, List<CssMediaRule> mediaRules) {
        addStatements(atRule.getStatements(), mediaRules);
    }

    private void addRuleSet(CssRuleSet ruleSet, List<CssMediaRule> mediaRules) {
        Entry entry = new Entry(ruleSet, entriesCount, mediaRules);
        entriesCount++;
        List<ICssSelectorItem> items = ((CssSelector) ruleSet.getSelector()).getSelectorItems();
        int compoundStart = items.size();
        while (compoundStart > 0 && !(items.get(compoundStart - 1) instanceof CssSeparatorSelectorItem)) {
            --compoundStart;
        }
        if (compoundStart < items.size()) {
            // iText assumes pseudo-element is the last item, so we do the same here.
            // If it changes, we'll have to change the way indexing happens here as well.
            ICssSelectorItem lastItem = items.get(items.size() - 1);
            if (lastItem.getClass() == CssPseudoElementSelectorItem.class) {
                // Such selector matches only pseudo-element nodes, other items of the compound are matched
                // against the parent of the pseudo-element node
                addToBucket(pseudoElementBuckets, ((CssPseudoElementSelectorItem) lastItem).getPseudoElementName(),
                        entry);
                return;
            }
            if (lastItem instanceof CssPseudoElementSelectorItem) {
                // Unknown pseudo-element selector item subclass, other items are still matched against the parent
                universalEntries.add(entry);
                return;
            }
        }
        String id = null;
        String className = null;
        String tagName = null;
        CssAttributeSelectorItem exactValueAttribute = null;
        CssAttributeSelectorItem otherAttribute = null;
        for (int i = compoundStart; i < items.size(); ++i) {
            ICssSelectorItem item = items.get(i);
            if (item.getClass() == CssIdSelectorItem.class) {
                id = ((CssIdSelectorItem) item).getId();
            } else if (item.getClass() == CssClassSelectorItem.class && className == null) {
                className = ((CssClassSelectorItem) item).getClassName();
            } else if (item.getClass() == CssTagSelectorItem.class && !((CssTagSelectorItem) item).isUniversal()) {
                tagName = ((CssTagSelectorItem) item).getTagName();
            } else if (item.getClass() == CssAttributeSelectorItem.class) {
                CssAttributeSelectorItem attributeItem = (CssAttributeSelectorItem) item;
                if (attributeItem.getValue() != null && attributeItem.getMatchSymbol() == 0) {
                    if (exactValueAttribute == null) {
                        exactValueAttribute = attributeItem;
                    }
                } else if (otherAttribute == null) {
                    otherAttribute = attributeItem;
                }
            }
        }
        if (id != null) {
            addToBucket(idBuckets, id, entry);
        } else if (className != null) {
            addToBucket(classBuckets, className, entry);
        } else if (exactValueAttribute != null) {
            addToAttributeValueBucket(exactValueAttribute.getProperty(), exactValueAttribute.getValue(), entry);
        } else if (tagName != null) {
            addToBucket(tagBuckets, tagName, entry);
        } else if (otherAttribute != null) {
            registerAttributeName(otherAttribute.getProperty());
            addToBucket(attributeNameBuckets, otherAttribute.getProperty(), entry);
        } else {
            universalEntries.add(entry);
        }
    }

    private void addToAttributeValueBucket(String attributeName, String value, Entry entry) {
        registerAttributeName(attributeName);
        Map<String, List<Entry>> valueBuckets = attributeValueBuckets.get(attributeName);
        if (valueBuckets == null) {
            valueBuckets = new HashMap<>();
            attributeValueBuckets.put(attributeName, valueBuckets);
        }
        addToBucket(valueBuckets, value, entry);
    }

    private void registerAttributeName(String attributeName) {
        attributeNames.add(attributeName);
    }

    private static boolean isIndexableSelector(ICssSelector selector) {
        return selector != null && selector.getClass() == CssSelector.class;
    }

    private static void addToBucket(Map<String, List<Entry>> buckets, String key, Entry entry) {
        List<Entry> bucket = buckets.get(key);
        if (bucket == null) {
            bucket = new ArrayList<>();
            buckets.put(key, bucket);
        }
        bucket.add(entry);
    }

    private static void collectCandidatesFromBucket(Map<String, List<Entry>> buckets, String key,
                                                    List<Entry> candidates) {
        if (key == null) {
            return;
        }
        List<Entry> bucket = buckets.get(key);
        if (bucket != null) {
            candidates.addAll(bucket);
        }
    }

    private static final class Entry {
        private final CssStatement statement;

        /**
         * Position of the statement in the style sheet, in depth-first order.
         */
        private final int order;

        /**
         * Media rules the statement is nested in, from the outermost one.
         */
        private final List<CssMediaRule> mediaRules;

        Entry(CssStatement statement, int order, List<CssMediaRule> mediaRules) {
            this.statement = statement;
            this.order = order;
            this.mediaRules = mediaRules;
        }

        boolean mediaMatches(MediaDeviceDescription deviceDescription) {
            for (CssMediaRule mediaRule : mediaRules) {
                if (!mediaRule.matchMediaDevice(deviceDescription)) {
                    return false;
                }
            }
            return true;
        }
    }

    private static final class EntryOrderComparator implements Comparator<Entry> {
        @Override
        public int compare(Entry o1, Entry o2) {
            return Integer.compare(o1.order, o2.order);
        }
    }
}
