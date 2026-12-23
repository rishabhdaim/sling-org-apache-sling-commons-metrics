/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.sling.commons.metrics.internal;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

/**
 * Limits warnings to once per key per minute using a bounded, thread-safe history.
 * Suppresses warnings for new keys when the history is full and no expired entries can be removed.
 */
final class WarningLimiter {
    private static final int MAX_KEYS = 256;
    private static final long INTERVAL = TimeUnit.MINUTES.toNanos(1);
    private final ConcurrentMap<String, Long> lastWarnings = new ConcurrentHashMap<>();

    boolean shouldWarn(String key, long now) {
        if (isRecent(lastWarnings.get(key), now)) {
            return false;
        }
        synchronized (lastWarnings) {
            Long previous = lastWarnings.get(key);
            if (isRecent(previous, now)) {
                return false;
            }
            if (previous == null && lastWarnings.size() >= MAX_KEYS) {
                lastWarnings.values().removeIf(timestamp -> !isRecent(timestamp, now));
                if (lastWarnings.size() >= MAX_KEYS) {
                    return false;
                }
            }
            lastWarnings.put(key, now);
            return true;
        }
    }

    private static boolean isRecent(Long previous, long now) {
        return previous != null && now - previous < INTERVAL;
    }
}
