package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import org.junit.Test;
import java.util.NoSuchElementException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import io.reactivex.Observable;
import io.reactivex.observers.TestObserver;
import io.reactivex.schedulers.TestScheduler;

public class ReactionFormatRequestTest {
    @Test
    public void emptyFormatLookupReportsFailureImmediately() {
        ReactionFormatRequest.firstFormat(Observable.<String>empty(), new TestScheduler())
                .test().assertFailure(NoSuchElementException.class);
    }

    @Test
    public void firstFormatCompletesAndLaterCandidatesDoNotReplaceIt() {
        ReactionFormatRequest.firstFormat(Observable.just("first", "second"), new TestScheduler())
                .test().assertResult("first");
    }

    @Test
    public void noResponseTimesOutAtTwentySeconds() {
        TestScheduler clock = new TestScheduler();
        TestObserver<String> result = ReactionFormatRequest.firstFormat(
                Observable.<String>never(), clock).test();
        clock.advanceTimeBy(19, TimeUnit.SECONDS);
        result.assertNotTerminated();
        clock.advanceTimeBy(1, TimeUnit.SECONDS);
        result.assertFailure(TimeoutException.class);
    }

    @Test
    public void cancelledLookupDoesNotReportAnErrorFromTheTimer() {
        TestScheduler clock = new TestScheduler();
        TestObserver<String> result = ReactionFormatRequest.firstFormat(
                Observable.<String>never(), clock).test();
        result.dispose();
        clock.advanceTimeBy(30, TimeUnit.SECONDS);
        result.assertNoValues().assertNoErrors().assertNotComplete();
    }
}
