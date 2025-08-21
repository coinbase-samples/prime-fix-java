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

    // Message Types
    public static final String MSG_TYPE_NEW = "D";        // New Order
    public static final String MSG_TYPE_STATUS = "H";     // Status
    public static final String MSG_TYPE_CANCEL = "F";     // Cancel
    public static final String MSG_TYPE_LOGON = "A";      // Logon
    public static final String MSG_TYPE_EXEC_REPORT = "8"; // Execution Report

    // Time Format
    public static final String FIX_TIME_FORMAT = "yyyyMMdd-HH:mm:ss.SSS";

    // Default Values
    public static final String DEFAULT_TARGET_COMP_ID = "COIN";

    // Order Types (User-facing)
    public static final String ORD_TYPE_LIMIT = "LIMIT";
    public static final String ORD_TYPE_MARKET = "MARKET";
    public static final String ORD_TYPE_VWAP = "VWAP";

    // Sides (User-facing)
    public static final String SIDE_BUY = "BUY";
    public static final String SIDE_SELL = "SELL";

    // Order Types (FIX Protocol)
    public static final char ORD_TYPE_LIMIT_FIX = OrdType.LIMIT;      // '2'
    public static final char ORD_TYPE_MARKET_FIX = OrdType.MARKET;    // '1'
    public static final char ORD_TYPE_VWAP_FIX = OrdType.LIMIT;       // '2' (VWAP uses limit type)

    // Time In Force
    public static final char TIME_IN_FORCE_DAY = TimeInForce.DAY;                    // '0'
    public static final char TIME_IN_FORCE_GTC = TimeInForce.GOOD_TILL_CANCEL;       // '1'
    public static final char TIME_IN_FORCE_IOC = TimeInForce.IMMEDIATE_OR_CANCEL;    // '3'
    public static final char TIME_IN_FORCE_GTD = TimeInForce.GOOD_TILL_DATE;         // '6'

    // Target Strategy
    public static final String TARGET_STRATEGY_LIMIT = "L";   // Limit strategy
    public static final String TARGET_STRATEGY_MARKET = "M";  // Market strategy
    public static final String TARGET_STRATEGY_VWAP = "V";    // VWAP strategy

    // Sides (FIX Protocol)
    public static final char SIDE_BUY_FIX = Side.BUY;   // '1'
    public static final char SIDE_SELL_FIX = Side.SELL; // '2'

    // FIX Tags
    public static final int TAG_ACCOUNT = Account.FIELD;                    // 1
    public static final int TAG_CL_ORD_ID = ClOrdID.FIELD;                 // 11
    public static final int TAG_ORDER_ID = OrderID.FIELD;                  // 37
    public static final int TAG_ORDER_QTY = OrderQty.FIELD;                // 38
    public static final int TAG_ORD_TYPE = OrdType.FIELD;                  // 40
    public static final int TAG_ORIG_CL_ORD_ID = OrigClOrdID.FIELD;        // 41
    public static final int TAG_PRICE = Price.FIELD;                       // 44
    public static final int TAG_EXEC_INST = ExecInst.FIELD;                // 18
    public static final int TAG_SENDER_COMP_ID = SenderCompID.FIELD;       // 49
    public static final int TAG_SENDING_TIME = SendingTime.FIELD;          // 52
    public static final int TAG_SIDE = Side.FIELD;                         // 54
    public static final int TAG_SYMBOL = Symbol.FIELD;                     // 55
    public static final int TAG_TARGET_COMP_ID = TargetCompID.FIELD;       // 56
    public static final int TAG_TIME_IN_FORCE = TimeInForce.FIELD;         // 59
    public static final int TAG_HMAC = 96;                                  // Custom HMAC field
    public static final int TAG_MSG_TYPE = MsgType.FIELD;                  // 35
    public static final int TAG_EXEC_TYPE = ExecType.FIELD;                // 150
    public static final int TAG_CASH_ORDER_QTY = CashOrderQty.FIELD;       // 152
    public static final int TAG_PASSWORD = Password.FIELD;                 // 554
    public static final int TAG_DROP_COPY_FLAG = 9406;                     // Custom drop copy flag
    public static final int TAG_ACCESS_KEY = 9407;                         // Custom access key
    public static final int TAG_START_TIME = EffectiveTime.FIELD;          // 168
    public static final int TAG_EXPIRE_TIME = ExpireTime.FIELD;            // 126
    public static final int TAG_PARTICIPATION_RATE = ParticipationRate.FIELD; // 849
    public static final int TAG_TARGET_STRATEGY = TargetStrategy.FIELD;    // 847

    // Quantity Types
    public static final String QTY_TYPE_BASE = "BASE";
    public static final String QTY_TYPE_QUOTE = "QUOTE";

    // Connection and timeout settings
    public static final int CONNECTION_TIMEOUT_SECONDS = 30;
    public static final int CONNECTION_RETRY_DELAY_MS = 1000;
    public static final int MAX_CONNECTION_ATTEMPTS = 30;

    // File paths
    public static final String ORDER_CACHE_FILE = "orders.json";

    private FixConstants() {
        // Utility class - prevent instantiation
    }
}