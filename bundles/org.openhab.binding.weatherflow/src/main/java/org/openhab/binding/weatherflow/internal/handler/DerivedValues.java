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
 * Calculates values that the Tempest does not measure itself.
 *
 * Temperatures are in degrees Celsius, pressures in hPa, wind speeds in m/s and the humidity in percent.
 *
 * @see <a href="https://weatherflow.github.io/Tempest/api/derived-metric-formulas.html">WeatherFlow formulas</a>
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
final class DerivedValues {
    private static final double STANDARD_PRESSURE = 1013.25;
    private static final double STANDARD_TEMPERATURE_KELVIN = 288.15;
    private static final double LAPSE_RATE = 0.0065;
    private static final double GAS_CONSTANT = 287.05;
    private static final double GRAVITY = 9.80665;
    private static final double MPH_PER_METRE_PER_SECOND = 3600 / 1609.344;

    private DerivedValues() {
    }

    static double dewPoint(double temperature, double humidity) {
        double gamma = Math.log(humidity / 100) + 17.625 * temperature / (243.04 + temperature);
        return 243.04 * gamma / (17.625 - gamma);
    }

    /**
     * Returns the heat index when it is hot and humid, the wind chill when it is cold and windy, and the air
     * temperature otherwise.
     */
    static double feelsLike(double temperature, double humidity, double windSpeed) {
        double t = temperature * 1.8 + 32;
        double wind = windSpeed * MPH_PER_METRE_PER_SECOND;
        if (t >= 80 && humidity >= 40) {
            return toCelsius(-42.379 + 2.04901523 * t + 10.1433127 * humidity - 0.22475541 * t * humidity
                    - 6.83783e-3 * t * t - 5.481717e-2 * humidity * humidity + 1.22874e-3 * t * t * humidity
                    + 8.5282e-4 * t * humidity * humidity - 1.99e-6 * t * t * humidity * humidity);
        }
        if (t <= 50 && wind > 3) {
            double factor = Math.pow(wind, 0.16);
            return toCelsius(35.74 + 0.6215 * t - 35.75 * factor + 0.4275 * t * factor);
        }
        return temperature;
    }

    static double wetBulb(double temperature, double humidity, double pressure) {
        double vaporPressure = humidity / 100 * saturationVaporPressure(temperature);
        // The equation cannot be solved directly, but the result is between the dew point and the air temperature
        double low = dewPoint(temperature, humidity) - 1;
        double high = temperature;
        while (high - low > 0.001) {
            double middle = (low + high) / 2;
            double calculated = saturationVaporPressure(middle)
                    - pressure * (temperature - middle) * 0.00066 * (1 + 0.00115 * middle);
            if (calculated < vaporPressure) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    static double seaLevelPressure(double pressure, double elevation) {
        double exponent = GAS_CONSTANT * LAPSE_RATE / GRAVITY;
        return pressure * Math.pow(1 + Math.pow(STANDARD_PRESSURE / pressure, exponent) * LAPSE_RATE * elevation
                / STANDARD_TEMPERATURE_KELVIN, 1 / exponent);
    }

    private static double saturationVaporPressure(double temperature) {
        return 6.112 * Math.exp(17.67 * temperature / (temperature + 243.5));
    }

    private static double toCelsius(double fahrenheit) {
        return (fahrenheit - 32) / 1.8;
    }
}
