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

import java.util.Arrays;
import java.util.stream.Collectors;

import org.eclipse.jdt.annotation.NonNullByDefault;

/**
 * The problems that a Tempest reports in the {@code sensor_status} bits of its status message.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
enum SensorStatus {
    LIGHTNING_FAILED(0x1, "Lightning sensor failed"),
    LIGHTNING_NOISE(0x2, "Lightning noise"),
    LIGHTNING_DISTURBER(0x4, "Lightning disturber"),
    PRESSURE_FAILED(0x8, "Pressure sensor failed"),
    TEMPERATURE_FAILED(0x10, "Temperature sensor failed"),
    HUMIDITY_FAILED(0x20, "Humidity sensor failed"),
    WIND_FAILED(0x40, "Wind sensor failed"),
    PRECIPITATION_FAILED(0x80, "Rain sensor failed"),
    LIGHT_FAILED(0x100, "Light/UV sensor failed"),
    POWER_BOOSTER_DEPLETED(0x8000, "Power booster depleted");

    private static final String OK = "OK";

    private final int bit;
    private final String description;

    SensorStatus(int bit, String description) {
        this.bit = bit;
        this.description = description;
    }

    /**
     * Describes the problems, or returns OK if there are none. Other bits are for internal use of the Tempest, or say
     * that a power booster is attached.
     */
    static String describe(int bits) {
        String problems = Arrays.stream(values()).filter(status -> (bits & status.bit) != 0)
                .map(status -> status.description).collect(Collectors.joining(", "));
        return problems.isEmpty() ? OK : problems;
    }
}
