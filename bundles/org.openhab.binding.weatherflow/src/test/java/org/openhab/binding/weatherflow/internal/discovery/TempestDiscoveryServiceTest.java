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
import java.util.function.Consumer;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.openhab.binding.weatherflow.internal.handler.HubHandler;
import org.openhab.core.config.discovery.DiscoveryListener;
import org.openhab.core.config.discovery.DiscoveryResult;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ThingUID;

/**
 * Tests for {@link TempestDiscoveryService}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class TempestDiscoveryServiceTest {
    private static final ThingUID HUB_UID = new ThingUID(THING_TYPE_HUB, "HB-1");
    // The core notifies the listeners asynchronously
    private static final int WAIT_MS = 10000;

    @Test
    @SuppressWarnings("unchecked")
    public void reportsTempestOnceUntilScan() {
        Bridge bridge = mock(Bridge.class);
        when(bridge.getUID()).thenReturn(HUB_UID);
        HubHandler hubHandler = mock(HubHandler.class);
        when(hubHandler.getThing()).thenReturn(bridge);
        DiscoveryListener listener = mock(DiscoveryListener.class);
        TempestDiscoveryService service = new TempestDiscoveryService(new TestTranslationProvider(),
                () -> Locale.ENGLISH);
        service.setThingHandler(hubHandler);
        service.addDiscoveryListener(listener);
        service.initialize();

        ArgumentCaptor<Consumer<String>> sensorListener = ArgumentCaptor.forClass(Consumer.class);
        verify(hubHandler).setSensorListener(sensorListener.capture());
        Consumer<String> sensorSeen = sensorListener.getValue();
        sensorSeen.accept("ST-00000512");
        sensorSeen.accept("ST-00000512");
        sensorSeen.accept("AR-00004049");

        ArgumentCaptor<DiscoveryResult> captor = ArgumentCaptor.forClass(DiscoveryResult.class);
        verify(listener, timeout(WAIT_MS)).thingDiscovered(any(), captor.capture());
        DiscoveryResult result = captor.getValue();
        assertEquals(new ThingUID(THING_TYPE_TEMPEST, HUB_UID, "ST-00000512"), result.getThingUID());
        assertEquals("Tempest ST-00000512", result.getLabel());
        assertEquals(HUB_UID, result.getBridgeUID());

        service.startScan();
        sensorSeen.accept("ST-00000512");
        verify(listener, timeout(WAIT_MS).times(2)).thingDiscovered(any(), any());

        service.dispose();
        verify(hubHandler).setSensorListener(null);
    }
}
