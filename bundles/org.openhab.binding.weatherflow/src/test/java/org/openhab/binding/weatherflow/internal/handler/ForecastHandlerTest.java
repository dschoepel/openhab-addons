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

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.openhab.core.config.core.Configuration;
import org.openhab.core.i18n.UnitProvider;
import org.openhab.core.library.types.DateTimeType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.library.unit.ImperialUnits;
import org.openhab.core.library.unit.SIUnits;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingStatusInfo;
import org.openhab.core.thing.ThingUID;
import org.openhab.core.thing.binding.ThingHandlerCallback;
import org.openhab.core.thing.binding.builder.ThingBuilder;
import org.openhab.core.types.RefreshType;
import org.openhab.core.types.TimeSeries;
import org.openhab.core.types.UnDefType;

import com.sun.net.httpserver.HttpServer;

/**
 * Tests for {@link ForecastHandler}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class ForecastHandlerTest {
    private static final int WAIT_MS = 20000;
    private static final ThingUID THING_UID = new ThingUID(THING_TYPE_FORECAST, "home");
    private static final String FORECAST = """
            {"location_name":"Home","current_conditions":{"time":1655393723,"conditions":"Cloudy","icon":"cloudy",
            "air_temperature":68.5,"station_pressure":30.1,"wind_avg":5.0,"precip_accum_local_day":0.71,
            "lightning_strike_last_distance":6,"lightning_strike_last_epoch":1655379028},
            "forecast":{"daily":[{"day_start_local":1655352000,"conditions":"Rain Likely","air_temp_high":77.0,
            "air_temp_low":62.0,"precip_probability":70,"sunrise":1655371893,"sunset":1655426360}],
            "hourly":[{"time":1655395200,"air_temperature":69.0},{"time":1655398800,"air_temperature":70.0},
            {"air_temperature":71.0}]}}
            """;

    private final ThingHandlerCallback callback = mock(ThingHandlerCallback.class);
    private final UnitProvider unitProvider = mock(UnitProvider.class);
    private final HttpClient httpClient = new HttpClient();
    private volatile int httpStatus = 200;
    private volatile String answer = FORECAST;
    private volatile String query = "";
    private @Nullable HttpServer server;
    private @Nullable ForecastHandler handler;

    @BeforeEach
    public void setUp() throws Exception {
        HttpServer newServer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server = newServer;
        newServer.createContext("/", exchange -> {
            query = exchange.getRequestURI().getRawQuery();
            byte[] body = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(httpStatus, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        newServer.start();
        httpClient.start();
        doReturn(ImperialUnits.getInstance()).when(unitProvider).getMeasurementSystem();
        when(callback.isChannelLinked(any())).thenReturn(true);
    }

    @AfterEach
    public void tearDown() throws Exception {
        ForecastHandler currentHandler = handler;
        if (currentHandler != null) {
            currentHandler.dispose();
        }
        httpClient.stop();
        HttpServer currentServer = server;
        if (currentServer != null) {
            currentServer.stop(0);
        }
    }

    private ForecastHandler initialize(Map<String, Object> config) throws IOException {
        HttpServer currentServer = server;
        assertNotNull(currentServer);
        Thing thing = ThingBuilder.create(THING_TYPE_FORECAST, THING_UID).withConfiguration(new Configuration(config))
                .build();
        ForecastHandler newHandler = new ForecastHandler(thing, httpClient, unitProvider,
                "http://127.0.0.1:" + currentServer.getAddress().getPort() + "/forecast");
        handler = newHandler;
        newHandler.setCallback(callback);
        newHandler.initialize();
        return newHandler;
    }

    private ForecastHandler initialize() throws IOException {
        return initialize(Map.of("stationId", 12345, "token", "secret-token"));
    }

    private ThingStatusInfo verifyStatus(ThingStatus status, ThingStatusDetail detail) {
        ArgumentCaptor<ThingStatusInfo> captor = ArgumentCaptor.forClass(ThingStatusInfo.class);
        verify(callback, timeout(WAIT_MS)).statusUpdated(any(),
                argThat(info -> info.getStatus() == status && info.getStatusDetail() == detail));
        verify(callback, atLeastOnce()).statusUpdated(any(), captor.capture());
        return captor.getValue();
    }

    private static ChannelUID channel(String group, String id) {
        return new ChannelUID(THING_UID, group, id);
    }

    @Test
    public void publishesForecastInUsUnits() throws Exception {
        initialize();
        verifyStatus(ThingStatus.ONLINE, ThingStatusDetail.NONE);
        assertTrue(query.contains("station_id=12345") && query.contains("token=secret-token")
                && query.contains("units_temp=f") && query.contains("units_distance=mi"), query);

        verify(callback, timeout(WAIT_MS)).stateUpdated(channel(GROUP_STATION, CHANNEL_NAME), new StringType("Home"));
        verify(callback, timeout(WAIT_MS)).stateUpdated(channel(GROUP_CURRENT, CHANNEL_TEMPERATURE),
                new QuantityType<>("68.5 °F"));
        verify(callback, timeout(WAIT_MS)).stateUpdated(channel(GROUP_CURRENT, CHANNEL_PRECIPITATION_TODAY),
                new QuantityType<>("0.71 in"));
        verify(callback, timeout(WAIT_MS)).stateUpdated(channel(GROUP_CURRENT, CHANNEL_DEW_POINT), UnDefType.UNDEF);

        ArgumentCaptor<TimeSeries> hourly = ArgumentCaptor.forClass(TimeSeries.class);
        verify(callback, timeout(WAIT_MS)).sendTimeSeries(eq(channel(GROUP_HOURLY, CHANNEL_TEMPERATURE)),
                hourly.capture());
        List<TimeSeries.Entry> entries = hourly.getValue().getStates().toList();
        assertEquals(2, entries.size());
        assertEquals(Instant.ofEpochSecond(1655398800), entries.get(1).timestamp());
        assertEquals(new QuantityType<>("70 °F"), entries.get(1).state());

        ArgumentCaptor<TimeSeries> sunrise = ArgumentCaptor.forClass(TimeSeries.class);
        verify(callback, timeout(WAIT_MS)).sendTimeSeries(eq(channel(GROUP_DAILY, CHANNEL_SUNRISE)), sunrise.capture());
        assertEquals(new DateTimeType(Instant.ofEpochSecond(1655371893)),
                sunrise.getValue().getStates().toList().getFirst().state());
    }

    @Test
    public void requestsMetricUnits() throws Exception {
        doReturn(SIUnits.getInstance()).when(unitProvider).getMeasurementSystem();
        initialize();
        verifyStatus(ThingStatus.ONLINE, ThingStatusDetail.NONE);
        assertTrue(query.contains("units_temp=c") && query.contains("units_wind=mps"), query);
        verify(callback, timeout(WAIT_MS)).stateUpdated(channel(GROUP_CURRENT, CHANNEL_WIND_SPEED),
                new QuantityType<>("5 m/s"));
    }

    @Test
    public void refreshPublishesOnlyItsGroupAgain() throws Exception {
        ForecastHandler current = initialize();
        // The last state of the publishing order
        verify(callback, timeout(WAIT_MS)).sendTimeSeries(eq(channel(GROUP_DAILY, CHANNEL_SUNSET)), any());
        clearInvocations(callback);
        current.handleCommand(channel(GROUP_STATION, CHANNEL_NAME), RefreshType.REFRESH);
        verify(callback).stateUpdated(channel(GROUP_STATION, CHANNEL_NAME), new StringType("Home"));
        verify(callback, never()).stateUpdated(eq(channel(GROUP_STATION, CHANNEL_JSON)), any());
        verify(callback, never()).sendTimeSeries(any(), any());

        current.handleCommand(channel(GROUP_DAILY, CHANNEL_HIGH_TEMPERATURE), RefreshType.REFRESH);
        verify(callback).sendTimeSeries(eq(channel(GROUP_DAILY, CHANNEL_HIGH_TEMPERATURE)), any());
        verify(callback).sendTimeSeries(any(), any());
    }

    @Test
    public void reportsConfigurationErrors() throws Exception {
        initialize(Map.of("token", "secret-token"));
        assertEquals("@text/offline.conf-error.no-station-id",
                verifyStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR).getDescription());
        clearInvocations(callback);
        initialize(Map.of("stationId", 1));
        assertEquals("@text/offline.conf-error.no-token",
                verifyStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR).getDescription());
    }

    @Test
    public void reportsRejectedToken() throws Exception {
        httpStatus = 401;
        initialize();
        assertEquals("@text/offline.conf-error.token-rejected",
                verifyStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR).getDescription());
    }

    @Test
    public void reportsUnknownStation() throws Exception {
        httpStatus = 404;
        initialize();
        verifyStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR);
    }

    @Test
    public void reportsInvalidForecast() throws Exception {
        for (String invalid : List.of("", "no json", "{}", "{\"forecast\":[]}")) {
            answer = invalid;
            initialize();
            verifyStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR);
            clearInvocations(callback);
        }
    }
}
