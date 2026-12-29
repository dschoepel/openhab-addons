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

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.binding.weatherflow.internal.handler.HubHandler;
import org.openhab.core.config.discovery.AbstractThingHandlerDiscoveryService;
import org.openhab.core.config.discovery.DiscoveryResultBuilder;
import org.openhab.core.i18n.LocaleProvider;
import org.openhab.core.i18n.TranslationProvider;
import org.openhab.core.thing.ThingUID;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * Discovers the Tempests of a hub by the messages that the hub forwards.
 *
 * A Tempest is reported once, and again by a manual scan, because its messages arrive every few seconds.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
@Component(scope = ServiceScope.PROTOTYPE, service = TempestDiscoveryService.class)
public class TempestDiscoveryService extends AbstractThingHandlerDiscoveryService<HubHandler> {
    // Longer than the interval of the status messages, which a Tempest also sends when the wind is calm
    private static final int SCAN_TIMEOUT_SECONDS = 70;
    private static final String TEMPEST_PREFIX = "ST-";

    private final Set<String> reportedSerialNumbers = ConcurrentHashMap.newKeySet();
    private volatile boolean scanning;

    @Activate
    public TempestDiscoveryService(@Reference TranslationProvider i18nProvider,
            @Reference LocaleProvider localeProvider) {
        super(HubHandler.class, Set.of(THING_TYPE_TEMPEST), SCAN_TIMEOUT_SECONDS, true);
        // The super class needs both to translate the labels
        this.i18nProvider = i18nProvider;
        this.localeProvider = localeProvider;
    }

    @Override
    public void initialize() {
        thingHandler.setSensorListener(this::sensorSeen);
        super.initialize();
    }

    @Override
    public void dispose() {
        super.dispose();
        thingHandler.setSensorListener(null);
    }

    @Override
    protected void startScan() {
        reportedSerialNumbers.clear();
        scanning = true;
    }

    @Override
    protected synchronized void stopScan() {
        super.stopScan();
        scanning = false;
    }

    private void sensorSeen(String serialNumber) {
        if (!scanning && !isBackgroundDiscoveryEnabled()) {
            return;
        }
        if (serialNumber.startsWith(TEMPEST_PREFIX) && reportedSerialNumbers.add(serialNumber)) {
            ThingUID hubUID = thingHandler.getThing().getUID();
            thingDiscovered(DiscoveryResultBuilder.create(new ThingUID(THING_TYPE_TEMPEST, hubUID, serialNumber))
                    .withBridge(hubUID).withLabel("@text/discovery.tempest.label [\"" + serialNumber + "\"]")
                    .withProperty(CONFIG_SERIAL_NUMBER, serialNumber).withRepresentationProperty(CONFIG_SERIAL_NUMBER)
                    .build());
        }
    }
}
