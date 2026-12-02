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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;

/**
 * One-shot, token-protected HTTP download for a phone on the same local network.
 * The listener remains available while the wall is open (up to 12 hours) and serves only in-memory diagnostic text.
 */
public final class DebugLogShareServer {
    private static final long LIFETIME_MS = 12L * 60L * 60L * 1000L;
    private static final int MAX_REQUEST_LINE_CHARS = 2_048;
    private static final int MAX_HEADER_LINE_CHARS = 2_048;
    private static final int MAX_HEADER_LINES = 32;
    private static final int MAX_HEADER_CHARS = 8_192;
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
        socket.setSoTimeout(60_000);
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
                    String request = readBoundedLine(reader, MAX_REQUEST_LINE_CHARS);
                    if (request == null) {
                        write(client.getOutputStream(), "431 Request Header Fields Too Large",
                                "text/plain; charset=utf-8", "Request too large");
                        continue;
                    }
                    boolean headersComplete = false;
                    boolean headersValid = true;
                    int totalHeaderChars = 0;
                    for (int i = 0; i < MAX_HEADER_LINES; i++) {
                        String line = readBoundedLine(reader, MAX_HEADER_LINE_CHARS);
                        if (line == null) {
                            headersValid = false;
                            break;
                        }
                        totalHeaderChars += line.length();
                        if (totalHeaderChars > MAX_HEADER_CHARS) {
                            headersValid = false;
                            break;
                        }
                        if (line.isEmpty()) {
                            headersComplete = true;
                            break;
                        }
                    }
                    if (!headersValid || !headersComplete) {
                        write(client.getOutputStream(), "431 Request Header Fields Too Large",
                                "text/plain; charset=utf-8", "Invalid or oversized request");
                        continue;
                    }
                    if (!isDownloadRequest(request, token)) {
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
                } catch (Exception clientError) {
                    // A disconnected or malformed phone request must not terminate
                    // the short-lived server before the intended download arrives.
                    if (stopped || System.currentTimeMillis() >= deadline) break;
                }
            }
        } catch (Exception ignored) {
            // The server is tied to the wall Activity and is stopped when that screen closes.
        } finally {
            stop();
        }
    }

    static boolean isDownloadRequest(String request, String token) {
        if (request == null || token == null || token.isEmpty()) {
            return false;
        }
        String[] parts = request.split(" ", -1);
        return parts.length == 3
                && "GET".equals(parts[0])
                && ("/log/" + token).equals(parts[1])
                && ("HTTP/1.0".equals(parts[2]) || "HTTP/1.1".equals(parts[2]));
    }

    private static String readBoundedLine(BufferedReader reader, int maximumLength)
            throws Exception {
        StringBuilder line = new StringBuilder();
        boolean tooLong = false;
        int value;
        while ((value = reader.read()) != -1) {
            if (value == '\n') {
                break;
            }
            if (value == '\r') {
                continue;
            }
            if (line.length() < maximumLength) {
                line.append((char) value);
            } else {
                tooLong = true;
            }
        }
        if (value == -1 && line.length() == 0 && !tooLong) {
            return null;
        }
        return tooLong ? null : line.toString();
    }

    private static void write(OutputStream out, String status, String type, String body)
            throws Exception {
        byte[] bytes = body.getBytes("UTF-8");
        String header = "HTTP/1.1 " + status + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Content-Disposition: attachment; filename=\"reaction-mashup-debug.txt\"\r\n"
                + "Cache-Control: no-store, no-cache, must-revalidate\r\n"
                + "Pragma: no-cache\r\n"
                + "X-Content-Type-Options: nosniff\r\n"
                + "Connection: close\r\n\r\n";
        out.write(header.getBytes("US-ASCII"));
        out.write(bytes);
        out.flush();
    }

    private static String findLocalAddress() throws Exception {
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        if (interfaces == null) {
            return null;
        }
        List<NetworkInterface> networks = new ArrayList<>(Collections.list(interfaces));
        // Prefer the TV's ordinary LAN interfaces over VPN, tunnel and mobile
        // data interfaces so a phone on the same home network can reach the QR link.
        Collections.sort(networks, new Comparator<NetworkInterface>() {
            @Override
            public int compare(NetworkInterface first, NetworkInterface second) {
                return networkPriority(second) - networkPriority(first);
            }
        });

        String fallback = null;
        for (NetworkInterface network : networks) {
            if (!network.isUp() || network.isLoopback() || isVirtualOrTunnel(network.getName())) {
                continue;
            }
            for (InetAddress candidate : Collections.list(network.getInetAddresses())) {
                if (!(candidate instanceof Inet4Address)
                        || candidate.isLoopbackAddress() || candidate.isLinkLocalAddress()) {
                    continue;
                }
                if (candidate.isSiteLocalAddress()) {
                    return candidate.getHostAddress();
                }
                if (fallback == null) {
                    fallback = candidate.getHostAddress();
                }
            }
        }
        return fallback;
    }

    private static int networkPriority(NetworkInterface network) {
        String name = network.getName() == null ? "" : network.getName().toLowerCase(java.util.Locale.US);
        if (isVirtualOrTunnel(name)) return -1;
        if (name.startsWith("eth") || name.startsWith("en")) return 3;
        if (name.startsWith("wlan") || name.startsWith("wifi") || name.startsWith("wl")) return 2;
        return 1;
    }

    private static boolean isVirtualOrTunnel(String name) {
        if (name == null) return true;
        String value = name.toLowerCase(java.util.Locale.US);
        return value.startsWith("tun") || value.startsWith("tap")
                || value.startsWith("ppp") || value.startsWith("rmnet")
                || value.startsWith("ccmni") || value.startsWith("wg")
                || value.startsWith("utun") || value.startsWith("tailscale")
                || value.startsWith("vpn");
    }
}