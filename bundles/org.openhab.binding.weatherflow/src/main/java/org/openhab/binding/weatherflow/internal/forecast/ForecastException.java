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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.core.thing.ThingStatusDetail;

/**
 * A failed forecast request, with the status that the Thing gets.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class ForecastException extends Exception {
    private static final long serialVersionUID = 1L;

    private final ThingStatusDetail statusDetail;

    /**
     * @param statusDetail the status detail of the Thing
     * @param description the status description of the Thing, which can refer to a translation
     */
    public ForecastException(ThingStatusDetail statusDetail, String description) {
        super(description);
        this.statusDetail = statusDetail;
    }

    public ThingStatusDetail getStatusDetail() {
        return statusDetail;
    }
}
