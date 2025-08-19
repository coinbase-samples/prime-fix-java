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

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class VersionInfo {
    
    private static final String VERSION_FILE = "/version.properties";
    private static final String DEFAULT_VERSION = "1.0.0-SNAPSHOT";
    private static final String DEFAULT_BUILD_TIME = "unknown";
    
    private static String version;
    private static String buildTime;
    
    static {
        loadVersionInfo();
    }

    public static String getVersion() {
        return version;
    }

    public static String getBuildTime() {
        return buildTime;
    }

    public static String getFullVersion() {
        return String.format("Java FIX Client for Coinbase Prime v%s (built %s)", 
                           version, buildTime);
    }

    private static void loadVersionInfo() {
        Properties props = new Properties();
        
        try (InputStream is = VersionInfo.class.getResourceAsStream(VERSION_FILE)) {
            if (is != null) {
                props.load(is);
                version = props.getProperty("version", DEFAULT_VERSION);
                buildTime = props.getProperty("build.time", DEFAULT_BUILD_TIME);
            } else {
                version = DEFAULT_VERSION;
                buildTime = DEFAULT_BUILD_TIME;
            }
        } catch (IOException e) {
            version = DEFAULT_VERSION;
            buildTime = DEFAULT_BUILD_TIME;
        }
    }

    private VersionInfo() {
    }
}