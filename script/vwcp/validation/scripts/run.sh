#!/usr/bin/env bash
# Generated diagnostics remain outside the checkout.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
if [[ $# -lt 1 ]]; then
    echo "usage: $0 EVIDENCE_DIR [maven options ...]" >&2
    exit 2
fi
mkdir -p "$1"
evidence="$(cd "$1" && pwd)"
shift

record() {
    local name=$1
    shift
    local rc=0
    "$@" >"$evidence/$name.log" 2>&1 || rc=$?
    echo "$rc" >"$evidence/$name.exit"
    if (( rc != 0 )); then
        tail -30 "$evidence/$name.log" >&2
    fi
    return "$rc"
}

java_bin=java
if [[ -n ${JAVA_HOME:-} ]]; then
    java_bin="$JAVA_HOME/bin/java"
fi
record junit mvn -B -ntp -C "$@" -f "$root/pom.xml" clean test
mkdir -p "$evidence/junit-xml"
cp -a "$root/target/surefire-reports/." "$evidence/junit-xml"
record c-compile cc -std=c11 -Wall -Wextra -Werror -O2 "$root/reference-c/vwcp.c" -lcrypto -o "$evidence/vwcp-c"
record c-sanitizer-compile cc -std=c11 -Wall -Wextra -Werror -O1 -g -fsanitize=address,undefined \
    -fno-sanitize-recover=all -no-pie "$root/reference-c/vwcp.c" -lcrypto -o "$evidence/vwcp-c-sanitized"
record vectors python3 "$root/scripts/vectors.py" --java "$java_bin" --c "$evidence/vwcp-c-sanitized"
record c-budget python3 "$root/scripts/vectors.py" --c "$evidence/vwcp-c" --bench
record java-budget "$java_bin" -Xmx512m -cp "$root/target/classes" lab.vwcp.Budget "$evidence/bench"
