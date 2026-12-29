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
 * The forecast for one day, in the units of the request.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class DailyForecast {
    @SerializedName("day_start_local")
    public @Nullable Long dayStartLocal;
    public @Nullable String conditions;
    public @Nullable String icon;
    @SerializedName("air_temp_high")
    public @Nullable Double airTempHigh;
    @SerializedName("air_temp_low")
    public @Nullable Double airTempLow;
    @SerializedName("precip_probability")
    public @Nullable Double precipProbability;
    public @Nullable Long sunrise;
    public @Nullable Long sunset;
}
