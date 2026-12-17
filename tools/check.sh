#!/usr/bin/env sh
# Full verification: compiles the mod against Minecraft/NeoForge/Player Animator and runs tests.
cd "$(dirname "$0")/.." && python3 tools/generate_animations.py && ./gradlew build
