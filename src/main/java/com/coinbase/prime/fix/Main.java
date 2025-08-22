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

import com.coinbase.prime.fix.constants.FixConstants;
import com.coinbase.prime.fix.model.PrimeFixConfig;
import com.coinbase.prime.fix.repl.FixRepl;
import com.coinbase.prime.fix.session.PrimeFixApplication;
import com.coinbase.prime.fix.session.RawLogFactory;
import com.coinbase.prime.fix.utils.SettingsLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;

import java.io.IOException;

public class Main {
    
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    private static final String DEFAULT_CONFIG_FILE = "fix.cfg";

    public static void main(String[] args) {
        logger.info("Java FIX Client for Coinbase Prime");

        try {
            PrimeFixConfig config = PrimeFixConfig.fromEnvironment();
            String configFile = args.length > 0 ? args[0] : DEFAULT_CONFIG_FILE;
            SessionSettings settings = SettingsLoader.loadSettings(configFile);

            try (PrimeFixApplication application = new PrimeFixApplication(config)) {
                Initiator initiator = new SocketInitiator(
                        application,
                        new FileStoreFactory(settings),
                        settings,
                        new RawLogFactory(),
                        new DefaultMessageFactory()
                );

                logger.info("Starting FIX initiator");
                initiator.start();

                FixRepl repl = new FixRepl(application);

                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    logger.info("Shutting down FIX client");
                    repl.stop();
                    initiator.stop();
                }));

                logger.info("Waiting for FIX connection...");

                boolean connected = false;
                int attempts = 0;
                while (!connected && attempts < FixConstants.MAX_CONNECTION_ATTEMPTS) {
                    try {
                        Thread.sleep(FixConstants.CONNECTION_RETRY_DELAY_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    attempts++;
                    
                    if (application.getSessionId() != null) {
                        Session session = Session.lookupSession(application.getSessionId());
                        if (session != null && session.isLoggedOn()) {
                            logger.info("Connected and logged on to Coinbase Prime");
                            logger.info("Session ID: {}", application.getSessionId());
                            connected = true;
                            break;
                        } else {
                            logger.info("Attempt {}/{}: Session exists but not logged on yet...", 
                                            attempts, FixConstants.MAX_CONNECTION_ATTEMPTS);
                        }
                    } else {
                        logger.info("Attempt {}/{}: No session yet...", 
                                        attempts, FixConstants.MAX_CONNECTION_ATTEMPTS);
                    }
                }

                if (!connected) {
                    logger.error("Connection failed after {} seconds", FixConstants.CONNECTION_TIMEOUT_SECONDS);
                    System.exit(1);
                }

                logger.info("Connection verified! Starting interactive REPL...");
                repl.start();

                initiator.stop();
            }

        } catch (Exception e) {
            logger.error("Failed to start FIX client", e);
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }
}