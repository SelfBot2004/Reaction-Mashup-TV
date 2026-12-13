# Reaction Wall format lookup regression

The main video can keep playing even when a reactor format request returns no data.
Previously, an empty completion stopped the timeout but never resolved or failed the
tile, which left it on RESOLVING and retained one of the two load slots. A tile now
consumes the first format response or reports a terminal error (including empty
completion and the existing 20-second deadline). Existing cancellation and UI
error handling still release the slot. This does not change access rules,
media formats, decoder limits or any transport.

Validation: four deterministic JVM tests passed with RxJava 2.2.21 and JUnit
4.13.2: empty response, one success, deadline, and cancellation. For an Android
checkout with its dependencies available:

```sh
./gradlew :common:testStstableDebugUnitTest --tests '*ReactionFormatRequestTest'
```

Remaining release checks: build the full Android variant, then use the real TV
menu to open the wall from an already playing original. Use owned local media
or another permitted fixture for a healthy reactor and a deliberate empty source
for a second reactor. Verify the good tile advances, the failed tile leaves
RESOLVING and its slot is reusable, the original remains uninterrupted, and
closing the wall returns to the original. Actual provider playback and hardware
decoder capacity have not been verified by this patch.
