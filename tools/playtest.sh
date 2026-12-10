#!/usr/bin/env bash
# Runs the automated playtest for one target in a virtual display and prints a summary.
#   tools/playtest.sh 1.21.1-neoforge
set -u
T="$1"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
RUN="$ROOT/targets/$T/run"
mkdir -p "$RUN"
rm -rf "$RUN/screenshots" "$RUN/saves" "$RUN/pogotest.csv" "$RUN/config/goofypogo.json"
printf 'pauseOnLostFocus:false\nrenderDistance:6\nguiScale:2\nonboardAccessibility:false\ntutorialStep:none\n' > "$RUN/options.txt"
cd "$ROOT"
for attempt in 1 2 3 4 5; do
  timeout 1500 xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew ":$T:runClient" -Ptargets="$T" -Pdevtest --console=plain -q > "$RUN/../playtest.log" 2>&1
  code=$?
  grep -q "status code 429" "$RUN/../playtest.log" || break
  echo "maven central rate limit, retry $attempt"; sleep $((60 * attempt))
done
echo "exit=$code target=$T"
grep -E "Mixin apply|InvalidInjection|InvalidMixin|NoSuchMethod|NoClassDef|---- Minecraft Crash|goofypogo.*(ERROR|Exception)" "$RUN/../playtest.log" | head -5
if [ -f "$RUN/pogotest.csv" ]; then
  python3 - "$RUN/pogotest.csv" <<'PY'
import sys
rows=[l.rstrip('\n').split(',') for l in open(sys.argv[1])][1:]
pops=[(p[0], ','.join(p[10:])) for p in rows if ','.join(p[10:])]
bounces=sum(1 for p in rows if p[7]=='true')
print(f"ticks={len(rows)} ground_ticks={bounces} max_y={max(float(p[2]) for p in rows):.1f}")
print("popups:", pops)
PY
  ls "$RUN/screenshots" | wc -l
else
  echo "NO CSV: playtest did not reach the world"
fi
