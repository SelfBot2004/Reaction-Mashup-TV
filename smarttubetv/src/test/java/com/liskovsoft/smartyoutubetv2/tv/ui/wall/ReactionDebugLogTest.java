package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReactionDebugLogTest {
    @Test
    public void redactsSignedUrlParametersAndCredentialValues() {
        String signature = "signature-canary-7e4a";
        String accessToken = "access-canary-81b2";
        ReactionDebugLog.add("source=https://cdn.example/video?sig=" + signature
                + "&id=abc&pot=" + accessToken);
        ReactionDebugLog.add("access_token=" + accessToken + " client_secret=" + signature);
        String exported = ReactionDebugLog.export();

        assertFalse(exported.contains(signature));
        assertFalse(exported.contains(accessToken));
        assertTrue(exported.contains("sig=[REDACTED]"));
        assertTrue(exported.contains("pot=[REDACTED]"));
        assertTrue(exported.contains("access_token=[REDACTED]"));
    }

    @Test
    public void retainsNonSensitiveDiagnosticContext() {
        ReactionDebugLog.add("Reaction 2 playback state=3, playWhenReady=true");
        String exported = ReactionDebugLog.export();

        assertTrue(exported.contains("Reaction 2 playback state=3"));
    }
}