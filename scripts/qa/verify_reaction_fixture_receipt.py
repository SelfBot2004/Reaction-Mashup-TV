#!/usr/bin/env python3
"""Validate the result bundle emitted by our framework-only Wall instrumentation."""
import sys

MARKER = "REACTION_WALL_LOCAL_FIXTURE_PASS"
STREAM = "INSTRUMENTATION_RESULT: stream="
CODE = "INSTRUMENTATION_CODE:"


def passed(receipt: str) -> bool:
    lines = [line for line in receipt.splitlines() if line]
    if not lines or lines[-1] != f"{CODE} -1":
        return False
    if sum(line.startswith(CODE) for line in lines) != 1:
        return False
    if any(
        line.startswith(("INSTRUMENTATION_FAILED:", "INSTRUMENTATION_ABORTED:",
                         "INSTRUMENTATION_RESULT: shortMsg=", "INSTRUMENTATION_STATUS: stack="))
        or "REACTION_WALL_LOCAL_FIXTURE_FAILED" in line
        for line in lines
    ):
        return False
    streams = [i for i, line in enumerate(lines) if line.startswith(STREAM)]
    if len(streams) != 1 or sum(line.count(MARKER) for line in lines) != 1:
        return False
    i = streams[0]
    # adb am instrument -r emits escaped newlines inside the raw result
    # bundle. Also accept framework versions that display a multiline stream.
    return (
        lines[i:-1] == [f"{STREAM}\\n{MARKER}\\n"]
        or lines[i:-1] == [STREAM, MARKER]
    )


if __name__ == "__main__":
    if not passed(sys.stdin.read(65537)):
        sys.exit("Reaction Wall instrumentation did not produce a unique successful fixture receipt.")
