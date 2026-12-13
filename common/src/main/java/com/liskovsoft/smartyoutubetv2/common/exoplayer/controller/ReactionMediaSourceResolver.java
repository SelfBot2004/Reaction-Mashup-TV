package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.android.exoplayer2.source.MediaSource;
import com.liskovsoft.mediaserviceinterfaces.ServiceManager;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.ExoMediaSourceFactory;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

import java.util.NoSuchElementException;

/**
 * Resolves a YouTube video ID into a MediaSource suitable for an independent
 * reaction player. Uses the same media-service format information and source
 * builders as the main SmartTube player.
 *
 * All callbacks are delivered on the main thread so callers can safely attach
 * the resulting source to a ReactionPlayerSession.
 */
public final class ReactionMediaSourceResolver {
    public interface Callback {
        void onResolved(MediaSource source);
        void onError(String message, Throwable error);
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExoMediaSourceFactory mediaSourceFactory;
    private Disposable activeRequest;
    private int requestGeneration;
    private boolean released;

    public ReactionMediaSourceResolver(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context must not be null");
        }
        mediaSourceFactory = new ExoMediaSourceFactory(context.getApplicationContext());
    }

    /**
     * Resolve one YouTube ID. Starting a new request cancels the previous one.
     * The returned MediaSource is not prepared; the caller owns its playback.
     */
    public void resolve(String videoId, Callback callback) {
        ensureActive();
        if (callback == null) {
            throw new IllegalArgumentException("Callback must not be null");
        }

        cancelRequest();
        final int generation = ++requestGeneration;
        if (videoId == null || videoId.trim().isEmpty()) {
            postError(callback, "A YouTube video ID is required", null, generation);
            return;
        }

        try {
            ServiceManager service = YouTubeServiceManager.instance();
            if (service == null || service.getMediaItemService() == null) {
                postError(callback, "YouTube media service is unavailable", null, generation);
                return;
            }
            activeRequest = ReactionFormatRequest.firstFormat(
                    service.getMediaItemService().getFormatInfoObserve(videoId.trim()),
                    Schedulers.computation())
                    .subscribe(
                            formatInfo -> handleFormatInfo(formatInfo, callback, generation),
                            error -> postError(callback,
                                    error instanceof NoSuchElementException
                                            ? "The video service returned no format information"
                                            : "Unable to resolve reaction video",
                                    error, generation));
        } catch (RuntimeException error) {
            postError(callback, "Could not start reaction video lookup", error, generation);
        }
    }

    private void handleFormatInfo(MediaItemFormatInfo formatInfo, Callback callback, int generation) {
        if (released || generation != requestGeneration) {
            return;
        }
        if (formatInfo == null) {
            postError(callback, "The video service returned no format information", null, generation);
            return;
        }
        if (formatInfo.isUnplayable()) {
            String reason = formatInfo.getPlayabilityReason();
            postError(callback, reason == null || reason.trim().isEmpty()
                    ? "This reaction video is unavailable" : reason, null, generation);
            return;
        }

        try {
            MediaSource source = createMediaSource(formatInfo);
            if (source == null) {
                postError(callback, "No supported playback format was returned", null, generation);
                return;
            }
            mainHandler.post(() -> {
                if (!released && generation == requestGeneration) {
                    callback.onResolved(source);
                }
            });
        } catch (RuntimeException error) {
            postError(callback, "Could not create the reaction media source", error, generation);
        }
    }

    private MediaSource createMediaSource(MediaItemFormatInfo info) {
        // Mirror SmartTube's normal preference order, using its adaptive
        // formats first and falling back to live manifests or progressive URLs.
        if (info.containsDashFormats()) {
            return mediaSourceFactory.fromDashFormatInfo(info);
        }
        if (info.containsSabrFormats()) {
            return mediaSourceFactory.fromSabrFormatInfo(info);
        }
        if (info.isLive() && info.containsDashUrl()) {
            return mediaSourceFactory.fromDashManifestUrl(info.getDashManifestUrl());
        }
        if (info.isLive() && info.containsHlsUrl()) {
            return mediaSourceFactory.fromHlsPlaylist(info.getHlsManifestUrl());
        }
        // Some VOD responses expose HLS without DASH or progressive formats.
        if (info.containsHlsUrl()) {
            return mediaSourceFactory.fromHlsPlaylist(info.getHlsManifestUrl());
        }
        if (info.containsUrlFormats()) {
            java.util.List<String> urls = info.createUrlList();
            if (urls != null && !urls.isEmpty()) {
                return mediaSourceFactory.fromUrlList(urls);
            }
        }
        return null;
    }

    private void postError(Callback callback, String message, Throwable error) {
        postError(callback, message, error, requestGeneration);
    }

    private void postError(Callback callback, String message, Throwable error, int generation) {
        if (callback == null) {
            return;
        }
        mainHandler.post(() -> {
            if (!released && generation == requestGeneration) {
                callback.onError(message, error);
            }
        });
    }

    public void cancelRequest() {
        requestGeneration++;
        if (activeRequest != null) {
            activeRequest.dispose();
            activeRequest = null;
        }
    }

    public void release() {
        if (released) {
            return;
        }
        released = true;
        cancelRequest();
        // ExoMediaSourceFactory owns no closeable resources in this upstream
        // implementation; each MediaSource/player owns its own playback lifecycle.
        mainHandler.removeCallbacksAndMessages(null);
    }

    private void ensureActive() {
        if (released) {
            throw new IllegalStateException("ReactionMediaSourceResolver has been released");
        }
    }
}
