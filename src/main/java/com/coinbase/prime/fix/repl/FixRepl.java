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

import com.coinbase.prime.fix.session.PrimeFixApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class FixRepl {
    
    private static final Logger logger = LoggerFactory.getLogger(FixRepl.class);
    private static final String PROMPT = "FIX> ";
    
    private final PrimeFixApplication application;
    private final CommandHandler commandHandler;
    private final BufferedReader reader;
    private boolean running;

    public FixRepl(PrimeFixApplication application) {
        this.application = application;
        this.commandHandler = new CommandHandler(application);
        this.reader = new BufferedReader(new InputStreamReader(System.in));
        this.running = false;
    }

    public void start() {
        running = true;
        logger.info("Starting FIX REPL");
        
        while (running) {
            try {
                System.out.print(PROMPT);
                String line = reader.readLine();
                
                if (line == null) {
                    break;
                }
                
                processCommand(line.trim());
                
            } catch (IOException e) {
                logger.error("Error reading input", e);
                break;
            } catch (Exception e) {
                logger.error("Error processing command", e);
                System.out.println("Error: " + e.getMessage());
            }
        }
        
        logger.info("FIX REPL stopped");
    }

    public void stop() {
        running = false;
        try {
            reader.close();
        } catch (IOException e) {
            logger.warn("Error closing input reader", e);
        }
    }

    private void processCommand(String line) {
        if (line.isEmpty()) {
            return;
        }

        String[] parts = line.split("\\s+");
        String command = parts[0].toLowerCase();

        switch (command) {
            case "new":
                commandHandler.handleNewOrder(parts);
                break;
                
            case "status":
                commandHandler.handleOrderStatus(parts);
                break;
                
            case "cancel":
                commandHandler.handleOrderCancel(parts);
                break;
                
            case "list":
                commandHandler.handleListOrders();
                break;
                
            case "version":
                commandHandler.handleVersion();
                break;
                
            case "exit":
            case "quit":
                running = false;
                break;
                
            case "help":
                showHelp();
                break;
                
            default:
                commandHandler.handleUnknownCommand(command);
                break;
        }
    }

    private void showHelp() {
        System.out.println("Available commands:");
        System.out.println("  new <symbol> <MARKET|LIMIT|VWAP> <BUY|SELL> <BASE|QUOTE> <qty> [price] [start_time] [participation_rate] [expire_time]");
        System.out.println("      Create a new order");
        System.out.println("  status <ClOrdId> [OrderId] [Side] [Symbol]");
        System.out.println("      Request order status");
        System.out.println("  cancel <ClOrdId>");
        System.out.println("      Cancel an existing order");
        System.out.println("  list");
        System.out.println("      List all cached orders");
        System.out.println("  version");
        System.out.println("      Show application version");
        System.out.println("  help");
        System.out.println("      Show this help message");
        System.out.println("  exit");
        System.out.println("      Exit the application");
        System.out.println();
        System.out.println("Order Examples:");
        System.out.println("  Market buy 0.1 BTC: new BTC-USD MARKET BUY BASE 0.1");
        System.out.println("  Limit buy $1000 of BTC at $30000: new BTC-USD LIMIT BUY QUOTE 1000 30000");
        System.out.println("  VWAP buy 1 BTC: new BTC-USD VWAP BUY BASE 1.0 50000 2025-08-01T10:00:00Z 0.1 2025-08-01T16:00:00Z");
    }
}