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
 * The status of a sensor, broadcast about every minute.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class DeviceStatusMessage extends UdpMessage {
    @SerializedName("firmware_revision")
    public @Nullable String firmwareRevision;
    public @Nullable Long uptime;
    public @Nullable Double rssi;
    @SerializedName("hub_rssi")
    public @Nullable Double hubRssi;
    @SerializedName("sensor_status")
    public @Nullable Integer sensorStatus;
}
