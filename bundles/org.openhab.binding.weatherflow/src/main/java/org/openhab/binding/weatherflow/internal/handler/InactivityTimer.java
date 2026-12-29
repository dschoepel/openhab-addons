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

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * Runs an action when it is not restarted in time.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
class InactivityTimer {
    private final ScheduledExecutorService scheduler;
    private final Runnable action;
    private @Nullable ScheduledFuture<?> job;
    private int generation;
    private boolean closed;

    InactivityTimer(ScheduledExecutorService scheduler, Runnable action) {
        this.scheduler = scheduler;
        this.action = action;
    }

    synchronized void restart(long timeoutMinutes) {
        if (closed) {
            return;
        }
        stop();
        int current = generation;
        job = scheduler.schedule(() -> expire(current), timeoutMinutes, TimeUnit.MINUTES);
    }

    synchronized void stop() {
        generation++;
        ScheduledFuture<?> currentJob = job;
        if (currentJob != null) {
            currentJob.cancel(false);
            job = null;
        }
    }

    /**
     * Stops the timer for good, so that a message still being handled cannot restart it.
     */
    synchronized void close() {
        closed = true;
        stop();
    }

    private void expire(int expiredGeneration) {
        synchronized (this) {
            if (expiredGeneration != generation) {
                return;
            }
        }
        action.run();
    }
}
