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

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Test;
import org.openhab.binding.weatherflow.internal.dto.DeviceStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.HubStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.TempestObservationMessage;

import com.google.gson.JsonParseException;

/**
 * Tests for {@link UdpMessageParser}, with the example messages of the UDP API document.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class UdpMessageParserTest {

    @Test
    public void parsesObservationWithMissingValue() {
        TempestObservationMessage message = assertInstanceOf(TempestObservationMessage.class, UdpMessageParser.parse("""
                {"serial_number":"ST-00000512","type":"obs_st","hub_sn":"HB-00013030",
                "obs":[[1588948614,0.18,0.22,0.27,144,6,1017.57,null,50.26,328,0.03,3,0.0,0,0,0,2.410,1]],
                "firmware_revision":129}
                """));

        assertEquals("ST-00000512", message.serialNumber);
        assertEquals("HB-00013030", message.hubSerialNumber);
        List<@Nullable List<@Nullable Double>> observations = message.obs;
        assertNotNull(observations);
        List<@Nullable Double> values = observations.getFirst();
        assertNotNull(values);
        assertEquals(18, values.size());
        assertNull(values.get(7));
        assertEquals(2.41, values.get(16));
    }

    @Test
    public void parsesHubStatus() {
        HubStatusMessage message = assertInstanceOf(HubStatusMessage.class, UdpMessageParser.parse("""
                {"serial_number":"HB-00000001","type":"hub_status","firmware_revision":"35","uptime":1670133,
                "rssi":-62,"timestamp":1495724691,"reset_flags":"BOR,PIN,POR","seq":48,
                "fs":[1,0,15675411,524288],"radio_stats":[2,1,0,3,2839],"mqtt_stats":[1,0]}
                """));

        assertEquals("HB-00000001", message.serialNumber);
        assertNull(message.hubSerialNumber);
        assertEquals("35", message.firmwareRevision);
        assertEquals(1670133, message.uptime);
        assertEquals(-62.0, message.rssi);
    }

    @Test
    public void parsesNumericFirmwareRevision() {
        DeviceStatusMessage message = assertInstanceOf(DeviceStatusMessage.class, UdpMessageParser.parse("""
                {"serial_number":"ST-00000512","type":"device_status","hub_sn":"HB-00013030","timestamp":1510855923,
                "uptime":2189,"voltage":3.50,"firmware_revision":17,"rssi":-17,"hub_rssi":-87,"sensor_status":0,
                "debug":0}
                """));

        assertEquals("17", message.firmwareRevision);
        assertEquals(-87.0, message.hubRssi);
    }

    @Test
    public void ignoresUnusedMessageTypes() {
        assertNull(UdpMessageParser.parse("{\"serial_number\":\"AR-00004049\",\"type\":\"obs_air\"}"));
        assertNull(UdpMessageParser.parse("{\"type\":\"something_new\"}"));
    }

    @Test
    public void rejectsMalformedMessages() {
        for (String json : List.of("", "no json", "[]", "{}", "{\"type\":null}", "{\"type\":{}}",
                "{\"type\":\"rapid_wind\",\"ob\":\"text\"}", "{\"type\":\"hub_status\"")) {
            assertThrows(JsonParseException.class, () -> UdpMessageParser.parse(json), json);
        }
    }
}
