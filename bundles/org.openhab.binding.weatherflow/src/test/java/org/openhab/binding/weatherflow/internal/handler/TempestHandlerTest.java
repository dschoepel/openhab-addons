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

import java.time.Instant;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;
import org.openhab.binding.weatherflow.internal.udp.UdpMessageParser;
import org.openhab.core.config.core.Configuration;
import org.openhab.core.library.types.DateTimeType;
import org.openhab.core.library.types.DecimalType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingStatusInfo;
import org.openhab.core.thing.ThingUID;
import org.openhab.core.thing.binding.ThingHandlerCallback;
import org.openhab.core.thing.binding.builder.BridgeBuilder;
import org.openhab.core.thing.binding.builder.ThingBuilder;
import org.openhab.core.types.State;
import org.openhab.core.types.UnDefType;

/**
 * Tests for {@link TempestHandler}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class TempestHandlerTest {
    private static final ThingUID HUB_UID = new ThingUID(THING_TYPE_HUB, "hub");
    private static final ThingUID TEMPEST_UID = new ThingUID(THING_TYPE_TEMPEST, HUB_UID, "tempest");
    private static final ThingStatusInfo BRIDGE_ONLINE = new ThingStatusInfo(ThingStatus.ONLINE, ThingStatusDetail.NONE,
            null);
    private static final ThingStatusInfo BRIDGE_OFFLINE = new ThingStatusInfo(ThingStatus.OFFLINE,
            ThingStatusDetail.COMMUNICATION_ERROR, null);
    private static final String WIND = "{\"type\":\"rapid_wind\",\"ob\":[1493322445,2.3,128]}";

    private final ThingHandlerCallback callback = mock(ThingHandlerCallback.class);
    private final Bridge bridge = BridgeBuilder.create(THING_TYPE_HUB, HUB_UID).build();
    private final Thing thing = ThingBuilder.create(THING_TYPE_TEMPEST, TEMPEST_UID).withBridge(HUB_UID)
            .withConfiguration(new Configuration(Map.of(CONFIG_SERIAL_NUMBER, "ST-1", "elevation", 230))).build();
    private final TempestHandler handler = new TempestHandler(thing);

    @BeforeEach
    public void setUp() {
        doAnswer(invocation -> {
            Thing updated = invocation.getArgument(0);
            updated.setStatusInfo(invocation.getArgument(1));
            return null;
        }).when(callback).statusUpdated(any(), any());
        when(callback.getBridge(HUB_UID)).thenReturn(bridge);
        bridge.setStatusInfo(BRIDGE_ONLINE);
        handler.setCallback(callback);
    }

    @AfterEach
    public void tearDown() {
        handler.dispose();
    }

    private void receive(String json) {
        UdpMessage message = UdpMessageParser.parse(json);
        assertNotNull(message);
        handler.onMessage(message);
    }

    private void verifyState(String channel, State state) {
        verify(callback).stateUpdated(new ChannelUID(TEMPEST_UID, channel), state);
    }

    @Test
    public void publishesObservation() {
        handler.initialize();
        assertEquals(ThingStatus.UNKNOWN, thing.getStatus());
        receive("""
                {"type":"obs_st","obs":[[1588948614,0.18,0.22,0.27,144,6,1017.57,22.37,50.26,328,0.03,3,0.5,1,12,2,2.41,1]]}
                """);

        assertEquals(ThingStatus.ONLINE, thing.getStatus());
        verifyState(CHANNEL_OBSERVATION_TIME, new DateTimeType(Instant.ofEpochSecond(1588948614)));
        verifyState(CHANNEL_WIND_LULL, new QuantityType<>("0.18 m/s"));
        verifyState(CHANNEL_WIND_SPEED, new QuantityType<>("0.22 m/s"));
        verifyState(CHANNEL_WIND_GUST, new QuantityType<>("0.27 m/s"));
        verifyState(CHANNEL_WIND_DIRECTION, new QuantityType<>("144 °"));
        verifyState(CHANNEL_WIND_SAMPLE_INTERVAL, new QuantityType<>("6 s"));
        verifyState(CHANNEL_PRESSURE, new QuantityType<>("1017.57 hPa"));
        verifyState(CHANNEL_TEMPERATURE, new QuantityType<>("22.37 °C"));
        verifyState(CHANNEL_HUMIDITY, new QuantityType<>("50.26 %"));
        verifyState(CHANNEL_ILLUMINANCE, new QuantityType<>("328 lx"));
        verifyState(CHANNEL_UV_INDEX, new DecimalType(0.03));
        verifyState(CHANNEL_SOLAR_RADIATION, new QuantityType<>("3 W/m²"));
        verifyState(CHANNEL_PRECIPITATION, new QuantityType<>("0.5 mm"));
        verifyState(CHANNEL_PRECIPITATION_TYPE, new StringType("RAIN"));
        verifyState(CHANNEL_LIGHTNING_DISTANCE, new QuantityType<>("12 km"));
        verifyState(CHANNEL_LIGHTNING_COUNT, new DecimalType(2));
        verifyState(CHANNEL_BATTERY_VOLTAGE, new QuantityType<>("2.41 V"));
        verifyState(CHANNEL_REPORT_INTERVAL, new QuantityType<>("1 min"));

        verifyState(CHANNEL_SEA_LEVEL_PRESSURE, new QuantityType<>("1045.6 hPa"));
        verifyState(CHANNEL_FEELS_LIKE, new QuantityType<>("22.37 °C"));
        verifyState(CHANNEL_DEW_POINT, new QuantityType<>("11.52 °C"));
        verifyState(CHANNEL_WET_BULB, new QuantityType<>("15.88 °C"));
        verifyState(CHANNEL_PRECIPITATION_RATE, new QuantityType<>("30 mm/h"));
    }

    @Test
    public void publishesMissingValuesAsUndefined() {
        handler.initialize();
        receive("{\"type\":\"obs_st\",\"obs\":[null,[1588948614,null,0.22]]}");

        verifyState(CHANNEL_WIND_LULL, UnDefType.UNDEF);
        verifyState(CHANNEL_WIND_SPEED, new QuantityType<>("0.22 m/s"));
        verifyState(CHANNEL_TEMPERATURE, UnDefType.UNDEF);
        verifyState(CHANNEL_PRECIPITATION_TYPE, UnDefType.UNDEF);
        verifyState(CHANNEL_SEA_LEVEL_PRESSURE, UnDefType.UNDEF);
        verifyState(CHANNEL_FEELS_LIKE, UnDefType.UNDEF);
        verifyState(CHANNEL_PRECIPITATION_RATE, UnDefType.UNDEF);
    }

    @Test
    public void limitsHealthUpdatesButNotSensorProblems() {
        handler.initialize();
        receive("{\"type\":\"device_status\",\"uptime\":60,\"sensor_status\":0}");
        receive("{\"type\":\"device_status\",\"uptime\":120,\"sensor_status\":64}");
        verifyState(CHANNEL_UPTIME, new QuantityType<>("60 s"));
        verify(callback, never()).stateUpdated(new ChannelUID(TEMPEST_UID, CHANNEL_UPTIME),
                new QuantityType<>("120 s"));
        verifyState(CHANNEL_SENSOR_STATUS, new StringType("Wind sensor failed"));
    }

    @Test
    public void publishesRapidWind() {
        handler.initialize();
        receive(WIND);
        verifyState(CHANNEL_RAPID_WIND_SPEED, new QuantityType<>("2.3 m/s"));
        verifyState(CHANNEL_RAPID_WIND_DIRECTION, new QuantityType<>("128 °"));
        verify(callback, never()).stateUpdated(eq(new ChannelUID(TEMPEST_UID, CHANNEL_WIND_SPEED)), any());
    }

    @Test
    public void updatesStrikeStatesBeforeTrigger() {
        handler.initialize();
        receive("{\"type\":\"evt_strike\",\"evt\":[1493322445,27,3848]}");

        InOrder order = inOrder(callback);
        order.verify(callback).stateUpdated(new ChannelUID(TEMPEST_UID, CHANNEL_LAST_STRIKE_DISTANCE),
                new QuantityType<>("27 km"));
        order.verify(callback).stateUpdated(new ChannelUID(TEMPEST_UID, CHANNEL_LAST_STRIKE_ENERGY),
                new DecimalType(3848));
        order.verify(callback).channelTriggered(thing, new ChannelUID(TEMPEST_UID, CHANNEL_LIGHTNING_STRIKE), "");
    }

    @Test
    public void triggersPrecipitationStart() {
        handler.initialize();
        receive("{\"type\":\"evt_precip\",\"evt\":[1493322445]}");
        verify(callback).channelTriggered(thing, new ChannelUID(TEMPEST_UID, CHANNEL_PRECIPITATION_START), "");
    }

    @Test
    public void publishesDeviceStatus() {
        handler.initialize();
        receive("""
                {"type":"device_status","timestamp":1510855923,"uptime":2189,"firmware_revision":17,"rssi":-17,
                "hub_rssi":-87,"sensor_status":576}
                """);
        verifyState(CHANNEL_RSSI, new QuantityType<>("-17 dBm"));
        verifyState(CHANNEL_HUB_RSSI, new QuantityType<>("-87 dBm"));
        verifyState(CHANNEL_UPTIME, new QuantityType<>("2189 s"));
        verifyState(CHANNEL_SENSOR_STATUS, new StringType("Wind sensor failed"));
        assertEquals("17", thing.getProperties().get(Thing.PROPERTY_FIRMWARE_VERSION));
    }

    @Test
    public void describesSensorStatus() {
        assertEquals("OK", SensorStatus.describe(0));
        assertEquals("OK", SensorStatus.describe(0x200 | 0x10000));
        assertEquals("Lightning noise, Power booster depleted", SensorStatus.describe(0x2 | 0x8000));
    }

    @Test
    public void followsHubStatus() {
        bridge.setStatusInfo(BRIDGE_OFFLINE);
        handler.initialize();
        assertEquals(ThingStatusDetail.BRIDGE_OFFLINE, thing.getStatusInfo().getStatusDetail());

        // The message that brings the hub back can arrive before the status change of the hub
        receive(WIND);
        assertEquals(ThingStatus.ONLINE, thing.getStatus());
        handler.bridgeStatusChanged(BRIDGE_ONLINE);
        assertEquals(ThingStatus.ONLINE, thing.getStatus());

        handler.bridgeStatusChanged(BRIDGE_OFFLINE);
        assertEquals(ThingStatusDetail.BRIDGE_OFFLINE, thing.getStatusInfo().getStatusDetail());
        handler.bridgeStatusChanged(BRIDGE_ONLINE);
        assertEquals(ThingStatus.UNKNOWN, thing.getStatus());
    }

    @Test
    public void ignoresMessagesAfterDispose() {
        handler.initialize();
        handler.dispose();
        receive(WIND);
        assertEquals(ThingStatus.UNKNOWN, thing.getStatus());
        verify(callback, never()).stateUpdated(any(), any());
    }
}
