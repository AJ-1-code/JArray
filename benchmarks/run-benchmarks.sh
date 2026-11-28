#!/usr/bin/env bash
# Usage: benchmarks/run-benchmarks.sh [quick|standard|full] [extra JMH args...]
#
#   quick     ~minutes   sanity check; 1 fork, 2 sizes.   NOT suitable for publishing numbers.
#   standard  ~1-2 h     2 forks, 3 sizes (8 / 1,024 / 100,000).
#   full      many hours 3 forks, all sizes, as annotated in the sources.
#
# Results (JSON) go to benchmarks/results/<profile>-<UTC timestamp>.json together with an
# environment.txt describing the machine, so every result file is reproducible and attributable.
set -euo pipefail
cd "$(dirname "$0")/.."

profile="${1:-quick}"; shift || true
stamp="$(date -u +%Y%m%dT%H%M%SZ)"
out="benchmarks/results"; mkdir -p "$out"

case "$profile" in
  quick)    args="-f 1 -wi 2 -w 300ms -i 3 -r 300ms -p n=128,100000" ;;
  standard) args="-f 2 -wi 3 -w 1s -i 5 -r 1s -p n=8,1024,100000" ;;
  full)     args="" ;;   # use the @Fork/@Warmup/@Measurement/@Param values in the sources
  *) echo "unknown profile '$profile' (quick|standard|full)"; exit 2 ;;
esac

{
  echo "profile:   $profile"
  echo "date(UTC): $stamp"
  echo "git:       $(git rev-parse --short HEAD 2>/dev/null || echo n/a) $(git describe --tags --always --dirty 2>/dev/null || true)"
  echo "os:        $(uname -srm)"
  echo "cpu:       $( (lscpu 2>/dev/null | grep -E 'Model name|^CPU\(s\)|Thread|Core|MHz' ) || sysctl -n machdep.cpu.brand_string 2>/dev/null || echo unknown)"
  echo "memory:    $( (free -h 2>/dev/null | sed -n 2p) || sysctl -n hw.memsize 2>/dev/null || echo unknown)"
  echo "java:      $(java -version 2>&1 | head -1)"
  echo "jmh args:  $args -prof gc -rf json $*"
  echo "note:      close other applications, plug in power, disable CPU frequency scaling if you can."
} > "$out/$profile-$stamp.environment.txt"

./gradlew :benchmarks:jmh -PjmhArgs="$args -prof gc -rf json -rff $PWD/$out/$profile-$stamp.json $*"
echo "Results: $out/$profile-$stamp.json"
echo "Summary: python3 benchmarks/scripts/summarize.py $out/$profile-$stamp.json"
