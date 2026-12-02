package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DebugLogShareServerTest {
    private static final String TOKEN = "0123456789abcdef0123456789abcdef0123";

    @Test
    public void acceptsOnlyGetForTheExactOneUseTokenPath() {
        assertTrue(DebugLogShareServer.isDownloadRequest(
                "GET /log/" + TOKEN + " HTTP/1.1", TOKEN));
        assertTrue(DebugLogShareServer.isDownloadRequest(
                "GET /log/" + TOKEN + " HTTP/1.0", TOKEN));
    }

    @Test
    public void rejectsOtherMethodsAndPaths() {
        assertFalse(DebugLogShareServer.isDownloadRequest(
                "POST /log/" + TOKEN + " HTTP/1.1", TOKEN));
        assertFalse(DebugLogShareServer.isDownloadRequest(
                "GET /log/" + TOKEN + "/extra HTTP/1.1", TOKEN));
        assertFalse(DebugLogShareServer.isDownloadRequest(
                "GET /log/" + TOKEN + "?download=1 HTTP/1.1", TOKEN));
        assertFalse(DebugLogShareServer.isDownloadRequest(
                "GET /other/" + TOKEN + " HTTP/1.1", TOKEN));
    }

    @Test
    public void rejectsMalformedRequestLinesAndTokens() {
        assertFalse(DebugLogShareServer.isDownloadRequest(null, TOKEN));
        assertFalse(DebugLogShareServer.isDownloadRequest(
                "GET /log/" + TOKEN + " HTTP/2", TOKEN));
        assertFalse(DebugLogShareServer.isDownloadRequest(
                "GET /log/" + TOKEN + " HTTP/1.1", "different-token"));
        assertFalse(DebugLogShareServer.isDownloadRequest(
                "GET /log/ HTTP/1.1", ""));
    }
}