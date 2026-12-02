package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/** Small in-memory, bounded diagnostic buffer for Reaction Mashup testing. */
public final class ReactionDebugLog {
    private static final int MAX_LINES = 500;
    private static final ArrayDeque<String> LINES = new ArrayDeque<>();
    private static final SimpleDateFormat FORMAT =
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);

    private ReactionDebugLog() { }

    public static synchronized void add(String message) {
        if (message == null) return;
        String safe = redact(message.replace('\n', ' ').replace('\r', ' '));
        LINES.addLast(FORMAT.format(new Date()) + " " + safe);
        while (LINES.size() > MAX_LINES) LINES.removeFirst();
    }

    public static synchronized String export() {
        StringBuilder out = new StringBuilder();
        out.append("Reaction Mashup TV diagnostic log\n");
        out.append("Generated: ").append(FORMAT.format(new Date())).append("\n");
        out.append("Contains the most recent in-app diagnostic events only.\n\n");
        for (String line : LINES) out.append(line).append('\n');
        return out.toString();
    }

    private static String redact(String value) {
        // Header-style credentials may use ':' and Bearer prefixes; cookie headers
        // can contain several semicolon-separated values, so redact the whole tail.
        String safe = value.replaceAll("(?i)(authorization|cookie)\\s*[:=].*",
                "$1=[REDACTED]");
        safe = safe.replaceAll(
                "(?i)(access[_-]?token|refresh[_-]?token|token|password|api[_-]?key|client[_-]?secret)\\s*[:=]\\s*[\\\"']?[^\\s&;,\\\"']+",
                "$1=[REDACTED]");
        // Resolver and CDN errors may include signed media URLs. Keep parameter
        // names for diagnostics but never export their credential/signature values.
        return safe.replaceAll(
                "(?i)([?&](?:sig|signature|s|po[_-]?token|pot|key|access_token|refresh_token)=)[^&\\s]+",
                "$1[REDACTED]");
    }
}