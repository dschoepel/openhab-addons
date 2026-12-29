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
package org.openhab.binding.weatherflow.internal.udp;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;

/**
 * Tests for {@link WeatherFlowUdpReceiver}.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
public class WeatherFlowUdpReceiverTest {
    private static final int WAIT_SECONDS = 20;

    private final BlockingQueue<UdpMessage> messages = new LinkedBlockingQueue<>();
    private final UdpMessageListener listener = messages::add;
    private int port;
    private @Nullable WeatherFlowUdpReceiver receiver;

    private WeatherFlowUdpReceiver receiver() {
        WeatherFlowUdpReceiver current = receiver;
        assertNotNull(current);
        return current;
    }

    @BeforeEach
    public void setUp() throws IOException {
        try (DatagramSocket socket = new DatagramSocket()) {
            port = socket.getLocalPort();
        }
        receiver = new WeatherFlowUdpReceiver(port);
    }

    @AfterEach
    public void tearDown() {
        receiver().deactivate();
    }

    private void send(String text) throws IOException {
        try (DatagramSocket socket = new DatagramSocket()) {
            byte[] data = text.getBytes(StandardCharsets.UTF_8);
            socket.send(new DatagramPacket(data, data.length, InetAddress.getLoopbackAddress(), port));
        }
    }

    // Repeats the message, because the receiver opens its socket asynchronously
    private void sendUntilReceived(String serialNumber) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        while (System.nanoTime() < deadline) {
            send("{\"type\":\"hub_status\",\"serial_number\":\"" + serialNumber + "\"}");
            UdpMessage message = messages.poll(100, TimeUnit.MILLISECONDS);
            if (message != null && serialNumber.equals(message.serialNumber)) {
                return;
            }
        }
        fail("No message received from " + serialNumber);
    }

    @Test
    public void continuesAfterMalformedMessage() throws Exception {
        receiver().register(listener);
        sendUntilReceived("HB-1");
        send("not json");
        sendUntilReceived("HB-2");
    }

    @Test
    public void continuesAfterFailingListener() throws Exception {
        receiver().register(message -> {
            throw new IllegalStateException("test");
        });
        receiver().register(listener);
        sendUntilReceived("HB-1");
        sendUntilReceived("HB-2");
    }

    @Test
    public void receivesAgainAfterAllListenersWereRemoved() throws Exception {
        receiver().register(listener);
        sendUntilReceived("HB-1");
        receiver().unregister(listener);
        receiver().register(listener);
        sendUntilReceived("HB-2");
    }
}
