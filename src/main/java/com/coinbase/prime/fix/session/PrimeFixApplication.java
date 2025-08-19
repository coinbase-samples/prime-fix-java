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

import com.coinbase.prime.fix.builder.MessageBuilder;
import com.coinbase.prime.fix.constants.FixConstants;
import com.coinbase.prime.fix.model.OrderInfo;
import com.coinbase.prime.fix.utils.FixUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;
import quickfix.field.MsgType;
import quickfix.field.SendingTime;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class PrimeFixApplication implements Application {
    
    private static final Logger logger = LoggerFactory.getLogger(PrimeFixApplication.class);
    private static final SimpleDateFormat FIX_DATE_FORMAT;
    
    static {
        FIX_DATE_FORMAT = new SimpleDateFormat(FixConstants.FIX_TIME_FORMAT);
        FIX_DATE_FORMAT.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    private final String apiKey;
    private final String apiSecret;
    private final String passphrase;
    private final String senderCompId;
    private final String targetCompId;
    private final String portfolioId;

    private SessionID sessionId;
    private final ConcurrentHashMap<String, OrderInfo> orders;
    private final ReadWriteLock ordersLock;
    private final OrderCache orderCache;

    public PrimeFixApplication(String apiKey, String apiSecret, String passphrase,
                              String senderCompId, String targetCompId, String portfolioId) {
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
        this.passphrase = passphrase;
        this.senderCompId = senderCompId;
        this.targetCompId = targetCompId;
        this.portfolioId = portfolioId;
        
        this.orders = new ConcurrentHashMap<>();
        this.ordersLock = new ReentrantReadWriteLock();
        this.orderCache = new OrderCache();
    }

    @Override
    public void onCreate(SessionID sessionId) {
        this.sessionId = sessionId;
        logger.info("Session created: {}", sessionId);
    }

    @Override
    public void onLogon(SessionID sessionId) {
        this.sessionId = sessionId;
        logger.info("✓ FIX logon {}", sessionId);
        
        try {
            orderCache.loadOrders(orders);
            logger.info("Loaded cached orders");
        } catch (Exception e) {
            logger.warn("Failed to load order cache: {}", e.getMessage());
        }
        
        System.out.println("Commands: new, status, cancel, list, version, exit");
    }

    @Override
    public void onLogout(SessionID sessionId) {
        logger.info("Logout {}", sessionId);
    }

    @Override
    public void fromAdmin(Message message, SessionID sessionId) throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, RejectLogon {
        // Handle administrative messages - keep this simple to avoid auth issues
    }

    @Override
    public void toAdmin(Message message, SessionID sessionId) {
        try {
            String msgType = message.getHeader().getString(MsgType.FIELD);
            if (FixConstants.MSG_TYPE_LOGON.equals(msgType)) {
                // Use the SendingTime that QuickFIX already set in the header
                String timestamp = message.getHeader().getString(SendingTime.FIELD);
                MessageBuilder.buildLogon(message, timestamp, apiKey, apiSecret, 
                                        passphrase, targetCompId, portfolioId);
            }
        } catch (FieldNotFound e) {
            logger.error("Error processing admin message", e);
        }
    }

    @Override
    public void toApp(Message message, SessionID sessionId) throws DoNotSend {
    }

    @Override
    public void fromApp(Message message, SessionID sessionId) throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, UnsupportedMessageType {
        try {
            String msgType = message.getHeader().getString(MsgType.FIELD);
            if (FixConstants.MSG_TYPE_EXEC_REPORT.equals(msgType)) {
                handleExecutionReport(message);
            }
        } catch (Exception e) {
            logger.warn("Error processing application message, ignoring: {}", e.getMessage());
        }
    }

    private void handleExecutionReport(Message message) {
        OrderInfo orderInfo = new OrderInfo();
        orderInfo.setClOrdId(FixUtils.getString(message, FixConstants.TAG_CL_ORD_ID));
        orderInfo.setOrderId(FixUtils.getString(message, FixConstants.TAG_ORDER_ID));
        orderInfo.setSide(FixUtils.getString(message, FixConstants.TAG_SIDE));
        orderInfo.setSymbol(FixUtils.getString(message, FixConstants.TAG_SYMBOL));
        orderInfo.setQuantity(FixUtils.getString(message, FixConstants.TAG_ORDER_QTY));
        orderInfo.setLimitPrice(FixUtils.getString(message, FixConstants.TAG_PRICE));

        // If OrderQty is empty, try CashOrderQty
        if (orderInfo.getQuantity() == null || orderInfo.getQuantity().isEmpty()) {
            orderInfo.setQuantity(FixUtils.getString(message, FixConstants.TAG_CASH_ORDER_QTY));
        }

        if (orderInfo.getClOrdId() == null || orderInfo.getClOrdId().isEmpty()) {
            return;
        }

        ordersLock.writeLock().lock();
        try {
            OrderInfo existing = orders.get(orderInfo.getClOrdId());
            boolean shouldUpdate = existing == null || 
                                 (existing.getOrderId() == null || existing.getOrderId().isEmpty()) && 
                                 (orderInfo.getOrderId() != null && !orderInfo.getOrderId().isEmpty());

            if (shouldUpdate) {
                if (orderInfo.getOrderId() == null || orderInfo.getOrderId().isEmpty()) {
                    if (existing != null) {
                        orderInfo.setOrderId(existing.getOrderId());
                    }
                }
                orders.put(orderInfo.getClOrdId(), orderInfo);
                orderCache.saveOrders(orders);
                logger.info("⇡ cached/updated {} (OrderId {})", orderInfo.getClOrdId(), orderInfo.getOrderId());
            }
        } catch (Exception e) {
            logger.error("Error handling execution report", e);
        } finally {
            ordersLock.writeLock().unlock();
        }
    }

    public SessionID getSessionId() {
        return sessionId;
    }

    public ConcurrentHashMap<String, OrderInfo> getOrders() {
        return orders;
    }

    public ReadWriteLock getOrdersLock() {
        return ordersLock;
    }

    public String getSenderCompId() {
        return senderCompId;
    }

    public String getTargetCompId() {
        return targetCompId;
    }

    public String getPortfolioId() {
        return portfolioId;
    }
}