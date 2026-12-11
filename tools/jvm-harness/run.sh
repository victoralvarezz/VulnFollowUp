#!/usr/bin/env bash
# Compila y ejecuta en la JVM el VulnRepository REAL + el escenario de medición. Requiere kotlinc (https://kotlinlang.org/docs/command-line.html).
set -euo pipefail
cd "$(dirname "$0")"; SRC=../../android-app/app/src; M=$SRC/main/java/es/nebrija/vulnfollowup
KC=${KOTLINC:-kotlinc}; OUT=$(mktemp -d)
$KC -nowarn -d "$OUT" stubs/Dto.kt stubs/retrofit2/HttpException.kt $M/domain/Domain.kt $M/data/Repository.kt \
    $SRC/test/java/es/nebrija/vulnfollowup/SavingsScenario.kt Main.kt -cp "${KOTLIN_HOME:-$(dirname $(dirname $(readlink -f $(command -v $KC))))}/lib/kotlinx-coroutines-core-jvm.jar" 2>&1 | grep -v "^warning" || true
java -Dfile.encoding=UTF-8 -cp "$OUT:${KOTLIN_HOME:-$(dirname $(dirname $(readlink -f $(command -v $KC))))}/lib/kotlin-stdlib.jar:${KOTLIN_HOME:-$(dirname $(dirname $(readlink -f $(command -v $KC))))}/lib/kotlinx-coroutines-core-jvm.jar" MainKt
