#!/bin/sh
# Run a download again if it fails: sh scripts/retry.sh ATTEMPTS COMMAND...
# Only for fetching tools from outside services. Never wrap a build or a test: a real failure must show.
set -eu
attempts=$1
shift
attempt=1
until "$@"; do
    status=$?
    if [ "$attempt" -ge "$attempts" ]; then
        echo "RETRY gave up after $attempts attempts: $1" >&2
        exit "$status"
    fi
    echo "RETRY attempt $attempt of $attempts failed ($status): $1" >&2
    sleep "$((attempt * ${RDD_RETRY_SECONDS:-15}))"
    attempt=$((attempt + 1))
done
