#!/usr/bin/env bash
# Runs ./gradlew "$@" holding the lane's single Gradle lock, so parallel agents never run more
# than the container's build budget at once. Usage: build_scripts/fire_anim/gradle_slot.sh test --tests X
exec flock /tmp/lane-fire-gradle.lock ./gradlew "$@"
