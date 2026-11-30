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

import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.classic.spi.StackTraceElementProxy;
import ch.qos.logback.core.read.ListAppender;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.DynamicTestInvocationContext;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.slf4j.ILoggerFactory;
import org.slf4j.LoggerFactory;
import org.slf4j.helpers.SubstituteLoggerFactory;

public class LogListener implements BeforeTestExecutionCallback, AfterTestExecutionCallback, BeforeAllCallback,
        InvocationInterceptor {

    private static final String ROOT_ITEXT_PACKAGE = "com.itextpdf";
    private static final String ITEXT_LICENCING_PACKAGE = "com.itextpdf.licensing";
    private static final String ITEXT_ACTIONS_PACKAGE = "com.itextpdf.commons.actions.processors";
    private static final String TOKEN_ITEXT_LOGLEVEL = "ITEXT_SILENT_MODE";
    private static final String JUNIT_PARALLEL_ENABLED = "junit.jupiter.execution.parallel.enabled";

    private static final String DEFAULT_THREAD_ID = "1";
    // Shared by all the listener instances, because the appender is shared as well and has to tag the events
    // with the same owner id as the one used to check them.
    private static final AtomicBoolean threadsAware = new AtomicBoolean(false);

    // Tests which are currently between their before and after test execution callbacks.
    private static final Set<String> runningTests = ConcurrentHashMap.newKeySet();
    // Tests the current thread is logging for. It is a stack, because while a test waits for its forked tasks
    // (e.g. dynamic tests of a test factory) the fork join pool can run another test on the same thread.
    private static final ThreadLocal<Deque<String>> testsOfCurrentThread = ThreadLocal.withInitial(ArrayDeque::new);

    private static CustomListAppender<ILoggingEvent> listAppender;
    private static ILoggerFactory lc;

    public LogListener() {
        synchronized(LogListener.class) {
            if (listAppender == null) {
                String logLevel = getPropertyOrEnvironmentVariable(TOKEN_ITEXT_LOGLEVEL);
                listAppender = new CustomListAppender<>(parseSilentMode(logLevel));
                if (lc == null) {
                    lc = LoggerFactory.getILoggerFactory();
                    resetLoggingContext();
                }
                addAppenderToPackage();
                listAppender.start();
            }
        }
    }

    @Override
    public void beforeTestExecution(ExtensionContext extensionContext) {
        synchronized(LogListener.class) {
            String testId = extensionContext.getUniqueId();
            runningTests.add(testId);
            testsOfCurrentThread.get().push(testId);
            LogMessages logMessages = LoggerHelper.getTestAnnotation(extensionContext, LogMessages.class);
            if (logMessages != null) {
                Map<String, Boolean> expectedTemplates = new HashMap<>();
                LogMessage[] messages = logMessages.messages();
                for (LogMessage logMessage : messages) {
                    expectedTemplates.put(logMessage.messageTemplate(), logMessage.quietMode());
                }
                listAppender.setExpectedTemplates(expectedTemplates);
            }
        }
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        synchronized(LogListener.class) {
            try {
                checkLogMessages(context);
            } finally {
                testsOfCurrentThread.get().pop();
                runningTests.remove(context.getUniqueId());
            }
        }
    }

    @Override
    public void interceptDynamicTest(Invocation<Void> invocation, DynamicTestInvocationContext invocationContext,
            ExtensionContext extensionContext) throws Throwable {
        // A dynamic test can run on any thread of the pool, so its logs are attributed to the test factory
        // which created it and which checks them.
        String factoryId = findRunningTestId(extensionContext);
        if (factoryId == null) {
            invocation.proceed();
            return;
        }
        testsOfCurrentThread.get().push(factoryId);
        try {
            invocation.proceed();
        } finally {
            testsOfCurrentThread.get().pop();
        }
    }

    @Override
    public void beforeAll(ExtensionContext extensionContext) {
        boolean parallelEnabled = extensionContext.getConfigurationParameter(JUNIT_PARALLEL_ENABLED)
                .map(Boolean::parseBoolean).orElse(false);
        // Once enabled it is never disabled again, so that a test never changes thread id while it is running.
        if (parallelEnabled || extensionContext.getExecutionMode() == ExecutionMode.CONCURRENT) {
            threadsAware.set(true);
        }
    }

    private boolean parseSilentMode(String logLevel) {
        if (logLevel == null){
            return  false;
        }
        return logLevel.equalsIgnoreCase("TRUE");
    }

    private int contains(LogMessage loggingStatement) {
        int count = 0;
            List<ILoggingEvent> list = listAppender.list;
            for (ILoggingEvent event : list) {
                if (isLevelCompatible(loggingStatement.logLevel(), event.getLevel())
                        && LoggerHelper
                        .equalsMessageByTemplate(event.getFormattedMessage(), loggingStatement.messageTemplate())
                        && (event.getThreadName().equals(getLogOwnerId()))) {
                    count++;
                }
            }

        return count;
    }

    private static boolean isLevelCompatible(int logMessageLevel, Level eventLevel) {
        switch (logMessageLevel) {
            case LogLevelConstants.UNKNOWN:
                return eventLevel.isGreaterOrEqual(Level.WARN);
            case LogLevelConstants.ERROR:
                return eventLevel == Level.ERROR;
            case LogLevelConstants.WARN:
                return eventLevel == Level.WARN;
            case LogLevelConstants.INFO:
                return eventLevel == Level.INFO;
            case LogLevelConstants.DEBUG:
                return eventLevel == Level.DEBUG;
            default:
                return false;
        }
    }

    private int getSizeBy(String ownerId) {
        int nOfEvents = 0;
            for (ILoggingEvent iLoggingEvent : listAppender.list) {
                if (Objects.equals(iLoggingEvent.getThreadName(), ownerId)) {
                    nOfEvents++;
                }
            }

        return nOfEvents;
    }

    private void addAppenderToPackage() {
        org.slf4j.Logger logger = LoggerFactory.getLogger(ROOT_ITEXT_PACKAGE);
        if (logger instanceof Logger) {
            ((Logger) logger).addAppender(listAppender);
        }
    }

    private void resetLoggingContext() {
        if (lc instanceof LoggerContext) {
            ((LoggerContext) lc).reset();
        } else if (lc instanceof SubstituteLoggerFactory) {
            ((SubstituteLoggerFactory) lc).clear();
        }
    }

    private void checkLogMessages(ExtensionContext context) {
        LogMessages logMessages = LoggerHelper.getTestAnnotation(context, LogMessages.class);
        int checkedMessages = 0;
        List<ILoggingEvent> loggedMessages = new ArrayList<>(listAppender.list);
        if (logMessages != null) {
            LogMessage[] messages = logMessages.messages();
            for (LogMessage logMessage : messages) {
                int foundCount = contains(logMessage);
                if (foundCount != logMessage.count() && !logMessages.ignore() && !logMessage.ignore()) {
                    listAppender.clear();
                    LoggerHelper.failWrongMessageCount(logMessage.count(), foundCount, logMessage.messageTemplate(),
                            context, loggedMessages);
                } else {
                    checkedMessages += foundCount;
                }
            }
        }

        final int size = getSizeBy(getLogOwnerId());
        if (size > checkedMessages) {
            listAppender.clear();
            LoggerHelper.failWrongTotalCount(size, checkedMessages, context, loggedMessages);
        }
        listAppender.clear();
    }

    private static String getPropertyOrEnvironmentVariable(String name) {
        String s = System.getProperty(name);
        if (s == null) {
            s = System.getenv(name);
        }
        return s;
    }

    private static String findRunningTestId(ExtensionContext extensionContext) {
        ExtensionContext current = extensionContext.getParent().orElse(null);
        while (current != null) {
            if (runningTests.contains(current.getUniqueId())) {
                return current.getUniqueId();
            }
            current = current.getParent().orElse(null);
        }
        return null;
    }

    /**
     * Gets the id which tags the logged events and is used to look them up when checking a test.
     *
     * <p>
     * In parallel mode this is the id of the test the current thread is running, so that tests sharing a thread
     * or splitting their work over several threads still get their own messages. Threads which are not running
     * a test, e.g. threads started by a test itself, fall back to their thread id.
     *
     * @return the id of the owner of the events logged by the current thread
     */
    private static String getLogOwnerId() {
        if (!threadsAware.get()) {
            return DEFAULT_THREAD_ID;
        }
        Deque<String> tests = testsOfCurrentThread.get();
        if (tests.isEmpty()) {
            return String.valueOf(Thread.currentThread().getId());
        }
        return tests.peek();
    }

    private class CustomListAppender<E> extends ListAppender<ILoggingEvent> {
        // Log owner id - templates
        private Map<String, Map<String, Boolean>> expectedTemplates = new ConcurrentHashMap<>();
        private  final boolean runTestsInSilentMode;

        private CustomListAppender(boolean runTestsInSilentMode) {
            this.runTestsInSilentMode = runTestsInSilentMode;
        }

        public void setExpectedTemplates(Map<String, Boolean> expectedTemplates) {
            this.expectedTemplates.put(getLogOwnerId(), new HashMap<>(expectedTemplates));
        }

        public void clear() {
            String ownerId = getLogOwnerId();
            list.removeIf(next -> Objects.equals(next.getThreadName(), ownerId));
            expectedTemplates.remove(ownerId);
        }

        @Override
        protected void append(ILoggingEvent e) {
            String ownerId = getLogOwnerId();

            if(!isExpectedMessageQuiet(e.getMessage(), ownerId)){
                if (shouldPrintMessage(e)){
                    System.out.println(e.getLoggerName() + " " + e.getLevel() + " " + e.getMessage());
                }
            }
            printStackTraceIfAny(e);

            if (e.getLevel().isGreaterOrEqual(Level.WARN) || isExpectedMessage(e.getMessage(), ownerId)) {
                ((LoggingEvent) e).setThreadName(ownerId);
                synchronized(LogListener.class) {
                    this.list.add(e);
                }
            }
        }

        private boolean shouldPrintMessage(ILoggingEvent level) {
            //Those 2 if statements are when we rely on the logmessages being printed for certain tests
            if (level.getLoggerName().startsWith(ITEXT_LICENCING_PACKAGE)){
                return true;
            }
            if (level.getLoggerName().startsWith(ITEXT_ACTIONS_PACKAGE)){
                return true;
            }
            return !runTestsInSilentMode;
        }

        private boolean isExpectedMessage(String message, String ownerId) {
            if (message != null && expectedTemplates.containsKey(ownerId)) {
                for (String template : expectedTemplates.get(ownerId).keySet()) {
                    if (LoggerHelper.equalsMessageByTemplate(message, template)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean isExpectedMessageQuiet(String message, String ownerId) {
            if (message != null && expectedTemplates.containsKey(ownerId)) {
                for (String template : expectedTemplates.get(ownerId).keySet()) {
                    if (LoggerHelper.equalsMessageByTemplate(message, template) && expectedTemplates.get(ownerId).get(template)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private void printStackTraceIfAny(ILoggingEvent e) {
            IThrowableProxy throwableProxy = e.getThrowableProxy();
            if (throwableProxy != null) {
                System.out.println(throwableProxy.getMessage());
                for (StackTraceElementProxy el : throwableProxy.getStackTraceElementProxyArray()) {
                    System.out.println("\t" + el);
                }
            }
        }
    }
}
