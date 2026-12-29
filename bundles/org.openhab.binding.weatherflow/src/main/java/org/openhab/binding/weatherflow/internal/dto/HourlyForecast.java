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
 * The forecast for one hour, in the units of the request.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class HourlyForecast {
    public @Nullable Long time;
    public @Nullable String conditions;
    public @Nullable String icon;
    @SerializedName("air_temperature")
    public @Nullable Double airTemperature;
    @SerializedName("feels_like")
    public @Nullable Double feelsLike;
    @SerializedName("relative_humidity")
    public @Nullable Double relativeHumidity;
    @SerializedName("sea_level_pressure")
    public @Nullable Double seaLevelPressure;
    public @Nullable Double precip;
    @SerializedName("precip_probability")
    public @Nullable Double precipProbability;
    @SerializedName("wind_avg")
    public @Nullable Double windAvg;
    @SerializedName("wind_gust")
    public @Nullable Double windGust;
    @SerializedName("wind_direction")
    public @Nullable Double windDirection;
    public @Nullable Double uv;
}
