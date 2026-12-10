#!/usr/bin/env bash
# Screenshots the rider pose and the item model from every angle for one target.
#   tools/posetest.sh 1.21.1-fabric
set -u
T="$1"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
RUN="$ROOT/targets/$T/run"
mkdir -p "$RUN"
rm -rf "$RUN/screenshots" "$RUN/saves"
printf 'pauseOnLostFocus:false\nrenderDistance:4\nguiScale:2\nonboardAccessibility:false\ntutorialStep:none\n' > "$RUN/options.txt"
cd "$ROOT"
timeout 1200 xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew ":$T:runClient" -Ptargets="$T" -Pdevtest -Pposetest --console=plain -q > "$RUN/../posetest.log" 2>&1
echo "exit=$? target=$T"
grep -E "Mixin apply|InvalidInjection|NoSuchMethod|---- Minecraft Crash|Missing model|Unable to load model|goofypogo.*(ERROR|Exception)" "$RUN/../posetest.log" | head -5
ls "$RUN/screenshots" 2>/dev/null
