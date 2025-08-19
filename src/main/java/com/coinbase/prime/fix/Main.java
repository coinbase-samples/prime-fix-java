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

package com.coinbase.prime.fix;

import com.coinbase.prime.fix.repl.FixRepl;
import com.coinbase.prime.fix.session.PrimeFixApplication;
import com.coinbase.prime.fix.session.RawLogFactory;
import com.coinbase.prime.fix.utils.SettingsLoader;
import com.coinbase.prime.fix.utils.VersionInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;

import java.io.IOException;

public class Main {
    
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    private static final String DEFAULT_CONFIG_FILE = "fix.cfg";

    public static void main(String[] args) {
        System.out.println(VersionInfo.getFullVersion());
        System.out.println();

        try {
            String accessKey = getRequiredEnv("ACCESS_KEY");
            String signingKey = getRequiredEnv("SIGNING_KEY");
            String passphrase = getRequiredEnv("PASSPHRASE");
            String svcAccountId = getRequiredEnv("SVC_ACCOUNT_ID");
            String targetCompId = getEnvOrDefault("TARGET_COMP_ID", "COIN");
            String portfolioId = getRequiredEnv("PORTFOLIO_ID");

            String configFile = args.length > 0 ? args[0] : DEFAULT_CONFIG_FILE;
            SessionSettings settings = SettingsLoader.loadSettings(configFile);

            PrimeFixApplication application = new PrimeFixApplication(
                    accessKey, signingKey, passphrase,
                    svcAccountId, targetCompId, portfolioId
            );

            MessageStoreFactory storeFactory = new FileStoreFactory(settings);
            LogFactory logFactory = new RawLogFactory();
            MessageFactory messageFactory = new DefaultMessageFactory();

            Initiator initiator = new SocketInitiator(
                    application, storeFactory, settings, logFactory, messageFactory
            );

            logger.info("Starting FIX initiator");
            initiator.start();

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                logger.info("Shutting down FIX client");
                initiator.stop();
            }));

            FixRepl repl = new FixRepl(application);
            repl.start();

            initiator.stop();

        } catch (Exception e) {
            logger.error("Failed to start FIX client", e);
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    private static String getRequiredEnv(String name) {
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

    private static String getEnvOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
    }
}