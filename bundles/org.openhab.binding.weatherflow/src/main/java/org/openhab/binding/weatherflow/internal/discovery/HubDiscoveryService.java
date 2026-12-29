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

import static org.openhab.binding.weatherflow.internal.WeatherFlowBindingConstants.*;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.weatherflow.internal.dto.HubStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;
import org.openhab.binding.weatherflow.internal.udp.UdpMessageListener;
import org.openhab.binding.weatherflow.internal.udp.WeatherFlowUdpReceiver;
import org.openhab.core.config.discovery.AbstractDiscoveryService;
import org.openhab.core.config.discovery.DiscoveryResultBuilder;
import org.openhab.core.config.discovery.DiscoveryService;
import org.openhab.core.i18n.LocaleProvider;
import org.openhab.core.i18n.TranslationProvider;
import org.openhab.core.thing.ThingUID;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * Discovers hubs by the status messages that they broadcast.
 *
 * A hub is reported once, and again by a manual scan, because its messages arrive every few seconds.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
@Component(service = DiscoveryService.class, configurationPid = "discovery.weatherflow")
public class HubDiscoveryService extends AbstractDiscoveryService implements UdpMessageListener {
    private static final int SCAN_TIMEOUT_SECONDS = 30;

    private final WeatherFlowUdpReceiver udpReceiver;
    private final Set<String> reportedSerialNumbers = ConcurrentHashMap.newKeySet();

    @Activate
    public HubDiscoveryService(@Reference WeatherFlowUdpReceiver udpReceiver,
            @Reference TranslationProvider i18nProvider, @Reference LocaleProvider localeProvider) {
        super(Set.of(THING_TYPE_HUB), SCAN_TIMEOUT_SECONDS, true);
        this.udpReceiver = udpReceiver;
        // The super class needs both to translate the labels
        this.i18nProvider = i18nProvider;
        this.localeProvider = localeProvider;
    }

    @Activate
    @Override
    protected void activate(@Nullable Map<String, Object> configProperties) {
        super.activate(configProperties);
    }

    @Modified
    @Override
    protected void modified(@Nullable Map<String, Object> configProperties) {
        super.modified(configProperties);
    }

    @Deactivate
    @Override
    protected void deactivate() {
        super.deactivate();
        udpReceiver.unregister(this);
    }

    @Override
    protected void startBackgroundDiscovery() {
        udpReceiver.register(this);
    }

    @Override
    protected void stopBackgroundDiscovery() {
        udpReceiver.unregister(this);
    }

    @Override
    protected void startScan() {
        reportedSerialNumbers.clear();
        udpReceiver.register(this);
    }

    @Override
    protected synchronized void stopScan() {
        super.stopScan();
        if (!isBackgroundDiscoveryEnabled()) {
            udpReceiver.unregister(this);
        }
    }

    @Override
    public void onMessage(UdpMessage message) {
        String serialNumber = message.serialNumber;
        if (message instanceof HubStatusMessage && serialNumber != null && reportedSerialNumbers.add(serialNumber)) {
            thingDiscovered(DiscoveryResultBuilder.create(new ThingUID(THING_TYPE_HUB, serialNumber))
                    .withLabel("@text/discovery.hub.label [\"" + serialNumber + "\"]")
                    .withProperty(CONFIG_SERIAL_NUMBER, serialNumber).withRepresentationProperty(CONFIG_SERIAL_NUMBER)
                    .build());
        }
    }
}
