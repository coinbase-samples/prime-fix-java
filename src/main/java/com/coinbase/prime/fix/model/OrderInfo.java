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

package com.coinbase.prime.fix.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrderInfo {
    
    @JsonProperty("clOrdId")
    private String clOrdId;
    
    @JsonProperty("orderId")
    private String orderId;
    
    @JsonProperty("side")
    private String side;
    
    @JsonProperty("symbol")
    private String symbol;
    
    @JsonProperty("quantity")
    private String quantity;
    
    @JsonProperty("limitPrice")
    private String limitPrice;
    
    @JsonProperty("quantityType")
    private String quantityType;
    
    @JsonProperty("orderType")
    private String orderType;
    
    @JsonProperty("startTime")
    private String startTime;
    
    @JsonProperty("expireTime")
    private String expireTime;
    
    @JsonProperty("participationRate")
    private String participationRate;

    public OrderInfo() {
    }

    public OrderInfo(String clOrdId, String orderId, String side, String symbol, 
                     String quantity, String limitPrice) {
        this.clOrdId = clOrdId;
        this.orderId = orderId;
        this.side = side;
        this.symbol = symbol;
        this.quantity = quantity;
        this.limitPrice = limitPrice;
    }

    public OrderInfo(String clOrdId, String orderId, String side, String symbol, 
                     String quantity, String limitPrice, String quantityType, String orderType) {
        this.clOrdId = clOrdId;
        this.orderId = orderId;
        this.side = side;
        this.symbol = symbol;
        this.quantity = quantity;
        this.limitPrice = limitPrice;
        this.quantityType = quantityType;
        this.orderType = orderType;
    }

    public String getClOrdId() {
        return clOrdId;
    }

    public void setClOrdId(String clOrdId) {
        this.clOrdId = clOrdId;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getSide() {
        return side;
    }

    public void setSide(String side) {
        this.side = side;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getQuantity() {
        return quantity;
    }

    public void setQuantity(String quantity) {
        this.quantity = quantity;
    }

    public String getLimitPrice() {
        return limitPrice;
    }

    public void setLimitPrice(String limitPrice) {
        this.limitPrice = limitPrice;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(String expireTime) {
        this.expireTime = expireTime;
    }

    public String getParticipationRate() {
        return participationRate;
    }

    public void setParticipationRate(String participationRate) {
        this.participationRate = participationRate;
    }

    public String getQuantityType() {
        return quantityType;
    }

    public void setQuantityType(String quantityType) {
        this.quantityType = quantityType;
    }

    public String getOrderType() {
        return orderType;
    }

    public void setOrderType(String orderType) {
        this.orderType = orderType;
    }

    @Override
    public String toString() {
        return String.format("OrderInfo{clOrdId='%s', orderId='%s', side='%s', symbol='%s', quantity='%s', qtyType='%s'}",
                clOrdId, orderId, side, symbol, quantity, quantityType);
    }
}