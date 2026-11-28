#!/usr/bin/env bash
# Convenience launcher: ./radar.sh add DBMS "Normal forms"
cd "$(dirname "$0")"
[ -d out ] || ./build.sh >/dev/null
exec java -cp out com.pavin.revisionradar.Main "$@"
