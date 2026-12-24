#!/bin/bash
# Runs Gradle in whichever of the two slots is free. Use from a worktree root.
S=/tmp/claude-0/s/980733053238/scratchpad; export ANDROID_HOME=/opt/android-sdk
while :; do for l in gradle.lock gradle2.lock; do exec 9>"$S/$l"; if flock -n 9; then
 if [ "$1" = shoot ]; then shift; bash docs/rooms/screenshots/shoot.sh "$@" 9>&-; exit $?; fi
 ./gradlew "-Dorg.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8" -Dorg.gradle.daemon.idletimeout=90000 -Pkotlin.compiler.execution.strategy=in-process --max-workers=2 --console=plain "$@" 9>&-; exit $?; fi; done; sleep 4; done
