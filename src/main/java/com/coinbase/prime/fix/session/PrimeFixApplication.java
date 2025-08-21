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

public class PrimeFixApplication implements Application, AutoCloseable {
    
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

    public PrimeFixApplication(com.coinbase.prime.fix.model.PrimeFixConfig config) {
        config.validate();
        
        this.apiKey = config.getAccessKey();
        this.apiSecret = config.getSigningKey();
        this.passphrase = config.getPassphrase();
        this.senderCompId = config.getSvcAccountId();
        this.targetCompId = config.getTargetCompId();
        this.portfolioId = config.getPortfolioId();
        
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
            logger.info("Order cache loaded successfully with {} entries", orders.size());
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
        try {
            String msgType = message.getHeader().getString(MsgType.FIELD);
            
            if (FixConstants.MSG_TYPE_NEW.equals(msgType)) {
                String clOrdId = FixUtils.getString(message, FixConstants.TAG_CL_ORD_ID);
                String symbol = FixUtils.getString(message, FixConstants.TAG_SYMBOL);
                String sideValue = FixUtils.getString(message, FixConstants.TAG_SIDE);
                String quantity = "";
                String quantityType = "";
                
                try {
                    quantity = String.valueOf(message.getDecimal(FixConstants.TAG_ORDER_QTY));
                    quantityType = FixConstants.QTY_TYPE_BASE;
                } catch (Exception e) {
                    try {
                        quantity = String.valueOf(message.getDecimal(FixConstants.TAG_CASH_ORDER_QTY));
                        quantityType = FixConstants.QTY_TYPE_QUOTE;
                    } catch (Exception e2) {
                        quantity = "0";
                        quantityType = FixConstants.QTY_TYPE_BASE; // default
                    }
                }

                String limitPrice = "";
                String orderType = FixConstants.ORD_TYPE_MARKET;
                try {
                    limitPrice = String.valueOf(message.getDecimal(FixConstants.TAG_PRICE));
                    orderType = FixConstants.ORD_TYPE_LIMIT;
                } catch (Exception e) {
                    try {
                        String strategy = FixUtils.getString(message, FixConstants.TAG_TARGET_STRATEGY);
                        if (FixConstants.TARGET_STRATEGY_VWAP.equals(strategy)) {
                            orderType = FixConstants.ORD_TYPE_VWAP;
                        }
                    } catch (Exception e2) {
                    }
                }

                String side = "1".equals(sideValue) ? FixConstants.SIDE_BUY : FixConstants.SIDE_SELL;

                OrderInfo orderInfo = new OrderInfo(clOrdId, "", side, symbol, quantity, limitPrice, quantityType, orderType);
                
                ordersLock.writeLock().lock();
                try {
                    orders.put(clOrdId, orderInfo);
                    orderCache.saveOrders(orders);
                    logger.info("⇡ cached new order {} ({} {} {} {})", clOrdId, side, symbol, quantity, quantityType);
                } finally {
                    ordersLock.writeLock().unlock();
                }
            }
        } catch (Exception e) {
            logger.error("Error processing outgoing message", e);
        }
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
        String clOrdId = FixUtils.getString(message, FixConstants.TAG_CL_ORD_ID);
        
        if (clOrdId == null || clOrdId.isEmpty()) {
            logger.warn("Ignoring execution report with missing ClOrdId");
            return;
        }
        
        String orderId = FixUtils.getString(message, FixConstants.TAG_ORDER_ID);

        ordersLock.writeLock().lock();
        try {
            OrderInfo existing = orders.get(clOrdId);
            
            if (existing != null && (orderId != null && !orderId.isEmpty())) {
                existing.setOrderId(orderId);
                orderCache.saveOrders(orders);
                logger.info("⇡ updated OrderId for {} -> {}", clOrdId, orderId);
            } else if (existing == null) {
                OrderInfo orderInfo = new OrderInfo();
                orderInfo.setClOrdId(clOrdId);
                orderInfo.setOrderId(orderId);
                orderInfo.setSide(FixUtils.getString(message, FixConstants.TAG_SIDE));
                orderInfo.setSymbol(FixUtils.getString(message, FixConstants.TAG_SYMBOL));
                orderInfo.setQuantity(FixUtils.getString(message, FixConstants.TAG_ORDER_QTY));
                orderInfo.setLimitPrice(FixUtils.getString(message, FixConstants.TAG_PRICE));

                // If OrderQty is empty, try CashOrderQty and set quantityType
                if (orderInfo.getQuantity() == null || orderInfo.getQuantity().isEmpty()) {
                    orderInfo.setQuantity(FixUtils.getString(message, FixConstants.TAG_CASH_ORDER_QTY));
                    orderInfo.setQuantityType(FixConstants.QTY_TYPE_QUOTE);
                } else {
                    orderInfo.setQuantityType(FixConstants.QTY_TYPE_BASE);
                }

                orders.put(clOrdId, orderInfo);
                orderCache.saveOrders(orders);
                logger.info("⇡ cached from exec report {} (OrderId {})", clOrdId, orderId);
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

    @Override
    public void close() {
        try {
            orderCache.saveOrders(orders);
            logger.info("Orders saved during application cleanup");
        } catch (Exception e) {
            logger.warn("Failed to save orders during cleanup: {}", e.getMessage());
        }
    }
}