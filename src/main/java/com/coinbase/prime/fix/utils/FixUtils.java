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

package com.coinbase.prime.fix.utils;

import quickfix.FieldNotFound;
import quickfix.Message;
import quickfix.StringField;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public final class FixUtils {
    
    private static final String HMAC_SHA256 = "HmacSHA256";

    public static String getString(Message message, int tag) {
        try {
            return message.getString(tag);
        } catch (FieldNotFound e) {
            return "";
        }
    }

    public static String sign(String timestamp, String msgType, String sequence, 
                             String apiKey, String targetCompId, String passphrase, 
                             String apiSecret) {
        try {
            String message = timestamp + msgType + sequence + apiKey + targetCompId + passphrase;
            
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                apiSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(secretKeySpec);
            
            byte[] hash = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
            
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("Failed to generate HMAC signature", e);
        }
    }

    public static String getOptional(String[] parts, int index) {
        if (parts.length > index) {
            return parts[index];
        }
        return "";
    }

    public static boolean isValidNumber(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        try {
            Double.parseDouble(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static String generateClOrdId() {
        return String.valueOf(System.nanoTime());
    }

    public static String generateCancelClOrdId() {
        return "cancel-" + System.nanoTime();
    }

    private FixUtils() {
    }
}