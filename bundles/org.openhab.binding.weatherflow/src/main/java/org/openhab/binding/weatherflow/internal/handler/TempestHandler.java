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
import static org.openhab.core.library.unit.MetricPrefix.*;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.measure.Unit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.weatherflow.internal.TempestConfiguration;
import org.openhab.binding.weatherflow.internal.dto.DeviceStatusMessage;
import org.openhab.binding.weatherflow.internal.dto.LightningStrikeMessage;
import org.openhab.binding.weatherflow.internal.dto.PrecipitationStartMessage;
import org.openhab.binding.weatherflow.internal.dto.RapidWindMessage;
import org.openhab.binding.weatherflow.internal.dto.TempestObservationMessage;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;
import org.openhab.core.library.types.DateTimeType;
import org.openhab.core.library.types.DecimalType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.library.unit.SIUnits;
import org.openhab.core.library.unit.Units;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingStatusInfo;
import org.openhab.core.thing.binding.BaseThingHandler;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;
import org.openhab.core.types.State;
import org.openhab.core.types.UnDefType;

/**
 * The {@link TempestHandler} publishes the measurements, events and status that a Tempest sends through its hub.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class TempestHandler extends BaseThingHandler {
    private static final int MIN_TIMEOUT_MINUTES = 3;

    private final Throttle batteryThrottle = new Throttle(TimeUnit.MINUTES.toNanos(HEALTH_INTERVAL_MINUTES));
    private final Throttle healthThrottle = new Throttle(TimeUnit.MINUTES.toNanos(HEALTH_INTERVAL_MINUTES));
    private volatile String serialNumber = "";
    private volatile @Nullable Double elevation;
    // Null while the handler is disposed
    private volatile @Nullable InactivityTimer timer;
    private volatile long timeoutMinutes = MIN_TIMEOUT_MINUTES;

    public TempestHandler(Thing thing) {
        super(thing);
    }

    @Override
    public void initialize() {
        TempestConfiguration config = getConfigAs(TempestConfiguration.class);
        serialNumber = config.serialNumber.trim();
        elevation = config.elevation;
        if (serialNumber.isEmpty()) {
            updateStatus(ThingStatusDetail.CONFIGURATION_ERROR, "@text/offline.conf-error.no-serial-number");
            return;
        }
        Bridge bridge = getBridge();
        if (bridge == null) {
            updateStatus(ThingStatusDetail.BRIDGE_UNINITIALIZED);
            return;
        }
        timeoutMinutes = MIN_TIMEOUT_MINUTES;
        batteryThrottle.reset();
        healthThrottle.reset();
        timer = new InactivityTimer(scheduler, () -> updateStatus(ThingStatusDetail.COMMUNICATION_ERROR,
                "@text/offline.comm-error.no-sensor-messages"));
        if (bridge.getStatus() == ThingStatus.OFFLINE) {
            updateStatus(ThingStatusDetail.BRIDGE_OFFLINE);
        } else {
            waitForMessage();
        }
    }

    @Override
    public void dispose() {
        InactivityTimer oldTimer = timer;
        timer = null;
        if (oldTimer != null) {
            oldTimer.close();
        }
    }

    @Override
    public void bridgeStatusChanged(ThingStatusInfo bridgeStatusInfo) {
        InactivityTimer currentTimer = timer;
        if (currentTimer == null) {
            return;
        }
        if (bridgeStatusInfo.getStatus() == ThingStatus.OFFLINE) {
            currentTimer.stop();
            updateStatus(ThingStatusDetail.BRIDGE_OFFLINE);
        } else if (bridgeStatusInfo.getStatus() == ThingStatus.ONLINE
                && getThing().getStatusInfo().getStatusDetail() == ThingStatusDetail.BRIDGE_OFFLINE) {
            waitForMessage();
        }
    }

    private void waitForMessage() {
        updateStatus(ThingStatus.UNKNOWN);
        InactivityTimer currentTimer = timer;
        if (currentTimer != null) {
            currentTimer.restart(timeoutMinutes);
        }
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        // The Tempest cannot be asked for its measurements, but its next message brings them
        if (command instanceof RefreshType) {
            batteryThrottle.reset();
            healthThrottle.reset();
        }
    }

    boolean hasSerialNumber(String otherSerialNumber) {
        return serialNumber.equalsIgnoreCase(otherSerialNumber);
    }

    void onMessage(UdpMessage message) {
        InactivityTimer currentTimer = timer;
        if (currentTimer == null) {
            return;
        }
        if (getThing().getStatus() != ThingStatus.ONLINE) {
            updateStatus(ThingStatus.ONLINE);
        }
        if (message instanceof TempestObservationMessage observations) {
            publish(observations);
        } else if (message instanceof RapidWindMessage rapidWind) {
            publish(rapidWind);
        } else if (message instanceof DeviceStatusMessage status) {
            publish(status);
        } else if (message instanceof LightningStrikeMessage strike) {
            publish(strike);
        } else if (message instanceof PrecipitationStartMessage) {
            triggerChannel(CHANNEL_PRECIPITATION_START);
        }
        currentTimer.restart(timeoutMinutes);
    }

    private void publish(TempestObservationMessage message) {
        List<@Nullable List<@Nullable Double>> observations = message.obs;
        if (observations == null) {
            return;
        }
        for (List<@Nullable Double> values : observations) {
            if (values == null) {
                continue;
            }
            // The positions of the values are defined by the UDP API
            updateState(CHANNEL_OBSERVATION_TIME, time(values, 0));
            updateState(CHANNEL_WIND_LULL, quantity(values, 1, Units.METRE_PER_SECOND));
            updateState(CHANNEL_WIND_SPEED, quantity(values, 2, Units.METRE_PER_SECOND));
            updateState(CHANNEL_WIND_GUST, quantity(values, 3, Units.METRE_PER_SECOND));
            updateState(CHANNEL_WIND_DIRECTION, quantity(values, 4, Units.DEGREE_ANGLE));
            updateState(CHANNEL_WIND_SAMPLE_INTERVAL, quantity(values, 5, Units.SECOND));
            updateState(CHANNEL_PRESSURE, quantity(values, 6, HECTO(SIUnits.PASCAL)));
            updateState(CHANNEL_TEMPERATURE, quantity(values, 7, SIUnits.CELSIUS));
            updateState(CHANNEL_HUMIDITY, quantity(values, 8, Units.PERCENT));
            updateState(CHANNEL_ILLUMINANCE, quantity(values, 9, Units.LUX));
            updateState(CHANNEL_UV_INDEX, number(values, 10));
            updateState(CHANNEL_SOLAR_RADIATION, quantity(values, 11, Units.IRRADIANCE));
            updateState(CHANNEL_PRECIPITATION, quantity(values, 12, MILLI(SIUnits.METRE)));
            updateState(CHANNEL_PRECIPITATION_TYPE, precipitationType(value(values, 13)));
            updateState(CHANNEL_LIGHTNING_DISTANCE, quantity(values, 14, KILO(SIUnits.METRE)));
            updateState(CHANNEL_LIGHTNING_COUNT, number(values, 15));
            if (batteryThrottle.pass(System.nanoTime())) {
                updateState(CHANNEL_BATTERY_VOLTAGE, quantity(values, 16, Units.VOLT));
            }
            updateState(CHANNEL_REPORT_INTERVAL, quantity(values, 17, Units.MINUTE));
            publishDerivedValues(values);

            Double reportInterval = value(values, 17);
            if (reportInterval != null) {
                // The Tempest reports less often when its battery is low
                timeoutMinutes = Math.max(MIN_TIMEOUT_MINUTES, 2 * reportInterval.longValue() + 1);
            }
        }
    }

    private void publishDerivedValues(List<@Nullable Double> values) {
        Double windSpeed = value(values, 2);
        Double pressure = value(values, 6);
        Double temperature = value(values, 7);
        Double humidity = value(values, 8);
        Double precipitation = value(values, 12);
        Double reportInterval = value(values, 17);
        Double currentElevation = elevation;

        Double dewPoint = null;
        Double wetBulb = null;
        Double feelsLike = null;
        if (temperature != null && humidity != null && humidity > 0) {
            dewPoint = DerivedValues.dewPoint(temperature, humidity);
            if (pressure != null) {
                wetBulb = DerivedValues.wetBulb(temperature, humidity, pressure);
            }
            if (windSpeed != null) {
                feelsLike = DerivedValues.feelsLike(temperature, humidity, windSpeed);
            }
        }
        updateState(CHANNEL_DEW_POINT, rounded(dewPoint, SIUnits.CELSIUS));
        updateState(CHANNEL_WET_BULB, rounded(wetBulb, SIUnits.CELSIUS));
        updateState(CHANNEL_FEELS_LIKE, rounded(feelsLike, SIUnits.CELSIUS));
        updateState(CHANNEL_SEA_LEVEL_PRESSURE,
                rounded(pressure == null || pressure <= 0 || currentElevation == null ? null
                        : DerivedValues.seaLevelPressure(pressure, currentElevation), HECTO(SIUnits.PASCAL)));
        updateState(CHANNEL_PRECIPITATION_RATE,
                rounded(precipitation == null || reportInterval == null || reportInterval <= 0 ? null
                        : precipitation * 60 / reportInterval, Units.MILLIMETRE_PER_HOUR));
    }

    private void publish(RapidWindMessage message) {
        List<@Nullable Double> values = message.ob;
        if (values != null) {
            updateState(CHANNEL_RAPID_WIND_SPEED, quantity(values, 1, Units.METRE_PER_SECOND));
            updateState(CHANNEL_RAPID_WIND_DIRECTION, quantity(values, 2, Units.DEGREE_ANGLE));
        }
    }

    private void publish(LightningStrikeMessage message) {
        List<@Nullable Double> values = message.evt;
        if (values != null) {
            // The states come first, so that a rule can use them
            updateState(CHANNEL_LAST_STRIKE_TIME, time(values, 0));
            updateState(CHANNEL_LAST_STRIKE_DISTANCE, quantity(values, 1, KILO(SIUnits.METRE)));
            updateState(CHANNEL_LAST_STRIKE_ENERGY, number(values, 2));
        }
        triggerChannel(CHANNEL_LIGHTNING_STRIKE);
    }

    private void publish(DeviceStatusMessage message) {
        Integer sensorStatus = message.sensorStatus;
        if (sensorStatus != null) {
            updateState(CHANNEL_SENSOR_STATUS, new StringType(SensorStatus.describe(sensorStatus)));
        }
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
        Double hubRssi = message.hubRssi;
        if (hubRssi != null) {
            updateState(CHANNEL_HUB_RSSI, new QuantityType<>(hubRssi, Units.DECIBEL_MILLIWATTS));
        }
        Long uptime = message.uptime;
        if (uptime != null) {
            updateState(CHANNEL_UPTIME, new QuantityType<>(uptime, Units.SECOND));
        }
    }

    private static @Nullable Double value(List<@Nullable Double> values, int index) {
        return index < values.size() ? values.get(index) : null;
    }

    private static State quantity(List<@Nullable Double> values, int index, Unit<?> unit) {
        Double value = value(values, index);
        return value == null ? UnDefType.UNDEF : new QuantityType<>(value, unit);
    }

    private static State rounded(@Nullable Double value, Unit<?> unit) {
        return value == null ? UnDefType.UNDEF : new QuantityType<>(Math.round(value * 100) / 100.0, unit);
    }

    private static State number(List<@Nullable Double> values, int index) {
        Double value = value(values, index);
        return value == null ? UnDefType.UNDEF : new DecimalType(value);
    }

    private static State time(List<@Nullable Double> values, int index) {
        Double value = value(values, index);
        return value == null ? UnDefType.UNDEF : new DateTimeType(Instant.ofEpochSecond(value.longValue()));
    }

    private static State precipitationType(@Nullable Double value) {
        String type = value == null ? null : switch (value.intValue()) {
            case 0 -> "NONE";
            case 1 -> "RAIN";
            case 2 -> "HAIL";
            case 3 -> "RAIN_HAIL";
            default -> null;
        };
        return type == null ? UnDefType.UNDEF : new StringType(type);
    }
}
