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

import com.coinbase.prime.fix.utils.EnvUtils;

public class PrimeFixConfig {
    
    private final String accessKey;
    private final String signingKey;
    private final String passphrase;
    private final String svcAccountId;
    private final String targetCompId;
    private final String portfolioId;

    public PrimeFixConfig(String accessKey, String signingKey, String passphrase,
                         String svcAccountId, String targetCompId, String portfolioId) {
        this.accessKey = accessKey;
        this.signingKey = signingKey;
        this.passphrase = passphrase;
        this.svcAccountId = svcAccountId;
        this.targetCompId = targetCompId;
        this.portfolioId = portfolioId;
    }

    public static PrimeFixConfig fromEnvironment() {
        String accessKey = EnvUtils.getRequiredEnv("ACCESS_KEY"),
               signingKey = EnvUtils.getRequiredEnv("SIGNING_KEY"),
               passphrase = EnvUtils.getRequiredEnv("PASSPHRASE"),
               svcAccountId = EnvUtils.getRequiredEnv("SVC_ACCOUNT_ID"),
               targetCompId = EnvUtils.getEnvOrDefault("TARGET_COMP_ID", "COIN"),
               portfolioId = EnvUtils.getRequiredEnv("PORTFOLIO_ID");

        return new PrimeFixConfig(accessKey, signingKey, passphrase,
                                 svcAccountId, targetCompId, portfolioId);
    }

    public void validate() {
        if (accessKey == null || accessKey.trim().isEmpty()) {
            throw new IllegalArgumentException("ACCESS_KEY is required");
        }
        if (signingKey == null || signingKey.trim().isEmpty()) {
            throw new IllegalArgumentException("SIGNING_KEY is required");
        }
        if (passphrase == null || passphrase.trim().isEmpty()) {
            throw new IllegalArgumentException("PASSPHRASE is required");
        }
        if (svcAccountId == null || svcAccountId.trim().isEmpty()) {
            throw new IllegalArgumentException("SVC_ACCOUNT_ID is required");
        }
        if (portfolioId == null || portfolioId.trim().isEmpty()) {
            throw new IllegalArgumentException("PORTFOLIO_ID is required");
        }
    }


    // Getters
    public String getAccessKey() {
        return accessKey;
    }

    public String getSigningKey() {
        return signingKey;
    }

    public String getPassphrase() {
        return passphrase;
    }

    public String getSvcAccountId() {
        return svcAccountId;
    }

    public String getTargetCompId() {
        return targetCompId;
    }

    public String getPortfolioId() {
        return portfolioId;
    }
}