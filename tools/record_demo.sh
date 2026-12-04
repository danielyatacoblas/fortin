#!/usr/bin/env bash
# Records the README demo on a connected emulator/device with adb screenrecord.
# Needs a DEBUG build (only debug can lift FLAG_SECURE, via the showcase extra) installed on the device.
# Coordinates are for a 1080x2400 screen (Medium Phone AVD). Output: docs/media/raw-demo.mp4.
# Then: ffmpeg -i docs/media/raw-demo.mp4 -c:v libx264 -crf 27 -preset slow -movflags +faststart -an docs/media/demo.mp4
set -euo pipefail
export MSYS_NO_PATHCONV=1
APP=io.github.danielyatacoblas.fortin
tap() { adb shell input tap "$1" "$2"; sleep "$3"; }

adb shell am force-stop "$APP"
adb shell am start -n "$APP/.MainActivity" --es fortin.showcase true > /dev/null
sleep 12                                   # cold start + font download on a slow emulator
adb shell screenrecord --bit-rate 8000000 --time-limit 60 /sdcard/fortin-demo.mp4 &
REC=$!
sleep 2
adb shell input swipe 900 1300 150 1300 300; sleep 2.5   # onboarding page 2
adb shell input swipe 900 1300 150 1300 300; sleep 2.5   # onboarding page 3
tap 540 2225 9                             # "Probar con datos de ejemplo"
adb shell input swipe 540 1800 540 800 600; sleep 2.5
tap 418 2232 4                             # Movimientos
tap 596 2232 4.5                           # Insights
tap 776 2232 5                             # Seguridad
tap 952 2232 3                             # Ajustes
tap 184 2232 3                             # Inicio
adb shell pkill -INT screenrecord || true
wait "$REC" 2>/dev/null || true
sleep 2
adb pull /sdcard/fortin-demo.mp4 docs/media/raw-demo.mp4
adb shell rm /sdcard/fortin-demo.mp4
