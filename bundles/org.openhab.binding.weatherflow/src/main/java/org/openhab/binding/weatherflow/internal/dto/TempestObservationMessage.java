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
package org.openhab.binding.weatherflow.internal.dto;

import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * The measurements of a Tempest over the report interval, one list of values for each observation.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
public class TempestObservationMessage extends UdpMessage {
    // A value is null when the Tempest could not measure it
    public @Nullable List<@Nullable List<@Nullable Double>> obs;
}
