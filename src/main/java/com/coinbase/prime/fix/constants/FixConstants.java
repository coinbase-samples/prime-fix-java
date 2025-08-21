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

package com.coinbase.prime.fix.constants;

import quickfix.field.*;

public final class FixConstants {


    public static final String FIX_TIME_FORMAT = "yyyyMMdd-HH:mm:ss.SSS";

    public static final String DEFAULT_TARGET_COMP_ID = "COIN";

    public static final String ORD_TYPE_LIMIT = "LIMIT";
    public static final String ORD_TYPE_MARKET = "MARKET";
    public static final String ORD_TYPE_VWAP = "VWAP";

    public static final String SIDE_BUY = "BUY";
    public static final String SIDE_SELL = "SELL";


    public static final String TARGET_STRATEGY_LIMIT = "L";   // Limit strategy
    public static final String TARGET_STRATEGY_MARKET = "M";  // Market strategy
    public static final String TARGET_STRATEGY_VWAP = "V";    // VWAP strategy


    public static final int TAG_HMAC = 96;                                  // Custom HMAC field
    public static final int TAG_DROP_COPY_FLAG = 9406;                     // Custom drop copy flag
    public static final int TAG_ACCESS_KEY = 9407;                         // Custom access key

    public static final String QTY_TYPE_BASE = "BASE";
    public static final String QTY_TYPE_QUOTE = "QUOTE";

    public static final int CONNECTION_TIMEOUT_SECONDS = 30;
    public static final int CONNECTION_RETRY_DELAY_MS = 1000;
    public static final int MAX_CONNECTION_ATTEMPTS = 30;

    public static final String ORDER_CACHE_FILE = "orders.json";

    private FixConstants() {
    }
}