# RomM live sync test

Runs OpenNES's own RomM sync code against a real RomM server, without a phone.

The Kotlin files under `lemuroid-app/.../shared/romm` that decide what sync does
(device registration, the negotiation request, RomM's answer, the two-way plan,
replacing a save file, save-state slot names) are compiled as they ship. Only the
HTTP calls are re-created, with the same paths, parameters and bodies as
`RommApiClient`.

Two simulated devices share one account: the phone and a second client. The test
checks upload, download with backup, a conflict when both sides change, RomM
refusing a plain upload over newer progress, Keep phone save, a new phone with a
different save, a new phone with none, state slots, and that a save deleted on the
server stays on the phone.

## Run it

CI runs it on every change to the RomM code (`.github/workflows/romm-live.yml`).
Locally, with Docker, Java 17, `kotlinc` and the org.json jar:

```
scripts/romm-live/start-romm.sh path/to/homebrew-roms /tmp/romm-token
JSON_JAR=path/to/json.jar ROMM_URL=http://127.0.0.1:8080 \
  ROMM_TOKEN="$(cat /tmp/romm-token)" ROMM_TEST_SERVER=throwaway \
  scripts/romm-live/run.sh
```

The ROM folder needs `LAN Master.nes` and `Tobu NES.nes`. Never point it at a real
server: it uploads and deletes saves, and needs a fresh server every run because
RomM remembers deleted saves.

A pass here is not device acceptance. The phone test in `docs/DEVICE_TEST.md` and a
session against your own server are still needed.
