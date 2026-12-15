#!/bin/sh
# Gradle wrapper launcher (equivalent to the generated script).
APP_HOME=$(cd "$(dirname "$0")" && pwd)
JAVA_CMD=${JAVA_HOME:+$JAVA_HOME/bin/java}
JAVA_CMD=${JAVA_CMD:-java}
exec "$JAVA_CMD" -cp "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" \
  org.gradle.wrapper.GradleWrapperMain "$@"
