package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import java.net.URI;
import java.net.URLDecoder;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Strictly extracts one YouTube video ID from a supported URL or raw ID. */
public final class ReactionVideoIdParser {
    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final Pattern PATH_ID =
            Pattern.compile("^/(?:embed|shorts|live|v)/([A-Za-z0-9_-]{11})(?:/.*)?$");

    private ReactionVideoIdParser() {
    }

    public static String extract(String value) {
        if (value == null) {
            return null;
        }
        String input = value.trim();
        if (VIDEO_ID.matcher(input).matches()) {
            return input;
        }
        if (input.isEmpty()) {
            return null;
        }

        try {
            String url = input;
            if (url.startsWith("//")) {
                url = "https:" + url;
            } else if (!url.contains("://")) {
                url = "https://" + url;
            }

            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return null;
            }
            String host = uri.getHost();
            if (host == null || !isSupportedHost(host.toLowerCase(Locale.US))) {
                return null;
            }

            String path = uri.getPath();
            if (path == null) {
                return null;
            }

            String lowerHost = host.toLowerCase(Locale.US);
            if (lowerHost.equals("youtu.be") || lowerHost.equals("www.youtu.be")) {
                return firstPathSegment(path);
            }
            if ("/watch".equals(path)) {
                return extractVideoQuery(uri.getRawQuery());
            }

            Matcher matcher = PATH_ID.matcher(path);
            return matcher.matches() ? matcher.group(1) : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean isSupportedHost(String host) {
        return host.equals("youtube.com")
                || host.equals("www.youtube.com")
                || host.equals("m.youtube.com")
                || host.equals("music.youtube.com")
                || host.equals("youtube-nocookie.com")
                || host.equals("www.youtube-nocookie.com")
                || host.equals("youtu.be")
                || host.equals("www.youtu.be");
    }

    private static String firstPathSegment(String path) {
        if (path == null || path.length() < 2) {
            return null;
        }
        int end = path.indexOf('/', 1);
        String candidate = end < 0 ? path.substring(1) : path.substring(1, end);
        return VIDEO_ID.matcher(candidate).matches() ? candidate : null;
    }

    private static String extractVideoQuery(String query) throws Exception {
        if (query == null || query.isEmpty()) {
            return null;
        }
        for (String parameter : query.split("&")) {
            int separator = parameter.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String key = URLDecoder.decode(parameter.substring(0, separator), "UTF-8");
            if (!"v".equals(key)) {
                continue;
            }
            String candidate = URLDecoder.decode(parameter.substring(separator + 1), "UTF-8");
            return VIDEO_ID.matcher(candidate).matches() ? candidate : null;
        }
        return null;
    }
}