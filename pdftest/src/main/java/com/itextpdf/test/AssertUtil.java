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
package com.itextpdf.test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assertions;
import org.opentest4j.AssertionFailedError;

/**
 * Utilities class for assertion operation.
 */
public class AssertUtil {
    private AssertUtil() {
        // Empty constructor
    }

    /**
     * Asserts that {@link Executor#execute()} method call doesn't produce any
     * {@link Exception} otherwise test will fail by throwing {@link AssertionError}.
     *
     * @param executor the instance of {@link Executor} whose
     * {@link Executor#execute()} method will be checked for exception throwing
     */
    public static void doesNotThrow(Executor executor) {
        try {
            executor.execute();
        } catch (Exception ex) {
            Assertions.fail(ex.getMessage());
        }
    }

    /**
     * Asserts that {@link Executor#execute()} method call doesn't produce any
     * {@link Exception} otherwise test will fail by throwing {@link AssertionError}.
     *
     * @param executor the instance of {@link Executor} whose
     * {@link Executor#execute()} method will be checked for exception throwing
     * @param message the identifying message for the {@link AssertionError} may be null
     */
    public static void doesNotThrow(Executor executor, String message) {
        try {
            executor.execute();
        } catch (Exception ex) {
            Assertions.fail(message);
        }
    }

    /**
     * Assert that the actual log message matches the expected message constant.
     *
     * @param messageConstant the expected message constant with placeholders for parameters
     * @param actual          the actual log message to be checked
     */
    public static void assertLogMessage(String messageConstant, String actual) {
        assertLogMessage(messageConstant, actual, false);
    }

    /**
     * Assert that the actual log message matches the expected message constant.
     *
     * @param messageConstant the expected message constant with placeholders for parameters
     * @param actual          the actual log message to be checked
     * @param params          the values to complete the message
     */
    public static void assertLogMessage(String messageConstant, String actual, Object... params) {
        String expectedResult = messageConstant;
        for (int i = 0; i < params.length; i++) {
            expectedResult = expectedResult.replace("{" + i + "}", params[i].toString());
        }
        Assertions.assertEquals(expectedResult, actual, "Expected message to match: "
                + expectedResult + ", but was: " + actual);
    }

    /**
     * Assert that the actual log message matches the expected message constant,
     * allowing for empty parameters if specified.
     *
     * @param messageConstant      the expected message constant with placeholders for parameters
     * @param actual               the actual log messageto be checked
     * @param allowEmptyParameters whether to allow empty parameters in the actual log message
     */
    public static void assertLogMessage(String messageConstant, String actual, boolean allowEmptyParameters) {
        char wildcard = '+';
        if (allowEmptyParameters) {
            wildcard = '*';
        }
        Matcher placeholders = Pattern.compile("\\{\\d+\\}").matcher(messageConstant);
        StringBuilder regexBuilder = new StringBuilder();
        int start = 0;
        while (placeholders.find()) {
            regexBuilder.append(Pattern.quote(messageConstant.substring(start, placeholders.start())));
            regexBuilder.append('.').append(wildcard).append('?');
            start = placeholders.end();
        }
        regexBuilder.append(Pattern.quote(messageConstant.substring(start)));
        String pattern = regexBuilder.toString();
        Pattern regex = Pattern.compile(pattern);
        if (!regex.matcher(actual).matches()) {
            throw new AssertionFailedError("Expected message to match pattern: " + pattern +
                    ", but was: " + actual);
        }
    }
}
