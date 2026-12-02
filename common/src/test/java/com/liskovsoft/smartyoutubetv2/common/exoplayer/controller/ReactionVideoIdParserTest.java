package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ReactionVideoIdParserTest {
    private static final String VIDEO_ID = "AbCdEfGh123";

    @Test
    public void acceptsRawVideoId() {
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract(VIDEO_ID));
    }

    @Test
    public void acceptsWatchUrlsWithVideoParameterInAnyPosition() {
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract(
                "https://www.youtube.com/watch?list=PL123&v=" + VIDEO_ID));
    }

    @Test
    public void acceptsShortAndMobileUrls() {
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract("https://youtu.be/" + VIDEO_ID + "?t=30"));
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract("https://m.youtube.com/watch?v=" + VIDEO_ID));
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract("https://music.youtube.com/watch?v=" + VIDEO_ID));
    }

    @Test
    public void acceptsEmbedShortsLiveAndNoCookieUrls() {
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract("https://www.youtube.com/embed/" + VIDEO_ID));
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract("https://youtube.com/shorts/" + VIDEO_ID));
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract("https://youtube.com/live/" + VIDEO_ID));
        assertEquals(VIDEO_ID, ReactionVideoIdParser.extract("https://www.youtube-nocookie.com/embed/" + VIDEO_ID));
    }

    @Test
    public void rejectsForeignHostsAndMalformedIds() {
        assertNull(ReactionVideoIdParser.extract("https://example.com/watch?v=" + VIDEO_ID));
        assertNull(ReactionVideoIdParser.extract("https://youtube.com.evil.example/watch?v=" + VIDEO_ID));
        assertNull(ReactionVideoIdParser.extract("not-a-video-id"));
        assertNull(ReactionVideoIdParser.extract("https://youtube.com/watch?list=PL123"));
        assertNull(ReactionVideoIdParser.extract("ftp://youtube.com/watch?v=" + VIDEO_ID));
    }
}