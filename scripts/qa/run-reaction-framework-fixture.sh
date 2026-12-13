#!/usr/bin/env bash
# Run only on the dedicated disposable emulator; no APKs are uploaded.
set -euo pipefail
mapfile -t devices < <(adb devices | awk 'NR > 1 && $2 == "device" {print $1}')
[[ "${#devices[@]}" == 1 && "${devices[0]}" =~ ^emulator-[0-9]+$ ]]
serial="${devices[0]}"
[[ "$(adb -s "$serial" shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
mapfile -t app < <(find smarttubetv/build/outputs/apk/ststable/debug -maxdepth 1 -type f -name '*_x86.apk')
mapfile -t test < <(find smarttubetv/build/outputs/apk/androidTest/ststable/debug -type f -name '*.apk')
[[ "${#app[@]}" == 1 && "${#test[@]}" == 1 ]]
adb -s "$serial" install -t "${app[0]}"
adb -s "$serial" install -t "${test[0]}"

package=com.selfbot2004.reactionmashtv.stable
runner="com.liskovsoft.smartyoutubetv2.tv.ui.wall.ReactionWallPlatformInstrumentation"
component="$package.test/$runner"
instrumentation=$(adb -s "$serial" shell pm list instrumentation | tr -d '\r')
grep -Fqx "instrumentation:$component (target=$package)" <<<"$instrumentation"
result=$(timeout 60 adb -s "$serial" shell am instrument -w -r "$component" | tr -d '\r')
printf '%s\n' "$result"
grep -Fxq 'REACTION_WALL_LOCAL_FIXTURE_PASS' <<<"$result"
grep -Fxq 'INSTRUMENTATION_CODE: -1' <<<"$result"
