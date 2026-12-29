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
package org.openhab.binding.weatherflow.internal;

import static org.openhab.binding.weatherflow.internal.WeatherFlowBindingConstants.*;

import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.weatherflow.internal.handler.ForecastHandler;
import org.openhab.binding.weatherflow.internal.handler.HubHandler;
import org.openhab.binding.weatherflow.internal.handler.TempestHandler;
import org.openhab.binding.weatherflow.internal.udp.WeatherFlowUdpReceiver;
import org.openhab.core.i18n.UnitProvider;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.binding.BaseThingHandlerFactory;
import org.openhab.core.thing.binding.ThingHandler;
import org.openhab.core.thing.binding.ThingHandlerFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * The {@link WeatherFlowHandlerFactory} is responsible for creating thing handlers.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
@Component(configurationPid = "binding.weatherflow", service = ThingHandlerFactory.class)
public class WeatherFlowHandlerFactory extends BaseThingHandlerFactory {
    private static final Set<ThingTypeUID> SUPPORTED_THING_TYPES_UIDS = Set.of(THING_TYPE_HUB, THING_TYPE_TEMPEST,
            THING_TYPE_FORECAST);

    private final WeatherFlowUdpReceiver udpReceiver;
    private final HttpClientFactory httpClientFactory;
    private final UnitProvider unitProvider;

    @Activate
    public WeatherFlowHandlerFactory(@Reference WeatherFlowUdpReceiver udpReceiver,
            @Reference HttpClientFactory httpClientFactory, @Reference UnitProvider unitProvider) {
        this.udpReceiver = udpReceiver;
        this.httpClientFactory = httpClientFactory;
        this.unitProvider = unitProvider;
    }

    @Override
    public boolean supportsThingType(ThingTypeUID thingTypeUID) {
        return SUPPORTED_THING_TYPES_UIDS.contains(thingTypeUID);
    }

    @Override
    protected @Nullable ThingHandler createHandler(Thing thing) {
        ThingTypeUID thingTypeUID = thing.getThingTypeUID();
        if (THING_TYPE_HUB.equals(thingTypeUID)) {
            return new HubHandler((Bridge) thing, udpReceiver);
        }
        if (THING_TYPE_TEMPEST.equals(thingTypeUID)) {
            return new TempestHandler(thing);
        }
        if (THING_TYPE_FORECAST.equals(thingTypeUID)) {
            return new ForecastHandler(thing, httpClientFactory.getCommonHttpClient(), unitProvider);
        }
        return null;
    }
}
