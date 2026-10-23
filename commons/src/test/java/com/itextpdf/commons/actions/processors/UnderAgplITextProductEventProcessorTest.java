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
package com.itextpdf.commons.actions.processors;

import com.itextpdf.commons.actions.AbstractProductFunctionalityITextEvent;
import com.itextpdf.commons.actions.ProductNameConstant;
import com.itextpdf.commons.actions.confirmations.ConfirmEvent;
import com.itextpdf.commons.actions.data.CommonsProductData;
import com.itextpdf.commons.actions.sequence.SequenceId;
import com.itextpdf.commons.ecosystem.ITextTestEvent;
import com.itextpdf.test.ExtendedITextTest;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("UnitTest")
public class UnderAgplITextProductEventProcessorTest extends ExtendedITextTest {

    @Test
    public void messageIsNotLoggedTest() {
        UnderAgplITextProductEventProcessor testProcessor = new UnderAgplITextProductEventProcessor(ProductNameConstant.ITEXT_CORE);
        ITextTestEvent e = new ITextTestEvent(new SequenceId(), CommonsProductData.getInstance(), null, "test event");
        Assertions.assertDoesNotThrow(() -> testProcessor.onEvent(new ConfirmEvent(e)));
    }

    @Test
    public void isFunctionalityAvailableTest() {
        UnderAgplITextProductEventProcessor processor = new UnderAgplITextProductEventProcessor("test product");
        Assertions.assertFalse(processor.isFunctionalityAvailable(new TestFunctionalityEvent()));
    }

    private static class TestFunctionalityEvent extends AbstractProductFunctionalityITextEvent {

        public TestFunctionalityEvent() {
            super(new SequenceId(), CommonsProductData.getInstance(), "test functionality", "test context");
        }

        @Override
        public String getFunctionalityName() {
            return "test functionality";
        }
    }
}
