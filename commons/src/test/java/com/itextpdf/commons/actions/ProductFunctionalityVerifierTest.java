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
package com.itextpdf.commons.actions;

import com.itextpdf.commons.actions.data.CommonsProductData;
import com.itextpdf.commons.actions.processors.AbstractITextProductEventProcessor;
import com.itextpdf.commons.actions.sequence.SequenceId;
import com.itextpdf.commons.logs.CommonsLogMessageConstant;
import com.itextpdf.test.ExtendedITextTest;
import com.itextpdf.test.LogLevelConstants;
import com.itextpdf.test.annotations.LogMessage;
import com.itextpdf.test.annotations.LogMessages;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class ProductFunctionalityVerifierTest extends ExtendedITextTest {
    @BeforeEach
    public void beforeEach() {
        ProductEventHandler.INSTANCE.clearProcessors();
    }

    @AfterEach
    public void afterEach() {
        ProductEventHandler.INSTANCE.clearProcessors();
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = CommonsLogMessageConstant.FUNCTIONALITY_IS_NOT_SUPPORTED, logLevel = LogLevelConstants.WARN)
    })
    public void noProcessorIsVerifiedTest() {
        ProductFunctionalityVerifier verifier = new ProductFunctionalityVerifier();

        SequenceId sequenceId = new SequenceId();
        Assertions.assertNull(verifier.isVerified(sequenceId));
        TestFunctionalityEvent event = new TestFunctionalityEvent(sequenceId);
        verifier.onEvent(event);
        Assertions.assertFalse(verifier.isVerified(sequenceId));
    }

    @Test
    @LogMessages(messages = {
            @LogMessage(messageTemplate = CommonsLogMessageConstant.FUNCTIONALITY_IS_NOT_SUPPORTED, logLevel = LogLevelConstants.WARN)
    })
    public void processorFuncNotAvailableIsVerifiedTest() {
        ProductEventHandler handler = ProductEventHandler.INSTANCE;
        handler.addProcessor(new TestCommonsProductProcessor(false));

        ProductFunctionalityVerifier verifier = new ProductFunctionalityVerifier();

        SequenceId sequenceId = new SequenceId();
        Assertions.assertNull(verifier.isVerified(sequenceId));
        TestFunctionalityEvent event = new TestFunctionalityEvent(sequenceId);
        Assertions.assertNotNull(ProductEventHandler.INSTANCE.getActiveProcessor(event.getProductName()));
        verifier.onEvent(event);
        Assertions.assertFalse(verifier.isVerified(sequenceId));
    }

    @Test
    public void processorFuncAvailableIsVerifiedTest() {
        ProductEventHandler handler = ProductEventHandler.INSTANCE;
        handler.addProcessor(new TestCommonsProductProcessor(true));

        ProductFunctionalityVerifier verifier = new ProductFunctionalityVerifier();

        SequenceId sequenceId = new SequenceId();
        Assertions.assertNull(verifier.isVerified(sequenceId));
        TestFunctionalityEvent event = new TestFunctionalityEvent(sequenceId);
        Assertions.assertNotNull(ProductEventHandler.INSTANCE.getActiveProcessor(event.getProductName()));
        verifier.onEvent(event);
        Assertions.assertTrue(verifier.isVerified(sequenceId));
    }

    private static class TestFunctionalityEvent extends AbstractProductFunctionalityITextEvent {
        public TestFunctionalityEvent(SequenceId sequenceId) {
            super(sequenceId, CommonsProductData.getInstance(), "test functionality", "test context");
        }
    }

    private static class TestCommonsProductProcessor extends AbstractITextProductEventProcessor {
        private final boolean isFuncAvailable;

        public TestCommonsProductProcessor(boolean isFuncAvailable) {
            super(CommonsProductData.getInstance().getProductName());
            this.isFuncAvailable = isFuncAvailable;
        }

        @Override
        public void onEvent(AbstractProductProcessITextEvent event) {

        }

        @Override
        public boolean isFunctionalityAvailable(AbstractProductFunctionalityITextEvent fEvent) {
            return isFuncAvailable;
        }

        @Override
        public String getUsageType() {
            return "some usage";
        }
    }
}
