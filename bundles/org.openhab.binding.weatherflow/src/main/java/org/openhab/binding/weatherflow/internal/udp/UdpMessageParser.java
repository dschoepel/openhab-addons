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
package org.openhab.binding.weatherflow.internal.udp;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.weatherflow.internal.dto.DeviceStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.HubStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.LightningStrikeMessage;
import org.openhab.binding.weatherflow.internal.dto.PrecipitationStartMessage;
import org.openhab.binding.weatherflow.internal.dto.RapidWindMessage;
import org.openhab.binding.weatherflow.internal.dto.TempestObservationMessage;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

/**
 * Parses the messages of the
 * <a href="https://weatherflow.github.io/Tempest/api/udp/v171/">WeatherFlow Tempest UDP API</a>.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class UdpMessageParser {
    private static final Gson GSON = new Gson();

    private UdpMessageParser() {
    }

    /**
     * Parses a message.
     *
     * @return the message, or null if the binding does not use messages of this type
     * @throws JsonParseException if the message is malformed
     */
    public static @Nullable UdpMessage parse(String json) throws JsonParseException {
        JsonObject content = GSON.fromJson(json, JsonObject.class);
        JsonElement type = content == null ? null : content.get("type");
        if (type == null || !type.isJsonPrimitive()) {
            throw new JsonParseException("The message has no type");
        }
        Class<? extends UdpMessage> messageClass = switch (type.getAsString()) {
            case "hub_status" -> HubStatusMessage.class;
            case "device_status" -> DeviceStatusMessage.class;
            case "obs_st" -> TempestObservationMessage.class;
            case "rapid_wind" -> RapidWindMessage.class;
            case "evt_strike" -> LightningStrikeMessage.class;
            case "evt_precip" -> PrecipitationStartMessage.class;
            default -> null;
        };
        return messageClass == null ? null : GSON.fromJson(content, messageClass);
    }
}
