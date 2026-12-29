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
package org.openhab.binding.weatherflow.internal.dto;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * The current conditions, in the units of the request.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class CurrentConditions {
    public @Nullable Long time;
    public @Nullable String conditions;
    public @Nullable String icon;
    @SerializedName("air_temperature")
    public @Nullable Double airTemperature;
    @SerializedName("feels_like")
    public @Nullable Double feelsLike;
    @SerializedName("dew_point")
    public @Nullable Double dewPoint;
    @SerializedName("wet_bulb_temperature")
    public @Nullable Double wetBulbTemperature;
    @SerializedName("wet_bulb_globe_temperature")
    public @Nullable Double wetBulbGlobeTemperature;
    @SerializedName("relative_humidity")
    public @Nullable Double relativeHumidity;
    @SerializedName("station_pressure")
    public @Nullable Double stationPressure;
    @SerializedName("sea_level_pressure")
    public @Nullable Double seaLevelPressure;
    @SerializedName("pressure_trend")
    public @Nullable String pressureTrend;
    @SerializedName("wind_avg")
    public @Nullable Double windAvg;
    @SerializedName("wind_gust")
    public @Nullable Double windGust;
    @SerializedName("wind_direction")
    public @Nullable Double windDirection;
    @SerializedName("solar_radiation")
    public @Nullable Double solarRadiation;
    public @Nullable Double brightness;
    public @Nullable Double uv;
    @SerializedName("precip_accum_local_day")
    public @Nullable Double precipAccumLocalDay;
    @SerializedName("precip_accum_local_yesterday")
    public @Nullable Double precipAccumLocalYesterday;
    @SerializedName("lightning_strike_count_last_1hr")
    public @Nullable Double lightningStrikeCountLast1hr;
    @SerializedName("lightning_strike_count_last_3hr")
    public @Nullable Double lightningStrikeCountLast3hr;
    @SerializedName("lightning_strike_last_distance")
    public @Nullable Double lightningStrikeLastDistance;
    @SerializedName("lightning_strike_last_epoch")
    public @Nullable Long lightningStrikeLastEpoch;
}
