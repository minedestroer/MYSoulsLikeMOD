#!/usr/bin/env sh
# Runs the tests that need no Minecraft. Needs: apt-get install liblombok-java libjsr305-java junit5,
# a checkout of github.com/KosmX/minecraftPlayerAnimator in $PAL_SRC, and gson, slf4j and
# jetbrains-annotations jars in $LIBS (a Gradle install's lib folder works).
set -e
cd "$(dirname "$0")/.."
: "${PAL_SRC:?set PAL_SRC}" "${LIBS:=/opt/gradle/lib}"
OUT=$(mktemp -d)
J=/usr/share/java/junit-platform-console-standalone.jar
CP=/usr/share/java/lombok.jar:/usr/share/java/jsr305.jar
for j in "$LIBS"/gson-*.jar "$LIBS"/annotations-*.jar "$LIBS"/slf4j-api-*.jar; do CP=$CP:$j; done
python3 tools/generate_animations.py
javac -nowarn -d "$OUT/pal" -cp "$CP" -processor 'lombok.launch.AnnotationProcessorHider$AnnotationProcessor' \
    $(find "$PAL_SRC/coreLib/src/main/java" -name '*.java')
javac -d "$OUT/mod" -cp "$CP:$OUT/pal:$J" \
    $(find src/main/java/com/soulscombat/core src/main/java/com/soulscombat/client/animation src/test -name '*.java')
java -jar $J execute -cp "$OUT/mod:$OUT/pal:$CP" --scan-classpath "$OUT/mod" --disable-banner --disable-ansi-colors
