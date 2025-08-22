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

package com.coinbase.prime.fix.repl;

import com.coinbase.prime.fix.builder.MessageBuilder;
import com.coinbase.prime.fix.constants.FixConstants;
import com.coinbase.prime.fix.model.OrderInfo;
import com.coinbase.prime.fix.session.PrimeFixApplication;
import com.coinbase.prime.fix.utils.FixUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.Message;
import quickfix.Session;

import java.util.Arrays;
import java.util.HashMap;

public class CommandHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(CommandHandler.class);
    
    private static final int COMMAND_INDEX = 0;
    
    private static final int NEW_SYMBOL_INDEX = 1;
    private static final int NEW_ORD_TYPE_INDEX = 2;
    private static final int NEW_SIDE_INDEX = 3;
    private static final int NEW_QTY_TYPE_INDEX = 4;
    private static final int NEW_QTY_INDEX = 5;
    private static final int NEW_PRICE_INDEX = 6;
    
    private static final int STATUS_CL_ORD_ID_INDEX = 1;
    private static final int STATUS_ORDER_ID_INDEX = 2;
    private static final int STATUS_SIDE_INDEX = 3;
    private static final int STATUS_SYMBOL_INDEX = 4;
    
    private static final int CANCEL_CL_ORD_ID_INDEX = 1;
    
    private final PrimeFixApplication application;

    public CommandHandler(PrimeFixApplication application) {
        this.application = application;
    }

    public void handleNewOrder(String[] parts) {
        if (parts.length < 6) {
            logger.error("error: insufficient arguments");
            logger.info("usage: new <symbol> <MARKET|LIMIT|VWAP> <BUY|SELL> <BASE|QUOTE> <qty> [price] [start_time] [participation_rate] [expire_time]");
            return;
        }

        String symbol = parts[NEW_SYMBOL_INDEX],
               ordType = parts[NEW_ORD_TYPE_INDEX].toUpperCase(),
               side = parts[NEW_SIDE_INDEX].toUpperCase(),
               qtyType = parts[NEW_QTY_TYPE_INDEX].toUpperCase(),
               qty = parts[NEW_QTY_INDEX],
               price = null;

        if (!FixConstants.SIDE_BUY.equals(side) && !FixConstants.SIDE_SELL.equals(side)) {
            logger.error("error: side must be BUY or SELL");
            return;
        }

        if (!FixConstants.QTY_TYPE_BASE.equals(qtyType) && !FixConstants.QTY_TYPE_QUOTE.equals(qtyType)) {
            logger.error("error: quantity type must be BASE or QUOTE");
            return;
        }

        if (!FixUtils.isValidNumber(qty)) {
            logger.error("error: qty must be a valid number");
            return;
        }

        switch (ordType) {
            case FixConstants.ORD_TYPE_MARKET:
                if (parts.length > 6) {
                    logger.error("error: MARKET orders should not include a price");
                    return;
                }
                break;
                
            case FixConstants.ORD_TYPE_LIMIT:
                if (parts.length < 7) {
                    logger.error("error: price must be specified for LIMIT orders");
                    return;
                }
                price = parts[NEW_PRICE_INDEX];
                if (!FixUtils.isValidNumber(price)) {
                    logger.error("error: price must be a valid number");
                    return;
                }
                break;
                
            case FixConstants.ORD_TYPE_VWAP:
                if (parts.length < 7) {
                    logger.error("error: price must be specified for VWAP orders");
                    return;
                }
                price = parts[NEW_PRICE_INDEX];
                if (!FixUtils.isValidNumber(price)) {
                    logger.error("error: price must be a valid number");
                    return;
                }
                break;
                
            default:
                logger.error("error: order type must be MARKET, LIMIT, or VWAP");
                return;
        }

        String[] vwapParams = new String[0];
        if (FixConstants.ORD_TYPE_VWAP.equals(ordType) && parts.length > 7) {
            vwapParams = Arrays.copyOfRange(parts, 7, parts.length);
        }

        try {
            Message message = MessageBuilder.buildNewOrderSingle(
                symbol, ordType, side, qtyType, qty, price,
                application.getPortfolioId(),
                application.getSenderCompId(),
                application.getTargetCompId(),
                vwapParams
            );
            
            if (application.getSessionId() != null) {
                Session.sendToTarget(message, application.getSessionId());
            } else {
                logger.error("error: no active session");
            }
        } catch (Exception e) {
            logger.error("Error building order: {}", e.getMessage());
        }
    }

    public void handleOrderStatus(String[] parts) {
        if (parts.length < 2) {
            logger.info("usage: status <ClOrdId> [OrderId] [Side] [Symbol]");
            return;
        }

        String clOrdId = parts[STATUS_CL_ORD_ID_INDEX],
               orderId = parts.length > STATUS_ORDER_ID_INDEX ? parts[STATUS_ORDER_ID_INDEX] : "",
               side = parts.length > STATUS_SIDE_INDEX ? parts[STATUS_SIDE_INDEX] : "",
               symbol = parts.length > STATUS_SYMBOL_INDEX ? parts[STATUS_SYMBOL_INDEX] : "";

        HashMap<String, OrderInfo> orders = application.getOrders();
        application.getOrdersLock().readLock().lock();
        try {
            OrderInfo cached = orders.get(clOrdId);
            if (cached != null) {
                if (orderId.isEmpty()) {
                    orderId = cached.getOrderId();
                }
                if (side.isEmpty()) {
                    side = cached.getSide();
                }
                if (symbol.isEmpty()) {
                    symbol = cached.getSymbol();
                }
            }
        } finally {
            application.getOrdersLock().readLock().unlock();
        }

        if (orderId.isEmpty() || side.isEmpty() || symbol.isEmpty()) {
            logger.info("need OrderId, Side, and Symbol (not cached)");
            return;
        }

        try {
            Message message = MessageBuilder.buildOrderStatusRequest(
                clOrdId, orderId, side, symbol,
                application.getSenderCompId(),
                application.getTargetCompId()
            );
            
            if (application.getSessionId() != null) {
                Session.sendToTarget(message, application.getSessionId());
            } else {
                logger.error("error: no active session");
            }
        } catch (Exception e) {
            logger.error("Error building status request: {}", e.getMessage());
        }
    }

    public void handleOrderCancel(String[] parts) {
        if (parts.length < 2) {
            logger.info("usage: cancel <ClOrdId>");
            return;
        }

        String clOrdId = parts[CANCEL_CL_ORD_ID_INDEX];
        
        HashMap<String, OrderInfo> orders = application.getOrders();
        application.getOrdersLock().readLock().lock();
        OrderInfo orderInfo;
        try {
            orderInfo = orders.get(clOrdId);
        } finally {
            application.getOrdersLock().readLock().unlock();
        }

        if (orderInfo == null) {
            logger.error("unknown ClOrdId (not in cache)");
            return;
        }

        try {
            Message message = MessageBuilder.buildOrderCancelRequest(
                orderInfo,
                application.getPortfolioId(),
                application.getSenderCompId(),
                application.getTargetCompId()
            );
            
            if (application.getSessionId() != null) {
                Session.sendToTarget(message, application.getSessionId());
            } else {
                logger.error("error: no active session");
            }
        } catch (Exception e) {
            logger.error("Error building cancel request: {}", e.getMessage());
        }
    }

    public void handleListOrders() {
        HashMap<String, OrderInfo> orders = application.getOrders();
        application.getOrdersLock().readLock().lock();
        try {
            if (orders.isEmpty()) {
                logger.info("(no cached orders)");
                return;
            }

            for (OrderInfo order : orders.values()) {
                String qtyDisplay = order.getQuantity() + (order.getQuantityType() != null ? " " + order.getQuantityType() : "");
                logger.info("Order: {} → {} ({} {} {})",
                    order.getClOrdId(),
                    order.getOrderId(),
                    order.getSide(),
                    order.getSymbol(),
                    qtyDisplay);
            }
        } finally {
            application.getOrdersLock().readLock().unlock();
        }
    }

    public void handleVersion() {
        logger.info("Java FIX Client for Coinbase Prime v0.1.0");
    }

    public void handleUnknownCommand(String command) {
        logger.error("unknown command: {}", command);
        logger.info("Commands: new, status, cancel, list, version, exit");
    }
}