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

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.weatherflow.internal.dto.UdpMessage;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.JsonParseException;

/**
 * Receives the broadcasts of all hubs on the network and passes them to the hub handlers and the hub discovery.
 *
 * The socket is only open while there are listeners.
 *
 * @author William Welliver - Initial contribution
 * @author Dave J Schoepel - Reworked for the official add-ons
 */
@NonNullByDefault
@Component(service = WeatherFlowUdpReceiver.class)
public class WeatherFlowUdpReceiver {
    private static final int BROADCAST_PORT = 50222;
    private static final int MAX_PACKET_SIZE = 4096;
    private static final int RETRY_SECONDS = 60;

    private final Logger logger = LoggerFactory.getLogger(WeatherFlowUdpReceiver.class);
    private final Set<UdpMessageListener> listeners = new CopyOnWriteArraySet<>();
    private final int port;
    private @Nullable Reader reader;

    @Activate
    public WeatherFlowUdpReceiver() {
        this(BROADCAST_PORT);
    }

    WeatherFlowUdpReceiver(int port) {
        this.port = port;
    }

    @Deactivate
    public synchronized void deactivate() {
        listeners.clear();
        stopReader();
    }

    public synchronized void register(UdpMessageListener listener) {
        listeners.add(listener);
        if (reader == null) {
            Reader newReader = new Reader();
            reader = newReader;
            Thread thread = new Thread(newReader, "OH-binding-weatherflow-udp");
            thread.setDaemon(true);
            thread.start();
        }
    }

    /**
     * Removes a listener. A message that is being delivered may still reach it after this method returns.
     */
    public synchronized void unregister(UdpMessageListener listener) {
        listeners.remove(listener);
        if (listeners.isEmpty()) {
            stopReader();
        }
    }

    private void stopReader() {
        Reader oldReader = reader;
        reader = null;
        if (oldReader != null) {
            oldReader.stop();
        }
    }

    private void deliver(String json) {
        UdpMessage message;
        try {
            message = UdpMessageParser.parse(json);
        } catch (JsonParseException e) {
            logger.debug("Ignoring malformed message {}: {}", json, e.getMessage());
            return;
        }
        if (message == null) {
            return;
        }
        for (UdpMessageListener listener : listeners) {
            try {
                listener.onMessage(message);
            } catch (RuntimeException e) {
                logger.warn("Handling a message failed: {}", json, e);
            }
        }
    }

    private class Reader implements Runnable {
        private final CountDownLatch stopped = new CountDownLatch(1);
        private volatile @Nullable DatagramSocket socket;

        void stop() {
            stopped.countDown();
            DatagramSocket currentSocket = socket;
            if (currentSocket != null) {
                // Ends the blocking receive
                currentSocket.close();
            }
        }

        private boolean isStopped() {
            return stopped.getCount() == 0;
        }

        @Override
        public void run() {
            boolean warned = false;
            try {
                do {
                    try (DatagramSocket newSocket = open()) {
                        warned = false;
                        socket = newSocket;
                        while (!isStopped()) {
                            receive(newSocket);
                        }
                    } catch (IOException e) {
                        if (!isStopped() && !warned) {
                            warned = true;
                            logger.warn("Cannot receive messages on UDP port {}, trying again every {} s: {}", port,
                                    RETRY_SECONDS, e.getMessage());
                        }
                    }
                } while (!stopped.await(RETRY_SECONDS, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        private DatagramSocket open() throws SocketException {
            DatagramSocket newSocket = new DatagramSocket(null);
            try {
                // Other programs on the same computer may receive the broadcasts too
                newSocket.setReuseAddress(true);
                newSocket.bind(new InetSocketAddress(port));
                return newSocket;
            } catch (SocketException e) {
                newSocket.close();
                throw e;
            }
        }

        private void receive(DatagramSocket receivingSocket) throws IOException {
            DatagramPacket packet = new DatagramPacket(new byte[MAX_PACKET_SIZE], MAX_PACKET_SIZE);
            receivingSocket.receive(packet);
            String json = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
            logger.trace("Message from {}: {}", packet.getAddress().getHostAddress(), json);
            if (!isStopped()) {
                deliver(json);
            }
        }
    }
}
