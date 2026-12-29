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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.openhab.binding.weatherflow.internal.WeatherFlowBindingConstants.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;
import org.openhab.binding.weatherflow.internal.udp.UdpMessageParser;
import org.openhab.binding.weatherflow.internal.udp.WeatherFlowUdpReceiver;
import org.openhab.core.config.core.Configuration;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.unit.Units;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingUID;
import org.openhab.core.thing.binding.ThingHandlerCallback;
import org.openhab.core.thing.binding.builder.BridgeBuilder;
import org.openhab.core.types.RefreshType;

/**
 * Tests for {@link HubHandler}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class HubHandlerTest {
    private static final ThingUID HUB_UID = new ThingUID(THING_TYPE_HUB, "hub");
    private static final String HUB_STATUS = """
            {"serial_number":"%s","type":"hub_status","firmware_revision":"171","uptime":100,"rssi":-62,
            "timestamp":1495724691}
            """;
    private static final String SENSOR_MESSAGE = """
            {"serial_number":"ST-1","type":"rapid_wind","hub_sn":"%s","ob":[1493322445,2.3,128]}
            """;

    private final WeatherFlowUdpReceiver receiver = mock(WeatherFlowUdpReceiver.class);
    private final ThingHandlerCallback callback = mock(ThingHandlerCallback.class);
    private final TempestHandler tempest = mock(TempestHandler.class);
    private final Bridge bridge = spy(BridgeBuilder.create(THING_TYPE_HUB, HUB_UID)
            .withConfiguration(new Configuration(Map.of(CONFIG_SERIAL_NUMBER, "HB-1"))).build());
    private final HubHandler handler = new HubHandler(bridge, receiver);

    @BeforeEach
    public void setUp() {
        doAnswer(invocation -> {
            Thing thing = invocation.getArgument(0);
            thing.setStatusInfo(invocation.getArgument(1));
            return null;
        }).when(callback).statusUpdated(any(), any());
        handler.setCallback(callback);
        Thing sensor = mock(Thing.class);
        when(sensor.getHandler()).thenReturn(tempest);
        when(tempest.hasSerialNumber("ST-1")).thenReturn(true);
        doReturn(List.of(sensor)).when(bridge).getThings();
    }

    @AfterEach
    public void tearDown() {
        handler.dispose();
    }

    private static UdpMessage message(String format, String serialNumber) {
        UdpMessage message = UdpMessageParser.parse(format.formatted(serialNumber));
        assertNotNull(message);
        return message;
    }

    @Test
    public void needsSerialNumber() {
        bridge.getConfiguration().put(CONFIG_SERIAL_NUMBER, " ");
        handler.initialize();
        assertEquals(ThingStatusDetail.CONFIGURATION_ERROR, bridge.getStatusInfo().getStatusDetail());
        verify(receiver, never()).register(any());
    }

    @Test
    public void publishesOwnStatus() {
        handler.initialize();
        assertEquals(ThingStatus.UNKNOWN, bridge.getStatus());
        verify(receiver).register(handler);

        handler.onMessage(message(HUB_STATUS, "HB-1"));
        assertEquals(ThingStatus.ONLINE, bridge.getStatus());
        verify(callback).stateUpdated(new ChannelUID(HUB_UID, CHANNEL_RSSI),
                new QuantityType<>(-62.0, Units.DECIBEL_MILLIWATTS));
        assertEquals("171", bridge.getProperties().get(Thing.PROPERTY_FIRMWARE_VERSION));
    }

    @Test
    public void limitsHealthUpdates() {
        ChannelUID rssi = new ChannelUID(HUB_UID, CHANNEL_RSSI);
        handler.initialize();
        handler.onMessage(message(HUB_STATUS, "HB-1"));
        handler.onMessage(message(HUB_STATUS, "HB-1"));
        verify(callback).stateUpdated(eq(rssi), any());

        handler.handleCommand(rssi, RefreshType.REFRESH);
        handler.onMessage(message(HUB_STATUS, "HB-1"));
        verify(callback, times(2)).stateUpdated(eq(rssi), any());
    }

    @Test
    public void ignoresOtherHubs() {
        handler.initialize();
        handler.onMessage(message(HUB_STATUS, "HB-2"));
        handler.onMessage(message(SENSOR_MESSAGE, "HB-2"));
        assertEquals(ThingStatus.UNKNOWN, bridge.getStatus());
        verify(tempest, never()).onMessage(any());
    }

    @Test
    public void passesSensorMessagesOn() {
        List<String> seen = new ArrayList<>();
        handler.setSensorListener(seen::add);
        handler.initialize();
        UdpMessage message = message(SENSOR_MESSAGE, "HB-1");
        handler.onMessage(message);
        assertEquals(ThingStatus.ONLINE, bridge.getStatus());
        verify(tempest).onMessage(message);
        assertEquals(List.of("ST-1"), seen);
    }

    @Test
    public void ignoresMessagesAfterDispose() {
        handler.initialize();
        handler.dispose();
        verify(receiver).unregister(handler);
        handler.onMessage(message(HUB_STATUS, "HB-1"));
        handler.onMessage(message(SENSOR_MESSAGE, "HB-1"));
        assertEquals(ThingStatus.UNKNOWN, bridge.getStatus());
        verify(tempest, never()).onMessage(any());
    }
}
