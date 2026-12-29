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
package org.openhab.binding.weatherflow.internal;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.thing.ThingTypeUID;

/**
 * The {@link WeatherFlowBindingConstants} class defines common constants, which are used across the whole binding.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class WeatherFlowBindingConstants {
    public static final String BINDING_ID = "weatherflow";

    public static final ThingTypeUID THING_TYPE_HUB = new ThingTypeUID(BINDING_ID, "hub");
    public static final ThingTypeUID THING_TYPE_TEMPEST = new ThingTypeUID(BINDING_ID, "tempest");
    public static final ThingTypeUID THING_TYPE_FORECAST = new ThingTypeUID(BINDING_ID, "forecast");

    public static final String CONFIG_SERIAL_NUMBER = "serialNumber";

    // Hub and Tempest channels
    public static final String CHANNEL_RSSI = "rssi";
    public static final String CHANNEL_UPTIME = "uptime";

    /** Time between updates of the signal strength, uptime and battery voltage */
    public static final long HEALTH_INTERVAL_MINUTES = 15;

    // Tempest channels
    public static final String CHANNEL_OBSERVATION_TIME = "observation-time";
    public static final String CHANNEL_TEMPERATURE = "temperature";
    public static final String CHANNEL_HUMIDITY = "humidity";
    public static final String CHANNEL_PRESSURE = "pressure";
    public static final String CHANNEL_FEELS_LIKE = "feels-like";
    public static final String CHANNEL_DEW_POINT = "dew-point";
    public static final String CHANNEL_WET_BULB = "wet-bulb-temperature";
    public static final String CHANNEL_SEA_LEVEL_PRESSURE = "sea-level-pressure";
    public static final String CHANNEL_WIND_LULL = "wind-lull";
    public static final String CHANNEL_WIND_SPEED = "wind-speed";
    public static final String CHANNEL_WIND_GUST = "wind-gust";
    public static final String CHANNEL_WIND_DIRECTION = "wind-direction";
    public static final String CHANNEL_RAPID_WIND_SPEED = "rapid-wind-speed";
    public static final String CHANNEL_RAPID_WIND_DIRECTION = "rapid-wind-direction";
    public static final String CHANNEL_ILLUMINANCE = "illuminance";
    public static final String CHANNEL_UV_INDEX = "uv-index";
    public static final String CHANNEL_SOLAR_RADIATION = "solar-radiation";
    public static final String CHANNEL_PRECIPITATION = "precipitation";
    public static final String CHANNEL_PRECIPITATION_RATE = "precipitation-rate";
    public static final String CHANNEL_PRECIPITATION_TYPE = "precipitation-type";
    public static final String CHANNEL_PRECIPITATION_START = "precipitation-start";
    public static final String CHANNEL_LIGHTNING_COUNT = "lightning-count";
    public static final String CHANNEL_LIGHTNING_DISTANCE = "lightning-distance";
    public static final String CHANNEL_LIGHTNING_STRIKE = "lightning-strike";
    public static final String CHANNEL_LAST_STRIKE_TIME = "last-strike-time";
    public static final String CHANNEL_LAST_STRIKE_DISTANCE = "last-strike-distance";
    public static final String CHANNEL_LAST_STRIKE_ENERGY = "last-strike-energy";
    public static final String CHANNEL_BATTERY_VOLTAGE = "battery-voltage";
    public static final String CHANNEL_REPORT_INTERVAL = "report-interval";
    public static final String CHANNEL_WIND_SAMPLE_INTERVAL = "wind-sample-interval";
    public static final String CHANNEL_SENSOR_STATUS = "sensor-status";
    public static final String CHANNEL_HUB_RSSI = "hub-rssi";

    // Forecast channel groups
    public static final String GROUP_STATION = "station";
    public static final String GROUP_CURRENT = "current";
    public static final String GROUP_HOURLY = "hourly";
    public static final String GROUP_DAILY = "daily";

    // Forecast channels, besides the ones shared with the Tempest
    public static final String CHANNEL_NAME = "name";
    public static final String CHANNEL_JSON = "json";
    public static final String CHANNEL_CONDITIONS = "conditions";
    public static final String CHANNEL_ICON = "icon";
    public static final String CHANNEL_WET_BULB_GLOBE = "wet-bulb-globe-temperature";
    public static final String CHANNEL_PRESSURE_TREND = "pressure-trend";
    public static final String CHANNEL_PRECIPITATION_TODAY = "precipitation-today";
    public static final String CHANNEL_PRECIPITATION_YESTERDAY = "precipitation-yesterday";
    public static final String CHANNEL_LIGHTNING_COUNT_1H = "lightning-count-1h";
    public static final String CHANNEL_LIGHTNING_COUNT_3H = "lightning-count-3h";
    public static final String CHANNEL_PRECIPITATION_PROBABILITY = "precipitation-probability";
    public static final String CHANNEL_HIGH_TEMPERATURE = "high-temperature";
    public static final String CHANNEL_LOW_TEMPERATURE = "low-temperature";
    public static final String CHANNEL_SUNRISE = "sunrise";
    public static final String CHANNEL_SUNSET = "sunset";
}
