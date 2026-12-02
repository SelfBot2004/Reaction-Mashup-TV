package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.Enumeration;

/**
 * One-shot, token-protected HTTP download for a phone on the same local network.
 * The listener expires after 2 minutes and serves only the in-memory diagnostic text.
 */
public final class DebugLogShareServer {
    private static final long LIFETIME_MS = 120_000L;
    private final String token;
    private final ServerSocket server;
    private final String url;
    private volatile boolean stopped;

    private DebugLogShareServer(ServerSocket server, String token, String url) {
        this.server = server;
        this.token = token;
        this.url = url;
    }

    public static DebugLogShareServer start() throws Exception {
        String address = findLocalAddress();
        if (address == null) throw new IllegalStateException("No local Wi-Fi/LAN IPv4 address found");
        ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName(address));
        socket.setSoTimeout((int) LIFETIME_MS);
        byte[] random = new byte[18];
        new SecureRandom().nextBytes(random);
        StringBuilder key = new StringBuilder();
        for (byte b : random) key.append(String.format(java.util.Locale.US, "%02x", b & 0xff));
        String token = key.toString();
        DebugLogShareServer result = new DebugLogShareServer(socket, token,
                "http://" + address + ":" + socket.getLocalPort() + "/log/" + token);
        Thread worker = new Thread(result::serve, "reaction-debug-log-http");
        worker.setDaemon(true);
        worker.start();
        return result;
    }

    public String getUrl() { return url; }

    public void stop() {
        stopped = true;
        try { server.close(); } catch (Exception ignored) { }
    }

    private void serve() {
        long deadline = System.currentTimeMillis() + LIFETIME_MS;
        try {
            while (!stopped && System.currentTimeMillis() < deadline) {
                try (Socket client = server.accept()) {
                    client.setSoTimeout(5000);
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(client.getInputStream(), "UTF-8"));
                    String request = reader.readLine();
                    String line;
                    while ((line = reader.readLine()) != null && !line.isEmpty()) { }
                    if (request == null || !request.startsWith("GET /log/" + token + " ")) {
                        write(client.getOutputStream(), "404 Not Found", "text/plain; charset=utf-8",
                                "Not found");
                        continue;
                    }
                    String body = ReactionDebugLog.export();
                    write(client.getOutputStream(), "200 OK", "text/plain; charset=utf-8", body);
                    break;
                } catch (SocketTimeoutException timeout) {
                    // A slow or abandoned client must not consume the one-use link.
                    if (System.currentTimeMillis() >= deadline) break;
                }
            }
        } catch (Exception ignored) {
            // The UI's two-minute expiry is intentional; no background retry is needed.
        } finally {
            stop();
        }
    }

    private static void write(OutputStream out, String status, String type, String body)
            throws Exception {
        byte[] bytes = body.getBytes("UTF-8");
        String header = "HTTP/1.1 " + status + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Content-Disposition: attachment; filename=\"reaction-mashup-debug.txt\"\r\n"
                + "Connection: close\r\n\r\n";
        out.write(header.getBytes("US-ASCII"));
        out.write(bytes);
        out.flush();
    }

    private static String findLocalAddress() throws Exception {
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        for (NetworkInterface network : Collections.list(interfaces)) {
            if (!network.isUp() || network.isLoopback()) continue;
            for (InetAddress candidate : Collections.list(network.getInetAddresses())) {
                if (candidate instanceof Inet4Address) {
                    Inet4Address address = (Inet4Address) candidate;
                    if (!address.isLoopbackAddress() && !address.isLinkLocalAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        }
        return null;
    }
}