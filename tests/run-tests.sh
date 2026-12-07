#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p .test-classes
javac -d .test-classes app/src/main/java/online/playy/wasp/ServerAddress.java app/src/main/java/online/playy/wasp/ServerProbe.java tests/ServerAddressTest.java tests/ServerProbeTest.java
java -cp .test-classes ServerAddressTest
java --add-modules jdk.httpserver -cp .test-classes ServerProbeTest
rm -rf .test-classes
