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

import com.coinbase.prime.fix.constants.FixConstants;
import com.coinbase.prime.fix.model.OrderInfo;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class OrderCache {
    
    private static final Logger logger = LoggerFactory.getLogger(OrderCache.class);
    private static final String ORDER_FILE = FixConstants.ORDER_CACHE_FILE;
    
    private final ObjectMapper objectMapper;

    public OrderCache() {
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Save orders to JSON file
     */
    public void saveOrders(ConcurrentHashMap<String, OrderInfo> orders) {
        try {
            objectMapper.writerWithDefaultPrettyPrinter()
                       .writeValue(new File(ORDER_FILE), orders);
        } catch (IOException e) {
            logger.error("Failed to save orders to file: {}", e.getMessage());
        }
    }

    /**
     * Load orders from JSON file
     */
    public void loadOrders(ConcurrentHashMap<String, OrderInfo> orders) throws IOException {
        File file = new File(ORDER_FILE);
        if (!file.exists()) {
            logger.info("Orders file does not exist, starting with empty cache");
            return;
        }

        try {
            TypeReference<HashMap<String, OrderInfo>> typeRef = new TypeReference<HashMap<String, OrderInfo>>() {};
            Map<String, OrderInfo> loadedOrders = objectMapper.readValue(file, typeRef);
            orders.clear();
            orders.putAll(loadedOrders);
            logger.info("Loaded {} orders from cache", orders.size());
        } catch (IOException e) {
            logger.error("Failed to load orders from file: {}", e.getMessage());
            throw e;
        }
    }
}