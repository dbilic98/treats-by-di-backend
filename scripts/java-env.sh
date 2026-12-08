#!/usr/bin/env bash
# Repo-local Java 25 environment for the Treats by DI backend.
#
# Usage:
#   source scripts/java-env.sh
#
# Exports JAVA_HOME/PATH for the current shell, preferring a JDK 25 from:
#   1. SDKMAN's installed Java candidates (matches .sdkmanrc)
#   2. macOS /usr/libexec/java_home (system-wide JDKs)
#   3. An existing JAVA_HOME that already points at JDK 25
#
# Fails with a clear message if no JDK 25 is available. Safe to source
# repeatedly; it is a no-op beyond re-exporting the same paths.

_java_env_major() {
  "$1/bin/java" -version 2>&1 | awk -F'"' '/version/ {print $2}' | cut -d. -f1
}

_java_env_find() {
  local candidates=() dir jh
  local sdk_dir="${SDKMAN_DIR:-$HOME/.sdkman}"

  if [[ -d "$sdk_dir/candidates/java" ]]; then
    for dir in "$sdk_dir"/candidates/java/*; do
      [[ -d "$dir" ]] && candidates+=("$dir")
    done
  fi

  if [[ -x /usr/libexec/java_home ]]; then
    jh=$(/usr/libexec/java_home -v 25 2>/dev/null) && candidates+=("$jh")
  fi

  [[ -n "${JAVA_HOME:-}" ]] && candidates+=("$JAVA_HOME")

  for dir in "${candidates[@]}"; do
    [[ -x "$dir/bin/java" ]] || continue
    if [[ "$(_java_env_major "$dir")" == "25" ]]; then
      printf '%s\n' "$dir"
      return 0
    fi
  done

  return 1
}

if _java_env_home=$(_java_env_find); then
  export JAVA_HOME="$_java_env_home"
  export PATH="$JAVA_HOME/bin:$PATH"
  echo "JAVA_HOME=$JAVA_HOME (Java $(_java_env_major "$JAVA_HOME"))"
else
  echo "error: JDK 25 not found. Run 'sdk env install' in this repo or install a JDK 25 and set JAVA_HOME." >&2
  unset _java_env_home
  return 1 2>/dev/null || exit 1
fi

unset _java_env_home _java_env_find _java_env_major
