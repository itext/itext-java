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

import com.itextpdf.commons.actions.processors.AbstractITextProductEventProcessor;
import com.itextpdf.commons.actions.processors.ITextProductEventProcessor;
import com.itextpdf.commons.actions.sequence.SequenceId;
import com.itextpdf.commons.datastructures.Tuple2;
import com.itextpdf.commons.logs.CommonsLogMessageConstant;
import com.itextpdf.commons.logs.LazyLogger;
import com.itextpdf.commons.utils.MessageFormatUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The class that verifies the product functionality. Only for internal usage.
 */
public final class ProductFunctionalityVerifier implements IEventHandler {
    private static final LazyLogger LOGGER = new LazyLogger(ProductFunctionalityVerifier.class);

    private final Object lock = new Object();
    private final WeakHashMap<SequenceId, VerificationResult> verificationResultMap = new WeakHashMap<>();

    @Override
    public void onEvent(IEvent event) {
        if (event instanceof AbstractProductFunctionalityITextEvent) {
            final AbstractProductFunctionalityITextEvent fEvent = (AbstractProductFunctionalityITextEvent) event;
            final SequenceId sequenceId = fEvent.getSequenceId();
            if (sequenceId != null) {
                final ITextProductEventProcessor iActiveProcessor = ProductEventHandler.INSTANCE.getActiveProcessor(
                        fEvent.getProductName());
                // TODO DEVSIX-8808 add isFunctionalityAvailable into ITextProductEventProcessor
                final AbstractITextProductEventProcessor activeProcessor =
                        iActiveProcessor instanceof AbstractITextProductEventProcessor ?
                                (AbstractITextProductEventProcessor) iActiveProcessor : null;
                final boolean isVerified = activeProcessor != null && activeProcessor.isFunctionalityAvailable(fEvent);
                synchronized (lock) {
                    if (verificationResultMap.containsKey(sequenceId)) {
                        verificationResultMap.get(sequenceId)
                                .addResult(isVerified, fEvent);
                    } else {
                        verificationResultMap.put(sequenceId, new VerificationResult(isVerified, fEvent));
                    }
                }
            }
        }
    }

    /**
     * Returns a verification result for the functionality associated with the passed {@link SequenceId}.
     *
     * @param sequenceId is an identifier for the functionality
     *
     * @return {@code true} if the functionality is verified, {@code false} if the functionality is not verified,
     * and {@code null} if the functionality is not processed yet
     */
    public Boolean isVerified(SequenceId sequenceId) {
        synchronized (lock) {
            if (verificationResultMap.containsKey(sequenceId)) {
                final VerificationResult verificationResult = verificationResultMap.get(sequenceId);
                verificationResult.logMessages();
                return verificationResult.isVerified();
            }
            return null;
        }
    }

    private static class VerificationResult {
        private boolean isVerifiedResult = true;
        private final Set<Tuple2<String, String>> messages = new HashSet<>();

        VerificationResult(boolean isVerified, AbstractProductFunctionalityITextEvent fEvent) {
            addResult(isVerified, fEvent);
        }

        void addResult(boolean isVerified, AbstractProductFunctionalityITextEvent fEvent) {
            this.isVerifiedResult &= isVerified;
            if (!isVerified) {
                this.messages.add(new Tuple2<>(fEvent.getFunctionalityName(), fEvent.getFunctionalityInformation()));
            }
        }

        boolean isVerified() {
            return isVerifiedResult;
        }

        void logMessages() {
            for (Tuple2<String, String> message : messages) {
                LOGGER.warn(() -> MessageFormatUtil.format(CommonsLogMessageConstant.FUNCTIONALITY_IS_NOT_SUPPORTED,
                        message.getFirst(), message.getSecond()));
            }
            messages.clear();
        }
    }
}
