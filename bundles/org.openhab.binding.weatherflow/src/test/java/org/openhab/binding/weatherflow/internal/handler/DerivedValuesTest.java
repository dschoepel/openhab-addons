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
 * Tests for {@link DerivedValues}, with values from the charts and calculators of the US National Weather Service.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class DerivedValuesTest {
    @Test
    public void calculatesHeatIndex() {
        assertEquals(celsius(106), DerivedValues.feelsLike(celsius(90), 70, 0), 0.3);
    }

    @Test
    public void calculatesWindChill() {
        assertEquals(celsius(-19), DerivedValues.feelsLike(celsius(0), 50, 15 * 0.44704), 0.3);
    }

    @Test
    public void feelsLikeAirTemperatureInMildWeather() {
        assertEquals(20, DerivedValues.feelsLike(20, 90, 10));
        assertEquals(30, DerivedValues.feelsLike(30, 30, 10));
        assertEquals(0, DerivedValues.feelsLike(0, 90, 1));
    }

    @Test
    public void calculatesDewPoint() {
        assertEquals(9.3, DerivedValues.dewPoint(20, 50), 0.1);
        assertEquals(20, DerivedValues.dewPoint(20, 100), 0.001);
    }

    @Test
    public void calculatesWetBulbTemperature() {
        assertEquals(22, DerivedValues.wetBulb(30, 50, 1013.25), 0.3);
        assertEquals(-5, DerivedValues.wetBulb(-5, 100, 1013.25), 0.01);
    }

    @Test
    public void calculatesSeaLevelPressure() {
        // Standard atmosphere at 1000 m
        assertEquals(1013.25, DerivedValues.seaLevelPressure(898.75, 1000), 0.1);
        assertEquals(1000, DerivedValues.seaLevelPressure(1000, 0), 0.001);
    }

    private static double celsius(double fahrenheit) {
        return (fahrenheit - 32) / 1.8;
    }
}
