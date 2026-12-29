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
package org.openhab.binding.weatherflow.internal.discovery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.openhab.binding.weatherflow.internal.WeatherFlowBindingConstants.*;

import java.util.Locale;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.openhab.binding.weatherflow.internal.dto.HubStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.RapidWindMessage;
import org.openhab.binding.weatherflow.internal.udp.WeatherFlowUdpReceiver;
import org.openhab.core.config.discovery.DiscoveryListener;
import org.openhab.core.config.discovery.DiscoveryResult;
import org.openhab.core.thing.ThingUID;

/**
 * Tests for {@link HubDiscoveryService}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class HubDiscoveryServiceTest {
    // The core notifies the listeners asynchronously
    private static final int WAIT_MS = 10000;

    private final WeatherFlowUdpReceiver receiver = mock(WeatherFlowUdpReceiver.class);
    private final DiscoveryListener listener = mock(DiscoveryListener.class);
    private final HubDiscoveryService service = new HubDiscoveryService(receiver, new TestTranslationProvider(),
            () -> Locale.ENGLISH);

    @BeforeEach
    public void setUp() {
        service.addDiscoveryListener(listener);
        service.activate(null);
    }

    @AfterEach
    public void tearDown() {
        service.deactivate();
    }

    private static HubStatusMessage hubStatus() {
        HubStatusMessage message = new HubStatusMessage();
        message.serialNumber = "HB-00013030";
        return message;
    }

    @Test
    public void reportsHubOnceUntilScan() {
        verify(receiver).register(service);
        service.onMessage(hubStatus());
        service.onMessage(hubStatus());

        ArgumentCaptor<DiscoveryResult> captor = ArgumentCaptor.forClass(DiscoveryResult.class);
        verify(listener, timeout(WAIT_MS)).thingDiscovered(any(), captor.capture());
        DiscoveryResult result = captor.getValue();
        assertEquals(new ThingUID(THING_TYPE_HUB, "HB-00013030"), result.getThingUID());
        assertEquals("Tempest Hub HB-00013030", result.getLabel());
        assertEquals("HB-00013030", result.getProperties().get(CONFIG_SERIAL_NUMBER));
        assertEquals(CONFIG_SERIAL_NUMBER, result.getRepresentationProperty());

        service.startScan();
        service.onMessage(hubStatus());
        verify(listener, timeout(WAIT_MS).times(2)).thingDiscovered(any(), any());
    }

    @Test
    public void ignoresOtherMessages() {
        RapidWindMessage message = new RapidWindMessage();
        message.serialNumber = "ST-1";
        service.onMessage(message);
        service.onMessage(new HubStatusMessage());
        verify(listener, after(200).never()).thingDiscovered(any(), any());
    }

    @Test
    public void stopsReceivingOnDeactivate() {
        service.deactivate();
        verify(receiver, atLeastOnce()).unregister(service);
    }
}
