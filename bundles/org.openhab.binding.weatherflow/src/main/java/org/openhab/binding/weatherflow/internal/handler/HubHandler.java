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

import static org.openhab.binding.weatherflow.internal.WeatherFlowBindingConstants.*;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.weatherflow.internal.DeviceConfiguration;
import org.openhab.binding.weatherflow.internal.discovery.TempestDiscoveryService;
import org.openhab.binding.weatherflow.internal.dto.HubStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;
import org.openhab.binding.weatherflow.internal.udp.UdpMessageListener;
import org.openhab.binding.weatherflow.internal.udp.WeatherFlowUdpReceiver;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.unit.Units;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseBridgeHandler;
import org.openhab.core.thing.binding.ThingHandlerService;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;

/**
 * The {@link HubHandler} publishes the status of a hub and passes the messages of its sensors to their handlers.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class HubHandler extends BaseBridgeHandler implements UdpMessageListener {
    private static final int TIMEOUT_MINUTES = 3;

    private final WeatherFlowUdpReceiver udpReceiver;
    private final Throttle healthThrottle = new Throttle(TimeUnit.MINUTES.toNanos(HEALTH_INTERVAL_MINUTES));
    private volatile String serialNumber = "";
    // Null while the handler is disposed
    private volatile @Nullable InactivityTimer timer;
    private volatile @Nullable Consumer<String> sensorListener;

    public HubHandler(Bridge bridge, WeatherFlowUdpReceiver udpReceiver) {
        super(bridge);
        this.udpReceiver = udpReceiver;
    }

    @Override
    public void initialize() {
        serialNumber = getConfigAs(DeviceConfiguration.class).serialNumber.trim();
        if (serialNumber.isEmpty()) {
            updateStatus(ThingStatusDetail.CONFIGURATION_ERROR, "@text/offline.conf-error.no-serial-number");
            return;
        }
        updateStatus(ThingStatus.UNKNOWN);
        healthThrottle.reset();
        InactivityTimer newTimer = new InactivityTimer(scheduler,
                () -> updateStatus(ThingStatusDetail.COMMUNICATION_ERROR, "@text/offline.comm-error.no-hub-messages"));
        timer = newTimer;
        newTimer.restart(TIMEOUT_MINUTES);
        udpReceiver.register(this);
    }

    @Override
    public void dispose() {
        udpReceiver.unregister(this);
        InactivityTimer oldTimer = timer;
        timer = null;
        if (oldTimer != null) {
            oldTimer.close();
        }
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        // The hub cannot be asked for its status, but it sends it every few seconds
        if (command instanceof RefreshType) {
            healthThrottle.reset();
        }
    }

    @Override
    public Collection<Class<? extends ThingHandlerService>> getServices() {
        return Set.of(TempestDiscoveryService.class);
    }

    /**
     * Sets the listener that receives the serial number of the sensor with every sensor message of this hub.
     */
    public void setSensorListener(@Nullable Consumer<String> sensorListener) {
        this.sensorListener = sensorListener;
    }

    @Override
    public void onMessage(UdpMessage message) {
        InactivityTimer currentTimer = timer;
        String sender = message.serialNumber;
        boolean ownMessage = serialNumber.equalsIgnoreCase(sender);
        if (currentTimer == null || sender == null
                || !ownMessage && !serialNumber.equalsIgnoreCase(message.hubSerialNumber)) {
            return;
        }
        currentTimer.restart(TIMEOUT_MINUTES);
        if (getThing().getStatus() != ThingStatus.ONLINE) {
            updateStatus(ThingStatus.ONLINE);
        }
        if (message instanceof HubStatusMessage hubStatus) {
            publish(hubStatus);
        } else if (!ownMessage) {
            forward(sender, message);
        }
    }

    private void publish(HubStatusMessage message) {
        String firmware = message.firmwareRevision;
        if (firmware != null) {
            updateProperty(Thing.PROPERTY_FIRMWARE_VERSION, firmware);
        }
        if (!healthThrottle.pass(System.nanoTime())) {
            return;
        }
        Double rssi = message.rssi;
        if (rssi != null) {
            updateState(CHANNEL_RSSI, new QuantityType<>(rssi, Units.DECIBEL_MILLIWATTS));
        }
        Long uptime = message.uptime;
        if (uptime != null) {
            updateState(CHANNEL_UPTIME, new QuantityType<>(uptime, Units.SECOND));
        }
    }

    private void forward(String sender, UdpMessage message) {
        Consumer<String> currentListener = sensorListener;
        if (currentListener != null) {
            currentListener.accept(sender);
        }
        for (Thing sensor : getThing().getThings()) {
            if (sensor.getHandler() instanceof TempestHandler handler && handler.hasSerialNumber(sender)) {
                handler.onMessage(message);
            }
        }
    }
}
