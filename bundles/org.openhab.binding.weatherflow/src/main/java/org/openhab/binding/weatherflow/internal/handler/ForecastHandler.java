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

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import javax.measure.Unit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.eclipse.jetty.client.HttpClient;
import org.openhab.binding.weatherflow.internal.ForecastConfiguration;
import org.openhab.binding.weatherflow.internal.dto.CurrentConditions;
import org.openhab.binding.weatherflow.internal.dto.DailyForecast;
import org.openhab.binding.weatherflow.internal.dto.Forecast;
import org.openhab.binding.weatherflow.internal.dto.ForecastResponse;
import org.openhab.binding.weatherflow.internal.dto.HourlyForecast;
import org.openhab.binding.weatherflow.internal.forecast.ForecastApi;
import org.openhab.binding.weatherflow.internal.forecast.ForecastException;
import org.openhab.binding.weatherflow.internal.forecast.ForecastUnits;
import org.openhab.core.i18n.UnitProvider;
import org.openhab.core.library.types.DateTimeType;
import org.openhab.core.library.types.DecimalType;
import org.openhab.core.library.types.QuantityType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.library.unit.ImperialUnits;
import org.openhab.core.library.unit.Units;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseThingHandler;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;
import org.openhab.core.types.State;
import org.openhab.core.types.TimeSeries;
import org.openhab.core.types.UnDefType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

