#!/usr/bin/env bash
# Runs OpenNES's RomM sync code against a live RomM server.
# Needs: kotlinc on PATH (or KOTLINC), the org.json jar (JSON_JAR),
# ROMM_URL and ROMM_TOKEN (a client token with me.read, roms.read,
# platforms.read, assets.read, assets.write, devices.read, devices.write).
# The server must list "LAN Master.nes" and "Tobu NES.nes" as NES games.
# Use a throwaway test server: this uploads saves and states.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
root="$(cd "$here/../.." && pwd)"
src="$root/lemuroid-app/src/main/java/com/swordfish/lemuroid/app/shared/romm"
kotlinc="${KOTLINC:-kotlinc}"
: "${JSON_JAR:?set JSON_JAR to the org.json jar}"

for name in MAX_SYNC_SAVE_BYTES SYNC_SLOT SYNC_EMULATOR; do
  want="$(grep -E "const val $name = " "$src/RommApiClient.kt" | sed 's/.*= //')"
  have="$(grep -E "const val $name = " "$here/RommApiClient.kt" | sed 's/.*= //')"
  if [ "$want" != "$have" ]; then
    echo "RommApiClient.kt is out of date: $name is $want in the app" >&2
    exit 2
  fi
done

out="$(mktemp -d)"
"$kotlinc" -nowarn -cp "$JSON_JAR" -d "$out/contract.jar" \
  "$here/RommLiveContract.kt" "$here/RommApiClient.kt" \
  "$src/RommAccountIdentity.kt" "$src/RommServerIdentity.kt" \
  "$src/RommDeviceRegistration.kt" "$src/RommDeviceSyncNegotiationRequest.kt" \
  "$src/RommDeviceSyncProtocol.kt" "$src/RommTwoWaySyncPlan.kt" \
  "$src/RommLocalSaveFiles.kt" "$src/RommSafeStreamRead.kt" "$src/RommStateSlotPlan.kt"
kotlin_lib="$(dirname "$(command -v "$kotlinc")")/../lib/kotlin-stdlib.jar"
java -cp "$out/contract.jar:$JSON_JAR:$kotlin_lib" com.swordfish.lemuroid.app.shared.romm.RommLiveContractKt
