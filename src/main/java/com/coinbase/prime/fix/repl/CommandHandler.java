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
import com.coinbase.prime.fix.utils.VersionInfo;
import quickfix.Message;
import quickfix.Session;

import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

public class CommandHandler {
    
    private final PrimeFixApplication application;

    public CommandHandler(PrimeFixApplication application) {
        this.application = application;
    }

    public void handleNewOrder(String[] parts) {
        if (parts.length < 6) {
            System.out.println("error: insufficient arguments");
            System.out.println("usage: new <symbol> <MARKET|LIMIT|VWAP> <BUY|SELL> <BASE|QUOTE> <qty> [price] [start_time] [participation_rate] [expire_time]");
            return;
        }

        String symbol = parts[1];
        String ordType = parts[2].toUpperCase();
        String side = parts[3].toUpperCase();
        String qtyType = parts[4].toUpperCase();
        String qty = parts[5];
        String price = null;

        if (!FixConstants.SIDE_BUY.equals(side) && !FixConstants.SIDE_SELL.equals(side)) {
            System.out.println("error: side must be BUY or SELL");
            return;
        }

        if (!FixConstants.QTY_TYPE_BASE.equals(qtyType) && !FixConstants.QTY_TYPE_QUOTE.equals(qtyType)) {
            System.out.println("error: quantity type must be BASE or QUOTE");
            return;
        }

        if (!FixUtils.isValidNumber(qty)) {
            System.out.println("error: qty must be a valid number");
            return;
        }

        switch (ordType) {
            case FixConstants.ORD_TYPE_MARKET:
                if (parts.length > 6) {
                    System.out.println("error: MARKET orders should not include a price");
                    return;
                }
                break;
                
            case FixConstants.ORD_TYPE_LIMIT:
                if (parts.length < 7) {
                    System.out.println("error: price must be specified for LIMIT orders");
                    return;
                }
                price = parts[6];
                if (!FixUtils.isValidNumber(price)) {
                    System.out.println("error: price must be a valid number");
                    return;
                }
                break;
                
            case FixConstants.ORD_TYPE_VWAP:
                if (parts.length < 7) {
                    System.out.println("error: price must be specified for VWAP orders");
                    return;
                }
                price = parts[6];
                if (!FixUtils.isValidNumber(price)) {
                    System.out.println("error: price must be a valid number");
                    return;
                }
                break;
                
            default:
                System.out.println("error: order type must be MARKET, LIMIT, or VWAP");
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
                System.out.println("error: no active session");
            }
        } catch (Exception e) {
            System.out.printf("Error building order: %s%n", e.getMessage());
        }
    }

    public void handleOrderStatus(String[] parts) {
        if (parts.length < 2) {
            System.out.println("usage: status <ClOrdId> [OrderId] [Side] [Symbol]");
            return;
        }

        String clOrdId = parts[1];
        String orderId = parts.length > 2 ? parts[2] : "";
        String side = parts.length > 3 ? parts[3] : "";
        String symbol = parts.length > 4 ? parts[4] : "";

        ConcurrentHashMap<String, OrderInfo> orders = application.getOrders();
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
            System.out.println("need OrderId, Side, and Symbol (not cached)");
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
                System.out.println("error: no active session");
            }
        } catch (Exception e) {
            System.out.printf("Error building status request: %s%n", e.getMessage());
        }
    }

    public void handleOrderCancel(String[] parts) {
        if (parts.length < 2) {
            System.out.println("usage: cancel <ClOrdId>");
            return;
        }

        String clOrdId = parts[1];
        
        ConcurrentHashMap<String, OrderInfo> orders = application.getOrders();
        application.getOrdersLock().readLock().lock();
        OrderInfo orderInfo;
        try {
            orderInfo = orders.get(clOrdId);
        } finally {
            application.getOrdersLock().readLock().unlock();
        }

        if (orderInfo == null) {
            System.out.println("unknown ClOrdId (not in cache)");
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
                System.out.println("error: no active session");
            }
        } catch (Exception e) {
            System.out.printf("Error building cancel request: %s%n", e.getMessage());
        }
    }

    public void handleListOrders() {
        ConcurrentHashMap<String, OrderInfo> orders = application.getOrders();
        application.getOrdersLock().readLock().lock();
        try {
            if (orders.isEmpty()) {
                System.out.println("(no cached orders)");
                return;
            }

            for (OrderInfo order : orders.values()) {
                String qtyDisplay = order.getQuantity() + (order.getQuantityType() != null ? " " + order.getQuantityType() : "");
                System.out.printf("%-20s → %s (%s %s %s)%n",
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
        System.out.println(VersionInfo.getFullVersion());
    }

    public void handleUnknownCommand(String command) {
        System.out.println("unknown command: " + command);
        System.out.println("Commands: new, status, cancel, list, version, exit");
    }
}