#!/bin/bash
# iPhone XR and iPhone 11 use the same 414 × 896 pt canvas at 2×.
set -euo pipefail
cd "$(dirname "$0")"
runtime=$(xcrun simctl list runtimes --json | python3 -c '
import json, sys
ids = [r["identifier"] for r in json.load(sys.stdin)["runtimes"]
       if r["isAvailable"] and ".iOS-18-" in r["identifier"]]
if not ids:
    sys.exit("No available iOS 18 simulator")
print(ids[-1])')
device=$(xcrun simctl create NextLesson-XR com.apple.CoreSimulator.SimDeviceType.iPhone-XR "$runtime" ||
         xcrun simctl create NextLesson-11 com.apple.CoreSimulator.SimDeviceType.iPhone-11 "$runtime")
trap 'xcrun simctl delete "$device"' EXIT
xcrun simctl boot "$device"
build="${RUNNER_TEMP:-$PWD}/NextLessonSimulator"
xcodebuild -quiet -project NextLesson.xcodeproj -scheme NextLesson -configuration Debug \
  -destination 'generic/platform=iOS Simulator' -derivedDataPath "$build" CODE_SIGNING_ALLOWED=NO build
xcrun simctl bootstatus "$device" -b
xcrun simctl install "$device" "$build/Build/Products/Debug-iphonesimulator/NextLesson.app"
xcrun simctl launch "$device" com.nextlesson.ios -previewMonday
for appearance in light dark; do
  xcrun simctl ui "$device" appearance "$appearance"
  sleep 4
  xcrun simctl io "$device" screenshot "$appearance.png"
  sips -g pixelWidth -g pixelHeight "$appearance.png"
done
