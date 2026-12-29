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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link Throttle}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class ThrottleTest {
    @Test
    public void passesOncePerInterval() {
        Throttle throttle = new Throttle(100);
        assertTrue(throttle.pass(-50));
        assertFalse(throttle.pass(49));
        assertTrue(throttle.pass(50));
        assertFalse(throttle.pass(60));
        throttle.reset();
        assertTrue(throttle.pass(61));
    }
}
