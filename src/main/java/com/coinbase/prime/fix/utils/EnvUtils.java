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

public final class EnvUtils {

    public static String getRequiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            System.err.printf("Error: Required environment variable %s is not set%n", name);
            System.err.println("Required environment variables:");
            System.err.println("  ACCESS_KEY - Your API access key");
            System.err.println("  SIGNING_KEY - Your API secret key");
            System.err.println("  PASSPHRASE - Your API passphrase");
            System.err.println("  SVC_ACCOUNT_ID - Your service account ID");
            System.err.println("  PORTFOLIO_ID - Your portfolio ID");
            System.err.println("Optional environment variables:");
            System.err.println("  TARGET_COMP_ID - Target company ID (default: COIN)");
            System.exit(1);
        }
        return value.trim();
    }

    public static String getEnvOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
    }

    private EnvUtils() {
    }
}