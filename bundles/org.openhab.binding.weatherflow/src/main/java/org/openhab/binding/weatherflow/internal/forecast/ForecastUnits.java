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
package org.openhab.binding.weatherflow.internal.forecast;

import static org.openhab.core.library.unit.MetricPrefix.*;

import javax.measure.Unit;
import javax.measure.quantity.Length;
import javax.measure.quantity.Pressure;
import javax.measure.quantity.Speed;
import javax.measure.quantity.Temperature;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.library.unit.ImperialUnits;
import org.openhab.core.library.unit.SIUnits;
import org.openhab.core.library.unit.Units;

/**
 * The units of a forecast, with their names in the forecast API.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public enum ForecastUnits {
    METRIC(SIUnits.CELSIUS, "c", Units.METRE_PER_SECOND, "mps", HECTO(SIUnits.PASCAL), "mb", MILLI(SIUnits.METRE), "mm",
            KILO(SIUnits.METRE), "km"),
    US(ImperialUnits.FAHRENHEIT, "f", ImperialUnits.MILES_PER_HOUR, "mph", ImperialUnits.INCH_OF_MERCURY, "inhg",
            ImperialUnits.INCH, "in", ImperialUnits.MILE, "mi");

    public final Unit<Temperature> temperature;
    public final Unit<Speed> speed;
    public final Unit<Pressure> pressure;
    public final Unit<Length> precipitation;
    public final Unit<Length> distance;
    final String temperatureName;
    final String speedName;
    final String pressureName;
    final String precipitationName;
    final String distanceName;

    ForecastUnits(Unit<Temperature> temperature, String temperatureName, Unit<Speed> speed, String speedName,
            Unit<Pressure> pressure, String pressureName, Unit<Length> precipitation, String precipitationName,
            Unit<Length> distance, String distanceName) {
        this.temperature = temperature;
        this.temperatureName = temperatureName;
        this.speed = speed;
        this.speedName = speedName;
        this.pressure = pressure;
        this.pressureName = pressureName;
        this.precipitation = precipitation;
        this.precipitationName = precipitationName;
        this.distance = distance;
        this.distanceName = distanceName;
    }
}
