#!/usr/bin/env bash
# Create original media fixtures for Reaction Wall QA. No provider or account required.
set -euo pipefail

if [[ $# -ne 1 || -z "$1" ]]; then
  printf 'Usage: bash %s NEW_OUTPUT_DIRECTORY\n' "$0" >&2
  exit 2
fi
for tool in ffmpeg ffprobe; do command -v "$tool" >/dev/null; done
output=$1
[[ ! -e "$output" && ! -L "$output" ]] || { echo 'Output directory must not exist.' >&2; exit 2; }
parent=$(dirname -- "$output")
[[ -d "$parent" ]] || { echo 'Output parent directory must exist.' >&2; exit 2; }
staging=$(mktemp -d -- "$parent/.reaction-fixtures.XXXXXXXX")
trap 'rm -rf -- "$staging"' EXIT
# Low-resolution constrained-baseline H.264 is intentional: the purpose is
# independent session behaviour, not a codec or hardware throughput benchmark.
for variant in master healthy-reactor; do
  if [[ "$variant" == master ]]; then
    pattern='testsrc2=size=160x90:rate=15'
  else
    pattern='testsrc=size=160x90:rate=15'
  fi
  ffmpeg -nostdin -v error -f lavfi -i "$pattern" -t 30 -an \
    -c:v libx264 -profile:v baseline -pix_fmt yuv420p -threads 1 \
    -flags:v +bitexact -fflags +bitexact -movflags +faststart "$staging/$variant.mp4"
  ffmpeg -nostdin -v error -xerror -i "$staging/$variant.mp4" -f null -
  media=$(ffprobe -v error -select_streams v:0 \
    -show_entries stream=codec_name,width,height,duration -of csv=p=0 "$staging/$variant.mp4")
  [[ "$media" == h264,160,90,30.000000 ]] || { echo "Unexpected fixture shape ($variant)." >&2; exit 1; }
  first=$(ffmpeg -nostdin -v error -ss 2 -i "$staging/$variant.mp4" -frames:v 1 -f md5 -)
  later=$(ffmpeg -nostdin -v error -ss 4 -i "$staging/$variant.mp4" -frames:v 1 -f md5 -)
  [[ "$first" != "$later" ]] || { echo "Fixture has no motion ($variant)." >&2; exit 1; }
done

# Local malformed-sibling path: malformed container bytes are logically
# distinct from an empty format response. Both fault cases need separate checks.
printf 'reaction-wall-invalid-media\n' > "$staging/malformed-reactor.mp4"
if ffprobe -v error "$staging/malformed-reactor.mp4" >/dev/null 2>&1; then
  echo 'Malformed fixture unexpectedly passed format recognition.' >&2
  exit 1
fi
# -T prevents moving an output dir inside a raced directory.
mv -T -n -- "$staging" "$output"
[[ ! -d "$staging" ]] || { echo 'Output directory appeared during fixture generation.' >&2; exit 2; }
printf 'Fixture checks passed: two playable local clips and one malformed sibling.\n'
