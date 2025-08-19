# Java FIX Client for Coinbase Prime

## Introduction
This repository contains a lightweight Java-based FIX client that connects to Coinbase Prime's FIX gateway. It provides an interactive REPL to:
- Create new orders (Market, Limit, VWAP/TWAP)
- Look up existing orders (using a local `orders.json` cache)  
- Cancel orders

Under the hood, [QuickFIX/J](https://www.quickfixj.org/) is used to handle FIX message encoding/decoding and session management.

## Prerequisites
- **Java 17+** installed (https://adoptium.net/)
- **Maven 3.6+** for building (https://maven.apache.org/)
- A valid **Coinbase Prime service account certificate** (PEM format) with private key
- A CA certificate bundle (e.g., `system-roots.pem`) to validate the TLS connection

---

## 1. Build the Application

```bash
mvn clean compile
```

Or to create an executable JAR:

```bash
mvn clean package
```

## 2. Configure `fix.cfg` for Native TLS

Coinbase Prime FIX supports **native TLS**, so no stunnel or proxy is required.

To generate a local CA certificate bundle from your system trust store, run:

```bash
# macOS
security find-certificate -a -p /System/Library/Keychains/SystemRootCertificates.keychain > ~/system-roots.pem

# Linux (Ubuntu/Debian)
cat /etc/ssl/certs/ca-certificates.crt > ~/system-roots.pem
```

Edit the `fix.cfg` file at the project root. Replace the `SenderCompID` with your actual service account ID, and adjust the path to your CA file:

```
SSLCAFile=/Users/yourname/system-roots.pem
SenderCompID=YOUR_SVC_ACCOUNT_ID
```

This configuration enables QuickFIX/J to connect directly over TLS without relying on external proxies like stunnel.

## 3. API Credentials

Your Java FIX client requires environment variables to sign the FIX Logon. Set the following in your shell before running:

```bash
export ACCESS_KEY="your_api_access_key"
export SIGNING_KEY="your_api_secret_key"
export PASSPHRASE="your_api_passphrase"
export TARGET_COMP_ID="COIN"
export PORTFOLIO_ID="your_portfolio_id"
export SVC_ACCOUNT_ID="your_service_account_id"
```

## 4. Run the Java FIX Client

Run the client directly with Maven:
```bash
mvn exec:java -Dexec.mainClass="com.coinbase.prime.fix.Main"
```

Or with the compiled JAR:
```bash
java -jar target/prime-fix-java-1.0.0.jar
```

You can optionally specify a custom configuration file:
```bash
java -jar target/prime-fix-java-1.0.0.jar path/to/custom-fix.cfg
```

On successful FIX Logon, you'll see:
```bash
✓ FIX logon SessionID[YOUR_SENDER->COIN]
Commands: new, status, cancel, list, version, exit
```

## 5. REPL Commands

Once the client is running, type one of the following at the `FIX>` prompt:

### Create a New Order

```bash
FIX> new <symbol> <MARKET|LIMIT|VWAP> <BUY|SELL> <BASE|QUOTE> <qty> [price] [start_time] [participation_rate] [expire_time]
```

#### Quantity Types
- **BASE**: Quantity specified in base currency (e.g., BTC for BTC-USD)
- **QUOTE**: Quantity specified in quote currency (e.g., USD for BTC-USD)

#### Examples

**Market Orders:**
```bash
# Buy 0.1 BTC (base currency)
FIX> new BTC-USD MARKET BUY BASE 0.1

# Buy $1000 worth of BTC (quote currency)
FIX> new BTC-USD MARKET BUY QUOTE 1000
```

**Limit Orders:**
```bash
# Buy 0.1 BTC at $30000 (base currency)
FIX> new BTC-USD LIMIT BUY BASE 0.1 30000

# Buy $3000 worth of BTC at $30000 (quote currency)
FIX> new BTC-USD LIMIT BUY QUOTE 3000 30000
```

**VWAP/TWAP Orders:**
You can specify VWAP orders with various combinations of optional parameters:

```bash
# Basic VWAP with just price (base currency)
FIX> new BTC-USD VWAP BUY BASE 1.0 50000

# VWAP with start time (quote currency)
FIX> new BTC-USD VWAP BUY QUOTE 50000 50000 2025-08-01T10:00:00Z

# VWAP with start time and participation rate (10%)
FIX> new BTC-USD VWAP BUY BASE 1.0 50000 2025-08-01T10:00:00Z 0.1

# VWAP with all parameters (start, participation rate, and expire time)
FIX> new BTC-USD VWAP BUY BASE 1.0 50000 2025-08-01T10:00:00Z 0.1 2025-08-01T16:00:00Z
```

**VWAP Parameters:**
- `start_time`: When execution should begin (ISO 8601 format)
- `participation_rate`: Execution aggressiveness (0.0-1.0, e.g., 0.1 = 10%)
- `expire_time`: When the order should expire (ISO 8601 format)

The order is sent, and the ExecReport (fill/cancel information) will be stored in `orders.json`.

### Look Up an Existing Order

```bash
FIX> status <ClOrdId> [OrderId] [Side] [Symbol]
```

This application automatically generates a unique `ClOrdId` (Client Order ID) using `System.nanoTime()`. This value can be collected from `orders.json`, or from FIX responses sent by the server. `OrderId`, `Side`, and `Symbol` are required, however this app will automatically import these to the request based on the provided `ClOrdId`.

Example:
```bash
FIX> status 1685727281712345678
```
If `orders.json` contains that `ClOrdId`, its `OrderId`, `Side`, and `Symbol` are filled in automatically.

### Cancel an Order

```bash
FIX> cancel <ClOrdID>
```

This request looks up an order by `ClOrdId` and attempts to cancel it.

### List All Cached Orders

```bash
FIX> list
```

This command lists out all stored orders from `orders.json`.

### Other Commands

```bash
FIX> version    # Show application version
FIX> help       # Show command help
FIX> exit       # Exit the application
```

## 6. Development

### Project Structure
```
src/main/java/com/coinbase/prime/fix/
├── Main.java                     # Application entry point
├── builder/
│   └── MessageBuilder.java       # FIX message construction
├── constants/
│   └── FixConstants.java         # FIX protocol constants
├── formatter/
│   ├── FixMessageFormatter.java  # Table formatting for FIX messages
│   └── TableLogFactory.java      # QuickFIX/J logging integration
├── model/
│   └── OrderInfo.java            # Order data model
├── repl/
│   ├── CommandHandler.java       # Command processing logic
│   └── FixRepl.java              # Interactive REPL interface
├── session/
│   ├── OrderCache.java           # JSON order persistence
│   └── PrimeFixApplication.java  # QuickFIX/J Application implementation
└── utils/
    ├── FixUtils.java             # FIX utility functions
    ├── SettingsLoader.java       # Configuration loading
    └── VersionInfo.java          # Version management
```

### Running Tests
```bash
mvn test
```

### Building Distribution
```bash
mvn clean package
```

This creates a shaded JAR with all dependencies in `target/prime-fix-java-1.0.0.jar`.

## 7. Troubleshooting

### Connection Issues
- Verify your `fix.cfg` has the correct `SenderCompID` matching your service account
- Ensure your CA certificate file path is correct and readable
- Check that all required environment variables are set

### Authentication Issues
- Verify your API credentials are correct
- Ensure the `PASSPHRASE` matches your API key configuration
- Check that your service account has FIX API permissions

### Order Issues
- Check the `orders.json` file for cached order information
- Verify symbol format matches Prime's requirements (e.g., "BTC-USD")
- Ensure quantity and price values are valid numbers

## 8. License

Licensed under the Apache License, Version 2.0. See the LICENSE file for details.