/**
 * The {@link ForecastHandler} requests the forecast of a station regularly and publishes it.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class ForecastHandler extends BaseThingHandler {
    private static final int MIN_REFRESH_MINUTES = 5;
    private static final Gson GSON = new Gson();

    private final Logger logger = LoggerFactory.getLogger(ForecastHandler.class);
    private final HttpClient httpClient;
    private final UnitProvider unitProvider;
    private final String url;

    // A new instance for each initialization: a request that uses an older one is stale
    private volatile @Nullable ForecastApi api;
    private volatile @Nullable Result lastResult;
    private @Nullable ScheduledFuture<?> refreshJob;

    private record Result(String json, ForecastResponse response, ForecastUnits units) {
    }

    public ForecastHandler(Thing thing, HttpClient httpClient, UnitProvider unitProvider) {
        this(thing, httpClient, unitProvider, ForecastApi.FORECAST_URL);
    }

    ForecastHandler(Thing thing, HttpClient httpClient, UnitProvider unitProvider, String url) {
        super(thing);
        this.httpClient = httpClient;
        this.unitProvider = unitProvider;
        this.url = url;
    }

    @Override
    public void initialize() {
        ForecastConfiguration config = getConfigAs(ForecastConfiguration.class);
        if (config.stationId <= 0) {
            updateStatus(ThingStatusDetail.CONFIGURATION_ERROR, "@text/offline.conf-error.no-station-id");
            return;
        }
        String token = config.token.trim();
        if (token.isEmpty()) {
            updateStatus(ThingStatusDetail.CONFIGURATION_ERROR, "@text/offline.conf-error.no-token");
            return;
        }
        updateStatus(ThingStatus.UNKNOWN);
        ForecastApi newApi = new ForecastApi(httpClient, url, config.stationId, token);
        api = newApi;
        refreshJob = scheduler.scheduleWithFixedDelay(() -> refresh(newApi), 0,
                Math.max(MIN_REFRESH_MINUTES, config.refreshInterval), TimeUnit.MINUTES);
    }

    @Override
    public void dispose() {
        api = null;
        ScheduledFuture<?> job = refreshJob;
        if (job != null) {
            job.cancel(true);
            refreshJob = null;
        }
        lastResult = null;
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        Result result = lastResult;
        if (command instanceof RefreshType && result != null) {
            new Publisher(channelUID).publish(result);
        }
    }

    private void refresh(ForecastApi currentApi) {
        try {
            ForecastUnits units = unitProvider.getMeasurementSystem() instanceof ImperialUnits ? ForecastUnits.US
                    : ForecastUnits.METRIC;
            String json = currentApi.getForecast(units);
            Result result = new Result(json, parse(json), units);
            if (currentApi.equals(api)) {
                lastResult = result;
                updateStatus(ThingStatus.ONLINE);
                new Publisher(null).publish(result);
            }
        } catch (ForecastException e) {
            if (currentApi.equals(api)) {
                updateStatus(e.getStatusDetail(), e.getMessage());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private ForecastResponse parse(String json) throws ForecastException {
        ForecastResponse response = null;
        try {
            response = GSON.fromJson(json, ForecastResponse.class);
        } catch (JsonParseException e) {
            logger.debug("The forecast is malformed: {}", e.getMessage());
        }
        if (response == null || response.currentConditions == null || response.forecast == null) {
            throw new ForecastException(ThingStatusDetail.COMMUNICATION_ERROR,
                    "@text/offline.comm-error.invalid-forecast");
        }
        return response;
    }

    private static State text(@Nullable String value) {
        return value == null ? UnDefType.UNDEF : new StringType(value);
    }

    private static State number(@Nullable Double value) {
        return value == null ? UnDefType.UNDEF : new DecimalType(value);
    }

    private static State quantity(@Nullable Double value, Unit<?> unit) {
        return value == null ? UnDefType.UNDEF : new QuantityType<>(value, unit);
    }

    private static State time(@Nullable Long seconds) {
        return seconds == null ? UnDefType.UNDEF : new DateTimeType(Instant.ofEpochSecond(seconds));
    }

    /**
     * Publishes a result to all channels, or only to the requested one.
     */
    private class Publisher {
        private final @Nullable ChannelUID requested;

        Publisher(@Nullable ChannelUID requested) {
            this.requested = requested;
        }

        private void publish(Result result) {
            ForecastResponse response = result.response();
            ForecastUnits units = result.units();
            update(GROUP_STATION, CHANNEL_NAME, text(response.locationName));
            update(GROUP_STATION, CHANNEL_JSON, new StringType(result.json()));
            CurrentConditions current = response.currentConditions;
            if (current != null) {
                publishCurrent(current, units);
            }
            Forecast forecast = response.forecast;
            if (forecast == null) {
                return;
            }
            List<HourlyForecast> hourly = forecast.hourly;
            if (hourly != null) {
                publishHourly(hourly, units);
            }
            List<DailyForecast> daily = forecast.daily;
            if (daily != null) {
                publishDaily(daily, units);
            }
        }

        private void publishCurrent(CurrentConditions current, ForecastUnits units) {
            String group = GROUP_CURRENT;
            update(group, CHANNEL_OBSERVATION_TIME, time(current.time));
            update(group, CHANNEL_CONDITIONS, text(current.conditions));
            update(group, CHANNEL_ICON, text(current.icon));
            update(group, CHANNEL_TEMPERATURE, quantity(current.airTemperature, units.temperature));
            update(group, CHANNEL_FEELS_LIKE, quantity(current.feelsLike, units.temperature));
            update(group, CHANNEL_DEW_POINT, quantity(current.dewPoint, units.temperature));
            update(group, CHANNEL_WET_BULB, quantity(current.wetBulbTemperature, units.temperature));
            update(group, CHANNEL_WET_BULB_GLOBE, quantity(current.wetBulbGlobeTemperature, units.temperature));
            update(group, CHANNEL_HUMIDITY, quantity(current.relativeHumidity, Units.PERCENT));
            update(group, CHANNEL_PRESSURE, quantity(current.stationPressure, units.pressure));
            update(group, CHANNEL_SEA_LEVEL_PRESSURE, quantity(current.seaLevelPressure, units.pressure));
            update(group, CHANNEL_PRESSURE_TREND, text(current.pressureTrend));
            update(group, CHANNEL_WIND_SPEED, quantity(current.windAvg, units.speed));
            update(group, CHANNEL_WIND_GUST, quantity(current.windGust, units.speed));
            update(group, CHANNEL_WIND_DIRECTION, quantity(current.windDirection, Units.DEGREE_ANGLE));
            update(group, CHANNEL_SOLAR_RADIATION, quantity(current.solarRadiation, Units.IRRADIANCE));
            update(group, CHANNEL_ILLUMINANCE, quantity(current.brightness, Units.LUX));
            update(group, CHANNEL_UV_INDEX, number(current.uv));
            update(group, CHANNEL_PRECIPITATION_TODAY, quantity(current.precipAccumLocalDay, units.precipitation));
            update(group, CHANNEL_PRECIPITATION_YESTERDAY,
                    quantity(current.precipAccumLocalYesterday, units.precipitation));
            update(group, CHANNEL_LIGHTNING_COUNT_1H, number(current.lightningStrikeCountLast1hr));
            update(group, CHANNEL_LIGHTNING_COUNT_3H, number(current.lightningStrikeCountLast3hr));
            update(group, CHANNEL_LAST_STRIKE_DISTANCE, quantity(current.lightningStrikeLastDistance, units.distance));
            update(group, CHANNEL_LAST_STRIKE_TIME, time(current.lightningStrikeLastEpoch));
        }

        private void publishHourly(List<HourlyForecast> hours, ForecastUnits units) {
            Function<HourlyForecast, @Nullable Long> time = hour -> hour.time;
            String group = GROUP_HOURLY;
            send(group, CHANNEL_CONDITIONS, hours, time, hour -> text(hour.conditions));
            send(group, CHANNEL_ICON, hours, time, hour -> text(hour.icon));
            send(group, CHANNEL_TEMPERATURE, hours, time, hour -> quantity(hour.airTemperature, units.temperature));
            send(group, CHANNEL_FEELS_LIKE, hours, time, hour -> quantity(hour.feelsLike, units.temperature));
            send(group, CHANNEL_HUMIDITY, hours, time, hour -> quantity(hour.relativeHumidity, Units.PERCENT));
            send(group, CHANNEL_SEA_LEVEL_PRESSURE, hours, time,
                    hour -> quantity(hour.seaLevelPressure, units.pressure));
            send(group, CHANNEL_PRECIPITATION, hours, time, hour -> quantity(hour.precip, units.precipitation));
            send(group, CHANNEL_PRECIPITATION_PROBABILITY, hours, time,
                    hour -> quantity(hour.precipProbability, Units.PERCENT));
            send(group, CHANNEL_WIND_SPEED, hours, time, hour -> quantity(hour.windAvg, units.speed));
            send(group, CHANNEL_WIND_GUST, hours, time, hour -> quantity(hour.windGust, units.speed));
            send(group, CHANNEL_WIND_DIRECTION, hours, time, hour -> quantity(hour.windDirection, Units.DEGREE_ANGLE));
            send(group, CHANNEL_UV_INDEX, hours, time, hour -> number(hour.uv));
        }

        private void publishDaily(List<DailyForecast> days, ForecastUnits units) {
            Function<DailyForecast, @Nullable Long> time = day -> day.dayStartLocal;
            String group = GROUP_DAILY;
            send(group, CHANNEL_CONDITIONS, days, time, day -> text(day.conditions));
            send(group, CHANNEL_ICON, days, time, day -> text(day.icon));
            send(group, CHANNEL_HIGH_TEMPERATURE, days, time, day -> quantity(day.airTempHigh, units.temperature));
            send(group, CHANNEL_LOW_TEMPERATURE, days, time, day -> quantity(day.airTempLow, units.temperature));
            send(group, CHANNEL_PRECIPITATION_PROBABILITY, days, time,
                    day -> quantity(day.precipProbability, Units.PERCENT));
            send(group, CHANNEL_SUNRISE, days, time, day -> time(day.sunrise));
            send(group, CHANNEL_SUNSET, days, time, day -> time(day.sunset));
        }

        private boolean isWanted(ChannelUID channelUID) {
            ChannelUID onlyChannel = requested;
            return onlyChannel == null || onlyChannel.equals(channelUID);
        }

        private void update(String group, String channel, State state) {
            ChannelUID channelUID = new ChannelUID(getThing().getUID(), group, channel);
            if (isWanted(channelUID)) {
                updateState(channelUID, state);
            }
        }

        private <T> void send(String group, String channel, List<T> forecasts, Function<T, @Nullable Long> time,
                Function<T, State> state) {
            ChannelUID channelUID = new ChannelUID(getThing().getUID(), group, channel);
            if (!isWanted(channelUID) || !isLinked(channelUID)) {
                return;
            }
            TimeSeries timeSeries = new TimeSeries(TimeSeries.Policy.REPLACE);
            for (T forecast : forecasts) {
                Long seconds = time.apply(forecast);
                if (seconds != null) {
                    timeSeries.add(Instant.ofEpochSecond(seconds), state.apply(forecast));
                }
            }
            if (timeSeries.size() > 0) {
                sendTimeSeries(channelUID, timeSeries);
            }
        }
    }
}
