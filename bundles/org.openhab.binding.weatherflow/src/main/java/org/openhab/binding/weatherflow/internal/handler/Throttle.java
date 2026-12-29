/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.weatherflow.internal.handler;

import org.eclipse.jdt.annotation.NonNullByDefault;

/**
 * Limits how often values that change with nearly every message are published.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
class Throttle {
    private final long intervalNanos;
    private long lastPass;
    private boolean open = true;

    Throttle(long intervalNanos) {
        this.intervalNanos = intervalNanos;
    }

    synchronized boolean pass(long nanoTime) {
        if (!open && nanoTime - lastPass < intervalNanos) {
            return false;
        }
        open = false;
        lastPass = nanoTime;
        return true;
    }

    /**
     * Lets the next message pass.
     */
    synchronized void reset() {
        open = true;
    }
}
