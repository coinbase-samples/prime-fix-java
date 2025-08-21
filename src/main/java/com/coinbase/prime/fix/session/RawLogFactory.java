/**
 * Copyright 2025-present Coinbase Global, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.coinbase.prime.fix.session;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;

public class RawLogFactory implements LogFactory {

    public Log create() {
        return new RawLog();
    }

    public Log create(SessionID sessionID) {
        return new RawLog(sessionID);
    }

    public static class RawLog implements Log {
        
        private static final Logger logger = LoggerFactory.getLogger(RawLog.class);
        private final SessionID sessionID;

        public RawLog() {
            this.sessionID = null;
        }

        public RawLog(SessionID sessionID) {
            this.sessionID = sessionID;
        }

        @Override
        public void onIncoming(String msg) {
            logger.info("INCOMING: {}", msg);
        }

        @Override
        public void onOutgoing(String msg) {
            logger.info("OUTGOING: {}", msg);
        }

        @Override
        public void onEvent(String text) {
            if (!text.contains("Sending") && !text.contains("Received")) {
                logger.info("Event: {}", text);
            }
        }

        @Override
        public void clear() {
            // No-op for console logging
        }

        @Override
        public void onErrorEvent(String text) {
            System.err.printf("Error: %s%n", text);
        }
    }
}