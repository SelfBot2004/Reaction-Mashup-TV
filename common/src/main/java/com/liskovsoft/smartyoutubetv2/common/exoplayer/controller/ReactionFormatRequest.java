package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import java.util.concurrent.TimeUnit;
import io.reactivex.Observable;
import io.reactivex.Scheduler;
import io.reactivex.Single;

/** Terminal policy for a reaction tile's one-shot format lookup. */
final class ReactionFormatRequest {
    private static final long TIMEOUT_SECONDS = 20L;

    private ReactionFormatRequest() {}

    static <T> Single<T> firstFormat(Observable<T> candidates, Scheduler timer) {
        // An empty observable completes immediately and would bypass an ordinary timeout.
        // Convert that path into an error so the tile is freed and can be retried.
        return candidates.firstOrError().timeout(TIMEOUT_SECONDS, TimeUnit.SECONDS, timer);
    }
}
