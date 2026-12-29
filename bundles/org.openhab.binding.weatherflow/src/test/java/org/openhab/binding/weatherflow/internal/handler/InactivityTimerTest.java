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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link InactivityTimer}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class InactivityTimerTest {
    private final ScheduledExecutorService scheduler = mock(ScheduledExecutorService.class);
    private final List<Runnable> scheduled = new ArrayList<>();
    private final Runnable action = mock(Runnable.class);
    private final InactivityTimer timer = new InactivityTimer(scheduler, action);

    @BeforeEach
    public void setUp() {
        doAnswer(invocation -> {
            scheduled.add(invocation.getArgument(0));
            return mock(ScheduledFuture.class);
        }).when(scheduler).schedule(any(Runnable.class), anyLong(), any(TimeUnit.class));
    }

    @Test
    public void runsActionOnlyForLatestRestart() {
        timer.restart(3);
        timer.restart(5);
        verify(scheduler).schedule(any(Runnable.class), eq(5L), eq(TimeUnit.MINUTES));

        scheduled.get(0).run();
        verify(action, never()).run();
        scheduled.get(1).run();
        verify(action).run();
    }

    @Test
    public void doesNotRestartAfterClose() {
        timer.restart(3);
        timer.close();
        timer.restart(3);

        assertEquals(1, scheduled.size());
        scheduled.getFirst().run();
        verify(action, never()).run();
    }
}
