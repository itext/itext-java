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
package com.itextpdf.styledxmlparser.css.selector.item;

import com.itextpdf.commons.utils.MessageFormatUtil;
import com.itextpdf.styledxmlparser.node.ICustomElementNode;
import com.itextpdf.styledxmlparser.node.IDocumentNode;
import com.itextpdf.styledxmlparser.node.IElementNode;
import com.itextpdf.styledxmlparser.node.INode;

import java.util.regex.Pattern;

/**
 * {@link ICssSelectorItem} implementation for attribute selectors.
 */
public class CssAttributeSelectorItem implements ICssSelectorItem {

    /**
     * Special characters that needs to be escaped when used as literal value in a pattern.
     * White space and '#' characters are included as they are dotnet special characters.
     * Java allows to escape such (but not all) non-special characters and treats them as literal value.
     */
    static final String SPECIAL_CHARACTERS = "\\[]/^$.|?*+(){}# \t\n\r" +
            "\u000B\u000C\u001C\u001D\u001E\u001F\u00A0\u1680\u2000\u2001\u2002\u2003" +
            "\u2004\u2005\u2006\u2007\u2008\u2009\u200A\u2028\u2029\u202F\u205F\u3000";

    /** The property. */
    private String property;

    /** The match symbol. */
    private char matchSymbol = (char)0;

    /** The value. */
    private String value = null;

    /**
     * Creates a new {@link CssAttributeSelectorItem} instance.
     *
     * @param attrSelector the attribute
     */
    public CssAttributeSelectorItem(String attrSelector) {
        int indexOfEqual = attrSelector.indexOf('=');
        if (indexOfEqual == -1) {
            property = attrSelector.substring(1, attrSelector.length() - 1);
        } else {
            if (attrSelector.charAt(indexOfEqual + 1) == '"' || attrSelector.charAt(indexOfEqual + 1) == '\'') {
                value = attrSelector.substring(indexOfEqual + 2, attrSelector.length() - 2);
            } else {
                value = attrSelector.substring(indexOfEqual + 1, attrSelector.length() - 1);
            }
            matchSymbol = attrSelector.charAt(indexOfEqual - 1);
            if ("~^$*|".indexOf(matchSymbol) == -1) {
                matchSymbol = 0;
                property = attrSelector.substring(1, indexOfEqual);
            } else {
                property = attrSelector.substring(1, indexOfEqual - 1);
            }
        }
    }

    /**
     * Gets the name of the attribute this selector item checks.
     *
     * @return the attribute name
     */
    public String getProperty() {
        return property;
    }

    /**
     * Gets the match symbol of this selector item, e.g. {@code ^} for {@code [attr^=value]}.
     *
     * @return the match symbol, or {@code 0} for the exact match {@code [attr=value]} and the presence check
     * {@code [attr]}
     */
    public char getMatchSymbol() {
        return matchSymbol;
    }

    /**
     * Gets the value the attribute value is matched against.
     *
     * @return the value, or {@code null} for the presence check {@code [attr]}
     */
    public String getValue() {
        return value;
    }

    /* (non-Javadoc)
     * @see com.itextpdf.styledxmlparser.css.selector.item.ICssSelectorItem#getSpecificity()
     */
    @Override
    public int getSpecificity() {
        return CssSpecificityConstants.CLASS_SPECIFICITY;
    }

    /* (non-Javadoc)
     * @see com.itextpdf.styledxmlparser.css.selector.item.ICssSelectorItem#matches(com.itextpdf.styledxmlparser.html.node.INode)
     */
    @Override
    public boolean matches(INode node) {
        if (!(node instanceof IElementNode) || node instanceof ICustomElementNode || node instanceof IDocumentNode) {
            return false;
        }
        IElementNode element = (IElementNode) node;
        String attributeValue = element.getAttribute(property);
        if (attributeValue == null) {
            return false;
        }
        if (value == null) {
            return true;
        } else {
            switch (matchSymbol) {
                case (char)0:
                    return value.equals(attributeValue);
                case '|':
                    return value.length() > 0 && attributeValue.startsWith(value) && (attributeValue.length() == value.length() || attributeValue.charAt(value.length()) == '-');
                case '^':
                    return value.length() > 0 && attributeValue.startsWith(value);
                case '$':
                    return value.length() > 0 && attributeValue.endsWith(value);
                case '~':
                    String literalValue = escapeSpecialCharacters(value);
                    String pattern = MessageFormatUtil.format("(^{0}\\s+)|(\\s+{1}\\s+)|(\\s+{2}$)", literalValue,
                            literalValue, literalValue);
                    return Pattern.compile(pattern).matcher(attributeValue).matches();
                case '*':
                    return value.length() > 0 && attributeValue.contains(value);
                default:
                    return false;
            }
        }
    }

    /**
     * Escapes special characters determined by {@link #SPECIAL_CHARACTERS} in provided {@link String}
     * in order to be used as literal value in a pattern.
     * Note that special characters contain white space and '#' characters to match dotnet special characters.
     * Java allows to escape such (but not all) non-special characters and treats them as literal characters.
     *
     * @param input String to escape special characters in
     *
     * @return string with special characters escaped
     */
    public static String escapeSpecialCharacters(String input) {
        int firstEscapeIndex = -1;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (isSpecialCharacter(c)) {
                firstEscapeIndex = i;
                break;
            }
        }

        if (firstEscapeIndex == -1) {
            return input;
        }

        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(input, 0, firstEscapeIndex);

        for (int i = firstEscapeIndex; i < input.length(); ++i) {
            char c = input.charAt(i);
            if (isSpecialCharacter(c)) {
                stringBuilder.append('\\');
            }

            stringBuilder.append(c);
        }

        return stringBuilder.toString();
    }

    private static boolean isSpecialCharacter(char c) {
        return SPECIAL_CHARACTERS.indexOf(c) != -1;
    }

    /* (non-Javadoc)
     * @see java.lang.Object#toString()
     */
    @Override
    public String toString() {
        if (value == null) {
            return MessageFormatUtil.format("[{0}]", property);
        } else {
            return MessageFormatUtil.format("[{0}{1}=\"{2}\"]", property, matchSymbol == 0 ? "" : String.valueOf(matchSymbol), value);
        }
    }
}
