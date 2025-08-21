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

package com.coinbase.prime.fix.builder;

import com.coinbase.prime.fix.constants.FixConstants;
import com.coinbase.prime.fix.model.OrderInfo;
import com.coinbase.prime.fix.utils.FixUtils;
import quickfix.Message;
import quickfix.StringField;
import quickfix.field.*;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.TimeZone;

public final class MessageBuilder {

    private static final SimpleDateFormat FIX_DATE_FORMAT;
    
    static {
        FIX_DATE_FORMAT = new SimpleDateFormat(FixConstants.FIX_TIME_FORMAT);
        FIX_DATE_FORMAT.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    public static Message buildNewOrderSingle(String symbol, String ordType, String side, 
                                            String qtyType, String qty, String price, 
                                            String portfolioId, String senderCompId,
                                            String targetCompId, String... vwapParams) 
                                            throws IllegalArgumentException {
        
        Message message = new Message();
        
        message.getHeader().setField(new MsgType(FixConstants.MSG_TYPE_NEW));
        message.getHeader().setField(new SenderCompID(senderCompId));
        message.getHeader().setField(new TargetCompID(targetCompId));
        message.getHeader().setField(new SendingTime());

        String clOrdId = FixUtils.generateClOrdId();
        
        message.setField(new Account(portfolioId));
        message.setField(new ClOrdID(clOrdId));
        message.setField(new Symbol(symbol));

        // Set quantity based on user preference (BASE or QUOTE)
        if (FixConstants.QTY_TYPE_BASE.equalsIgnoreCase(qtyType)) {
            message.setField(new OrderQty(Double.parseDouble(qty)));
        } else { // Default to QUOTE
            message.setField(new CashOrderQty(Double.parseDouble(qty)));
        }

        if (FixConstants.ORD_TYPE_LIMIT.equalsIgnoreCase(ordType)) {
            message.setField(new OrdType(FixConstants.ORD_TYPE_LIMIT_FIX));
            message.setField(new TimeInForce(FixConstants.TIME_IN_FORCE_GTC));
            message.setField(new Price(Double.parseDouble(price)));
            message.setField(new StringField(FixConstants.TAG_TARGET_STRATEGY, FixConstants.TARGET_STRATEGY_LIMIT));
            
        } else if (FixConstants.ORD_TYPE_VWAP.equalsIgnoreCase(ordType)) {
            message.setField(new OrdType(FixConstants.ORD_TYPE_VWAP_FIX));
            message.setField(new TimeInForce(FixConstants.TIME_IN_FORCE_GTD));
            message.setField(new Price(Double.parseDouble(price)));
            message.setField(new StringField(FixConstants.TAG_TARGET_STRATEGY, FixConstants.TARGET_STRATEGY_VWAP));

            if (vwapParams.length > 0 && !vwapParams[0].isEmpty()) {
                String startTimeStr = parseTimeParameter(vwapParams[0]);
                message.setField(new StringField(FixConstants.TAG_START_TIME, startTimeStr));
            }

            boolean hasParticipationRate = vwapParams.length > 1 && !vwapParams[1].isEmpty();
            boolean hasExpireTime = vwapParams.length > 2 && !vwapParams[2].isEmpty();

            if (hasParticipationRate) {
                message.setField(new StringField(FixConstants.TAG_PARTICIPATION_RATE, vwapParams[1]));
            }
            
            if (hasExpireTime) {
                String expireTimeStr = parseTimeParameter(vwapParams[2]);
                message.setField(new StringField(FixConstants.TAG_EXPIRE_TIME, expireTimeStr));
            } else {
                throw new IllegalArgumentException("Expire time is required for VWAP orders");
            }
            
        } else { // Market order
            message.setField(new OrdType(FixConstants.ORD_TYPE_MARKET_FIX));
            message.setField(new TimeInForce(FixConstants.TIME_IN_FORCE_IOC));
            message.setField(new StringField(FixConstants.TAG_TARGET_STRATEGY, FixConstants.TARGET_STRATEGY_MARKET));
        }

        if (FixConstants.SIDE_BUY.equalsIgnoreCase(side)) {
            message.setField(new Side(FixConstants.SIDE_BUY_FIX));
        } else {
            message.setField(new Side(FixConstants.SIDE_SELL_FIX));
        }

        return message;
    }

    public static Message buildOrderStatusRequest(String clOrdId, String orderId, 
                                                String side, String symbol,
                                                String senderCompId, String targetCompId) {
        Message message = new Message();
        
        message.getHeader().setField(new MsgType(FixConstants.MSG_TYPE_STATUS));
        message.getHeader().setField(new SenderCompID(senderCompId));
        message.getHeader().setField(new TargetCompID(targetCompId));
        message.getHeader().setField(new SendingTime());

        message.setField(new ClOrdID(clOrdId));
        message.setField(new OrderID(orderId));
        message.setField(new Side(side.charAt(0)));
        message.setField(new Symbol(symbol));

        return message;
    }

    public static Message buildOrderCancelRequest(OrderInfo orderInfo, String portfolioId,
                                                String senderCompId, String targetCompId) {
        Message message = new Message();
        
        message.getHeader().setField(new MsgType(FixConstants.MSG_TYPE_CANCEL));
        message.getHeader().setField(new SenderCompID(senderCompId));
        message.getHeader().setField(new TargetCompID(targetCompId));
        message.getHeader().setField(new SendingTime());

        String cancelClOrdId = FixUtils.generateCancelClOrdId();
        
        message.setField(new Account(portfolioId));
        message.setField(new ClOrdID(cancelClOrdId));
        message.setField(new OrigClOrdID(orderInfo.getClOrdId()));
        message.setField(new OrderID(orderInfo.getOrderId()));
        
        if (FixConstants.QTY_TYPE_QUOTE.equals(orderInfo.getQuantityType())) {
            message.setField(new CashOrderQty(Double.parseDouble(orderInfo.getQuantity())));
        } else {
            message.setField(new OrderQty(Double.parseDouble(orderInfo.getQuantity())));
        }
        
        char sideChar;
        if (FixConstants.SIDE_BUY.equals(orderInfo.getSide())) {
            sideChar = FixConstants.SIDE_BUY_FIX;
        } else if (FixConstants.SIDE_SELL.equals(orderInfo.getSide())) {
            sideChar = FixConstants.SIDE_SELL_FIX;
        } else {
            sideChar = orderInfo.getSide().charAt(0);
        }
        message.setField(new Side(sideChar));
        message.setField(new Symbol(orderInfo.getSymbol()));

        return message;
    }

    public static void buildLogon(Message message, String timestamp, String apiKey, 
                                String apiSecret, String passphrase, String targetCompId, 
                                String portfolioId) {
        
        String signature = FixUtils.sign(timestamp, FixConstants.MSG_TYPE_LOGON, "1", 
                                       apiKey, targetCompId, passphrase, apiSecret);

        message.setField(new Account(portfolioId));
        message.setField(new StringField(FixConstants.TAG_HMAC, signature));
        message.setField(new Password(passphrase));
        message.setField(new StringField(FixConstants.TAG_DROP_COPY_FLAG, "Y"));
        message.setField(new StringField(FixConstants.TAG_ACCESS_KEY, apiKey));
    }

    private static String parseTimeParameter(String timeParam) {
        try {
            Instant instant = Instant.from(DateTimeFormatter.ISO_INSTANT.parse(timeParam));
            return FIX_DATE_FORMAT.format(Date.from(instant));
        } catch (DateTimeParseException e) {
            return timeParam;
        }
    }

    private MessageBuilder() {
    }
}