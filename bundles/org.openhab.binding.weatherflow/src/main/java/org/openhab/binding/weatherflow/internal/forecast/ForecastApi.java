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
package org.openhab.binding.weatherflow.internal.forecast;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jetty.client.ContentResponse;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.HttpResponseException;
import org.eclipse.jetty.http.HttpStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Requests the forecast of a station from the
 * <a href="https://apidocs.tempestwx.com/reference/forecast-1">WeatherFlow cloud API</a>.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class ForecastApi {
    public static final String FORECAST_URL = "https://swd.weatherflow.com/swd/rest/better_forecast";
    private static final int TIMEOUT_SECONDS = 20;

    private final Logger logger = LoggerFactory.getLogger(ForecastApi.class);
    private final HttpClient httpClient;
    private final String url;
    private final int stationId;
    private final String token;

    public ForecastApi(HttpClient httpClient, String url, int stationId, String token) {
        this.httpClient = httpClient;
        this.url = url;
        this.stationId = stationId;
        this.token = token;
    }

    /**
     * Requests the forecast.
     *
     * @return the forecast in JSON format
     */
    public String getForecast(ForecastUnits units) throws ForecastException, InterruptedException {
        int status;
        String content = "";
        try {
            // The API takes the token as a parameter, so the request must not be logged
            ContentResponse response = httpClient.newRequest(url).param("station_id", Integer.toString(stationId))
                    .param("token", token).param("units_temp", units.temperatureName)
                    .param("units_wind", units.speedName).param("units_pressure", units.pressureName)
                    .param("units_precip", units.precipitationName).param("units_distance", units.distanceName)
                    .timeout(TIMEOUT_SECONDS, TimeUnit.SECONDS).send();
            status = response.getStatus();
            content = response.getContentAsString();
        } catch (ExecutionException | TimeoutException e) {
            if (e.getCause() instanceof HttpResponseException responseException
                    && responseException.getResponse().getStatus() == HttpStatus.UNAUTHORIZED_401) {
                // Jetty throws this for a status 401 without authentication header
                status = HttpStatus.UNAUTHORIZED_401;
            } else {
                logger.debug("Forecast request for station {} failed: {}", stationId,
                        String.valueOf(e.getMessage()).replace(token, "***"));
                throw new ForecastException(ThingStatusDetail.COMMUNICATION_ERROR,
                        "@text/offline.comm-error.no-answer");
            }
        }
        logger.debug("Forecast request for station {} answered: HTTP {}", stationId, status);
        switch (status) {
            case HttpStatus.OK_200:
                return content;
            case HttpStatus.UNAUTHORIZED_401:
            case HttpStatus.FORBIDDEN_403:
                throw new ForecastException(ThingStatusDetail.CONFIGURATION_ERROR,
                        "@text/offline.conf-error.token-rejected");
            case HttpStatus.NOT_FOUND_404:
                throw new ForecastException(ThingStatusDetail.CONFIGURATION_ERROR,
                        "@text/offline.conf-error.unknown-station [\"" + stationId + "\"]");
            default:
                throw new ForecastException(ThingStatusDetail.COMMUNICATION_ERROR,
                        "@text/offline.comm-error.http-status [\"" + status + "\"]");
        }
    }
}
