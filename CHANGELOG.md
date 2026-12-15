# Changelog

## [Unreleased]

- **0.1.14 (2026-12-15):** RomM addresses on Tailscale (100.64.0.0/10, such as 100.115.152.28:8081) are accepted over plain HTTP, like home-network addresses; Tailscale already encrypts that traffic and the range is not reachable from the internet. An address typed without http:// or https:// gets http:// for a home or Tailscale IP and https:// for anything else. Other addresses now say what is wrong (bad address, or no RomM sign-in there) instead of the generic error.

- **0.1.13 (2026-12-15):** RomM can have more than one address (Settings → RomM library → Other addresses), for example your home address and a remote one. OpenNES tries each in turn when one can't be reached and keeps using the one that answered. A new address is checked first: it must sign in to the same RomM account. The first address stays the server's identity, so switching address keeps sync history and the library. Only a failure to connect moves a request, so an upload is never sent twice. Addresses outside your home network need HTTPS. RomM covers cached from the home address may not load while away.

- **0.1.12 (2026-12-15):** the emulator smoke test now covers the whole run on Android 14 and 16: two homebrew games start, rewind, landscape, pause menu (opened by holding MENU), save and load state, controller editor, Zapper switch, quit and relaunch, and Settings, with no crashes. It has a store mode that takes clean screenshots; six of them, showing only the public-domain game LAN Master, are now in `fastlane/.../phoneScreenshots/`. A short final test list for the owner sits at the top of `docs/DEVICE_TEST.md`.

- **0.1.11 (2026-12-15):** the Play bundle check failed once because two parts of the native build downloaded CMake at the same moment; the build workflows now install it once first. The Play description mentions RomM save sync. The emulator smoke test publishes its screenshots to an `emulator-results/api-N` branch for review.

- **0.1.10 (2026-12-15):** RomM sync no longer uploads over progress another device saved since this phone's last sync. A test against a real RomM 5.4.1 showed RomM still answers "upload" in that case (it has no history for the other device's new save); the server's own refusal had been the only thing stopping the overwrite. The phone now asks, as it does for every other both-changed case. Added a live sync test (`scripts/romm-live/`, runs in CI on RomM changes against a throwaway server) and a manual emulator smoke test (`OpenNES Emulator Smoke Test`) that plays two homebrew games on clean Android emulators.

- **0.1.9 (2026-12-15):** the Nov 29 cover and transport-control changes never reached the test APK because one line in `NesBoxArtUrls.kt` failed the Kotlin format check; it now passes, so the rolling build publishes again. Removed two leftover Lemuroid store screenshots (a Game Boy game and Lemuroid's pause menu) from `fastlane/`; they showed another app.

- Protect local saves and state slots during RomM transfers, retry partial background sync, release external-controller inputs on disconnect, respect audio focus, and show last-played achievement counts in game details.

- Gameplay position and scale now have independent portrait and landscape settings. Transport buttons follow touch feedback on press and release, and their positions can be reset separately. D-pad calibration can be toggled without clearing its adjustments.

- Phase 1 restores larger D-pad and A/B artwork within the existing button bounds, adds a direct Resume action to in-game Settings, keeps remote-only covers shaded during connection changes, and cleans catalogue suffixes in RomM display names.

- **Opening screen waits for every cover (2026-11-15):** it now stays until all box art in the library has loaded, local and RomM (previously the first 30 RomM covers, with an 8 s limit), showing "Loading box art · 12 of 48". Covers load 8 at a time. A 20 s limit keeps an offline server from holding it.

- **RetroAchievements options (2026-11-15, no device test yet):** Settings → RetroAchievements now has Encore mode, Unofficial achievements and Spectator mode (applied when a game starts), and Notification switches for unlocks, the session-start banner, progress, leaderboards and on-screen trackers. The in-game Achievements screen shows how many frames the achievements client has checked this session, to confirm it is evaluating the game.

- **No more cover flashes (2026-11-15):** a cover that is still loading now shows the blank box and fades in, instead of the green letter card; the letter card is only for a game with no cover at all. The opening screen waits for covers every time the library opens (it used to skip that wait when Android had kept the app running), and waits until the library actually shows any cover it just fixed. Games with no cover anywhere are rechecked weekly instead of on every launch, so they can't hold the opening screen.

- **Left-handed layout (2026-11-14, no device test yet):** Settings → Controls → **Left-handed layout** puts the D-pad (with Select) on the right and A/B (with Start and Menu) on the left, in portrait and landscape. Each side is mirrored as a whole, but B stays to the left of A. Rewind and fast-forward move to the screen-centre side of Menu. Saved button positions and sizes are kept per cluster. First-time setup has a Left-handed layout checkbox on the controller step.

- **Covers and the Hardcore notice (2026-11-14):** at startup every game on the phone is now checked for a cover that really loads: its current one, the file-name match, then the catalogue's regional names for its title (USA; Japan, USA; USA, Europe; World; Europe; Japan). The one that works is saved, so the next launch is instant. The start-of-game mode notice is now a single styled banner shown only when RetroAchievements is signed in and connected; the separate Hardcore toast is gone.

- **OpenNES Hardcore is available as the app's own mode (2026-11-14, no device test yet).** Choose Casual or Hardcore per game, as a default in Settings → Advanced → Hardcore, or during first-time setup. Hardcore starts the game fresh and turns off loading states, rewind, cheats and Game Genie. It is labeled throughout as not applying to RetroAchievements: until OpenNES is approved, RetroAchievements is always told the session is Casual.

- **Hardcore mode built, locked until RetroAchievements approves OpenNES (2026-11-14, no device test yet).** Release builds are still Casual-only. Hardcore is chosen per game before launch and boots the game fresh; the achievements client is told the mode once, before sign-in. Switching to Casual mid-game is allowed (pause menu); leaving the app also drops to Casual, opening the pause menu does not. Leaderboard attempts, challenge indicators, measured progress and the session's mode are shown in play, and Restart resets achievement logic. Debug builds have a labeled test switch under Settings → Advanced → Hardcore. See `docs/HARDCORE_COMPLIANCE_AUDIT.md` and the draft request in `docs/RETROACHIEVEMENTS_APPROVAL_REQUEST.md`. The privacy policy now states retention, server locations and GDPR.

- **Pause menu cover, second attempt (2026-11-14):** before launch the library now saves the exact bitmap it has on screen (falling back to loading each candidate cover), and the pause menu always uses that saved file first.

- **Phone-test round 6 (2026-11-14):**
  - **Factory reset** now also disconnects RomM, turns save sync off and returns to first-time setup. Saves and save states are still kept.
  - **Scanning is visible:** the setup card no longer hides when RomM games are listed, and a "Finding your NES games" line shows while a scan runs with games already present.
  - **QR scanner** opens in portrait instead of the library's default landscape.
  - **Pause menu:** the Game audio row matches the other rows' height and has an icon.

- **Phone-test round 5 (2026-11-14):**
  - **Continue card redone:** the last game played sits on one tappable panel with a larger title and a full-width Resume button, and is no longer repeated in Recently played.
  - **"Running game" no longer sticks after Quit:** the library keeps checking until the closed game has finished shutting down.
  - **Pause menu:** the panel is laid out in the first frame and the window's own dim is the only darkening layer (it used to draw an empty dimmed frame, then the panel, under two stacked dims).

- **Phone-test round 4 (2026-11-14):**
  - **RomM names and details:** a game downloaded from RomM now shows RomM's name, and takes RomM's genre and description when it has none. A name you chose yourself is never replaced.
  - **More covers:** a game with no cover and no region in its file name now tries the Libretro catalogue's US box art for its title.
  - **Rewind and fast-forward appear with the controller** instead of after the game finishes loading.
  - **Pause menu:** the cover is decoded before the first frame, so it no longer pops in over a letter tile.

- **Phone-test round 3 (2026-11-14):**
  - **Covers come from RomM itself.** A RomM game's cover is now the image RomM stores for it (`path_cover_large`, served by your own server without a token), falling back to IGDB. Before, only IGDB-hosted covers were accepted, so games RomM matched elsewhere showed letter tiles.
  - **The opening screen waits for covers.** It now stays until the library, the RomM catalogue and the covers of the first shelves are loaded (at most 8 s), so the library is complete when it appears.
  - **Pause menu cover:** the library saves the cover it shows just before launch, and the pause menu (a separate process) displays that file, also offline.
  - The "Starting game…" screen shows the matched game name. The rewind button is no longer dimmed.

- **Phone-test round 2 (2026-11-14):**
  - **Save sync after a game closes now works.** The upload used to start while the closed game's process was still shutting down, so sync skipped exactly the game just played, and it could also be dropped as a "duplicate" of a library-open sync. It now waits for the game process to end (up to 20 s, then retries) and queues behind any other sync.
  - **Save-state slots sync with RomM (device acceptance pending).** The four slots of each matched game sync as `Game.state1`…`Game.state4` under `fceumm` (RetroArch's naming, raw core state). Each slot remembers what was last synced; the unchanged side takes the other's newer state, and when both changed the more recent one wins. A slot replaced on the phone is first copied to a private folder. The Resume autosave state and Hardcore states are not synced. RomM has no version history for states, so a state replaced on the server is gone.
  - **Loading screens:** tapping Play immediately shows a full-screen "Starting game…" (then "Checking RomM for a newer save…") instead of a frozen library and a toast. The opening screen's minimum time now counts from the first drawn frame.
  - **Covers for RomM downloads:** a downloaded game that the library scan gave no cover now uses the cover RomM shows for the same file (IGDB image host only; never replaces an existing or custom cover).
  - **Library:** games that are only on RomM are grayed out again (dimmer still when the server is offline) and keep the cloud badge.
  - **Rewind button** stays visible whenever rewind is on; it is dimmed until there is something to rewind to.
  - **Settings** opens on a short menu (Library, Controls, Gameplay, Display, RetroAchievements, RomM, Advanced, About), each a small page. Save transfer and Hardcore moved into Advanced. RomM settings lead with **Scan QR code**; code/token entry is behind "Connect with a code or token instead", and Check connection / Browse moved under Advanced tools.

- **New app icon (2026-11-14):** Joseph's original cartridge pixel art on the Classic Hardware red. The launcher icon is a vector built from the 32×47 drawing, so it stays sharp at every size; it includes a line-art version for Android 13 themed icons and a 512 px Play Store icon. The source drawing is in `docs/brand/`.

- **Settings and first launch redone (2026-11-14):** Settings is now grouped into Library, Controls, Gameplay, Display, Online, More and About, each row with an icon and plain wording; options that only matter when another is on (HD quality) hide until then, and the rewind switch moved from Advanced to Gameplay. RomM settings show the connection and Save sync first, with backups, archives and browse results under **Advanced tools**. First launch is a four-step guide (welcome, choose your games folder right there, pick controller colors with a live preview, optional RetroAchievements and RomM); every step can be skipped.

- **Phone-test fixes (2026-11-14):** the portrait controller housing now runs edge to edge with square corners instead of a rounded, inset card. The rewind and fast-forward buttons use white vector icons instead of emoji, which Android drew as blue tiles. A RomM download no longer covers the game details with a popup; the Download button itself shows **Downloading… 42%**, then **Adding to your library…**.

- **Save sync pairs games by content too:** a game on the phone now matches the same game on RomM even when the file names differ, using the same ROM fingerprint RomM records (MD5 of the file, or of the largest file in a zip). The status line now says how many games matched, and says plainly when none did.

- **Play signing set up:** the owner's upload key is in the protected `production-signing` environment, and the first signed production bundle (`com.jpluker.opennes`) built and matched its pinned certificate ([run 43604032372](https://github.com/JPLuker/OpenNES/actions/runs/43604032372)).

- **RomM two-way save sync (#8, device and server acceptance pending).** Settings → RomM → **Save sync** turns it on (it registers the phone with RomM automatically). In-game battery saves then sync with your RomM server before a game starts (at most 6 s, so an offline server never blocks play), after it closes, when the library opens and on **Sync now**. Uses RomM 5.4's device sync with the `autosave` slot and `fceumm` emulator, the names RomM's web player and RetroArch sync use, so a save continues on any of them.
  - A save moves only when one side is provably unchanged since the last sync (a per-game record of the last synced save). Otherwise, including the first sync of a game that has a different save on each side, you choose **Keep phone save** or **Use RomM save**. RomM keeps replaced server saves as older versions.
  - Before a downloaded save replaces the phone's, the phone's copy is backed up (listed with the other RomM backups) and the game's autosave state is set aside, so it can't be restored over the new progress.
  - The running game's save is never touched, server-side deletions never delete anything on the phone, and save states are not synced.
  - Fixed: the RomM 5.4 response for "only the phone changed" was rejected as malformed.
  - Needs a RomM token with `assets.read`, `assets.write`, `devices.read` and `devices.write`.

- **Removed dead Lemuroid module:** `lemuroid-app-ext-play` (Google Drive save sync, Play in-app review, Play on-demand core delivery) had already been dropped from the build but was still in the repository, along with its Google Play services and Google API client dependency definitions. Removing it means the source matches what ships and no Google services code can be re-enabled by accident.

- **Translatable text and TalkBack:** moved the remaining hard-coded English in the controller restore dialog, cheat finder, game details (Play, Resume, Casual/Hardcore), game-switch dialog, rename dialog and RomM download-failure dialog into `strings.xml`, with a proper plural for the cheat count. The fast-forward button now has a screen-reader label and button role.

- **Haptic feedback (#44):** the on-screen rewind and fast-forward buttons now vibrate like the rest of the pad (click on press, tick on release with *Press & release*, nothing with *None*); they were silent before. The Touch feedback setting is now re-read whenever a game returns to the foreground, so a change made in Settings applies without relaunching the game.

- **Artwork prefetch fairness:** use limited background requests for the primary cover of each visible NES game before fetching alternate artwork for earlier games, reducing empty covers further down the shelf.

- **RomM save detection:** require a complete ZIP magic signature before interpreting downloaded save bytes as an archive, preventing raw save files with ZIP-like prefixes from being rejected incorrectly.

- **Fix Match cover selection:** recognize combined and additional region tags (such as `(USA, Europe)` and `(Germany)`) without discarding meaningful parenthesized game subtitles.

- **RomM ZIP path validation:** reject `.` directory segments in downloaded ROM and save archives, preventing alternate paths from bypassing duplicate-entry checks.

- **RomM save archive validation:** reject empty or directory-only remote save ZIPs even when their content hash matches, so unusable backups cannot pass verification.

- **RomM save archive integrity:** reject duplicate normalized ZIP paths (including backslash aliases and directory entries) before accepting a remote save hash. Added regression tests for ambiguous archive entries.

- **FDS download safety:** standalone Famicom Disk System files now respect the same 64 MiB maximum as NES ROMs, preventing oversized direct downloads from bypassing the ZIP and NES limits.

- **RomM stream progress:** ROM ZIP verification and remote-save hash checks now fail after repeated zero-byte stream reads instead of potentially looping indefinitely; regression tests cover standalone and zipped save digests.

- **RomM archive path safety:** reject drive-qualified and malformed ZIP paths while allowing legitimate nested directories. Regression tests cover Windows absolute paths, repeated separators, duplicate ZIP entries, and directory entries.

- **RomM import validation:** reject standalone NES files with incomplete 16-byte iNES headers or over the 64 MiB import cap, and reject zipped NES entries with truncated headers. JVM tests cover these boundaries; device acceptance remains pending.

- **Artwork cancellation safety:** background cover prefetch now propagates coroutine cancellation immediately instead of treating it as a failed download and consuming a retry. This is source hardening pending CI and device acceptance.

- **Artwork retry recovery:** failed cover prefetches now retry after a two-minute cooldown rather than being permanently skipped after three failures in one app session. Regression tests cover cooldown boundaries and clock rollback.

- **RomM offline cache integrity:** reject malformed MD5 hashes before writing the account-bound catalogue; previously such a write could succeed but the same snapshot could not be decoded after restart. Regression tests cover malformed, uppercase and absent hashes.

- **Cover prefetch safety:** custom artwork now suppresses unnecessary remote catalogue requests, and non-NES entries cannot request NES covers. JVM regression tests cover custom covers, unrelated systems and ordinary NES artwork. Device acceptance remains pending.

- **Play listing:** replaced the inherited Lemuroid store description ("All in one emulator", 23 systems) with OpenNES text, and removed the Lemuroid screenshot and TV banner. `docs/PLAY_LISTING.md` has ready answers for the Data safety form, permissions, content rating and emulator policy notes. Original screenshots and icon artwork are still needed.

- **0.1.8.** Base version raised so the build that contains the fixes below is easy to recognize in Settings → About.
- **Release paperwork:** added a standalone privacy policy (`PRIVACY.md`), third-party notices (`THIRD_PARTY_NOTICES.md`) and a Settings → About section with version, source/license, notices and privacy links. The inherited `READ_EXTERNAL_STORAGE` permission, which the app never requests, is no longer declared on Android 13 and later.
- **Docs:** the roadmap now opens with one current status table and the list of what blocks 1.0; the single phone checklist is `docs/DEVICE_TEST.md`.

- **Library fixes from the last phone test (device acceptance pending):**
  - **Fix Match updates the cover.** Confirming a match (for example Zelda → Zelda II) now also switches to that game's box art when the built-in catalogue has an entry with exactly that title. A cover you picked yourself is kept; a near-miss title never replaces the art.
  - **Covers no longer reload when navigating.** Every cover surface and the prefetcher now decode at one shared size, so a cover decoded once is reused on shelves, details and search. A cover that has already been shown stays on screen while it is re-requested instead of flashing the generated title card.
  - **Opening loading screen.** The startup screen now stays until the first library snapshot is ready (at least 0.45 s, at most 4 s) instead of a fixed 0.55 s, so the app does not open onto an empty shelf. It never waits for RomM or cover downloads.
  - **RomM games are marked on their cover** with a download badge and "On RomM · Tap to download". A failed download shows its reason and "Retry download" beside the button instead of below the description.
  - **Library responsiveness:** the ROM-folder permission check ran once per game on every screen update; it now runs once per library change or app resume.

- **Controller editor, A and B (#13, device acceptance pending):** dragging A or B now moves the painted button and its touch target together, by the distance dragged, anywhere on screen. Previously the drag was divided by 96 and clipped at the edge of the A/B dial, so the buttons lagged the finger and stopped at the dial rim. Buttons left close together still share one control with one-thumb A+B zones; buttons moved far apart become separate targets. A/B drag positions saved by older builds are reset once (sizes, fine-tune sliders and all other controls are kept), and no saved position can place a button outside the window.

- **Next development batch (device acceptance pending):** add a bounded OpenNES cold-start loading surface while Compose builds the first screen, without waiting on RomM or all cover downloads. Move RomM Download/Play immediately after the cover/title header, before lengthy descriptions, using the same primary action position for installed and remote games.


- **0.1.7 device-test correction batch:** controller drag editing now offers movable real D-pad/A-B groups instead of independent invisible D-pad targets; source keeps input/visual groups on the same PadKit translation path. Broken/slow cover requests show a readable fallback instead of an empty black box, without crossfade flicker.
- **RomM offline UX:** optional library-only 60-second authenticated health checks update remote-only tile status without blocking local games; remote downloads use a primary Download action and a retryable failure dialog. RomM server/live transfers are not part of device acceptance.
- **Fix Match:** applying a verified manual NES candidate now updates the visible library display name while leaving the underlying indexed title/ROM file, saves, artwork, favorites and playtime intact. Real-device acceptance remains pending.


- **M5 shortcut resilience:** external game-launch links are parsed as bounded positive ASCII decimal IDs, rejecting malformed, missing, overflowing, signed or stale IDs without a process crash. Result processing is lifecycle-bound instead of detached GlobalScope, and coroutine cancellation is no longer swallowed. A physical shortcut/URI acceptance case is documented.

- **M5 game launch lifecycle:** Core preference resolution and emulator Activity dispatch now run in the originating lifecycle-owned main-thread coroutine rather than a detached GlobalScope. The app declines launches from destroyed Activities, propagates cancellation, shows a typed failure for unexpected core configuration errors without logging ROM paths and restores background maintenance work if dispatch did not complete. This eliminates a potential rotation/backgrounding race at launch; device acceptance remains required.

- **M7 read-only device sync preview:** a registered RomM user can select a local NES SRAM file, double-check its MD5/SHA-256 fingerprint, and receive one ROM-scoped RomM 5.4 negotiation preview in Settings. Proposed upload/download/conflict/delete/no-op operations are displayed; all non-no-op actions are reported as unexecuted when the short-lived session is closed. No local or remote save content is modified, and a server/account change clears the preview. Live RomM acceptance is still required.


- **M8 debug-to-Play save transfer:** Settings now supports an explicitly user-selected ZIP export/import for NES Casual SRAM and FCEUmm save states. Export double-checks source hashes; import bounds size/count, requires a SHA-256 manifest, stages and verifies everything, and offers an explicit confirmation before committing only new filenames. Existing saves are never overwritten. The emulator process lock prevents a simultaneous running game from mutating files. ROMs, RetroAchievements credentials, RomM tokens, private preferences and Hardcore saves are excluded. This is source implementation; successful phone export/import and reboot/upgrade acceptance are pending.

- **M7 device registration:** explicit RomM 5.4 device registration now uses a cancellable, bounded request, rechecks the current verified account before and after it, and stores a server-issued device ID only for that account/token revision. An anonymous, per-server/account alias is derived from a private no-backup seed; no MAC or real device hostname is sent. Registration never transfers saves, and requires live server verification.
- **M7 sync preparation:** added a bounded, account-pinned negotiation JSON builder for eligible NES `.srm` saves with distinct MD5 wire fingerprints and local SHA-256 integrity, strict ROM IDs/UTC dates, no automatic restore, and failure tests. Negotiation network execution and remote writes remain disabled.
- **M8 production readiness:** a manual, non-publishing signed Play AAB validation workflow now requires an external private keystore, certificate fingerprint pin and protected GitHub environment. Production versionCodes derive monotonically from semantic `VERSION`; debug builds retain their existing development sequence. The new workflow is code-ready but cannot run without owner-managed signing secrets.


- **M0–M4 source-finalization audit:** the branded foundation, NES-only build, library UI, portrait controller and three landscape presentation modes have source implementations. M1 is functionally complete; physical-device acceptance remains separate for M0/M2/M3/M4.
- **M5 save coordination:** manual slot/quick save/load, startup autosave restoration and game reset now share a consistent session mutex and rewind timeline-reset lock, preventing old or concurrent snapshot history from crossing a state restore. Added repeated held-rewind, stale candidate and invalid snapshot regression tests. Source build and device verification are separate requirements.
- **M8 packaging:** removed unused play/dynamic variants while retaining `freeBundle`, the existing development application ID and signing identity. Added strict APK/AAB archive path, bundled bare-ROM and hidden emulation-core rejection with regression fixtures. The standalone unsigned Play bundle workflow also runs on changes to core packaging and its inspectors. Final license/security/ROM audit, Play signing and device verification remain open.

- Add an in-game **hold-to-rewind** surface for Casual sessions. It restores prior volatile snapshots one interval at a time, suppresses new captures while held, releases on touch cancellation/navigation, and coordinates with save/reset. A single accessible activation restores one interval. Device gameplay/audio acceptance is pending.
- Add opt-in independent Up/Down/Left/Right D-pad touch regions with editable bounded directional targets. Untouched layouts preserve the original PadKit cross. Rendered pressed highlights reflect the same four digital input IDs, with composite one-thumb diagonals. Separate portrait/landscape settings remain unchanged; hardware ergonomics are unverified.

- Add a bounded RAM-only Casual rewind candidate: a five-second pause-menu action backed by a 32 MiB / 30-state ring, one-second snapshots, successful-restore timeline commit, session reset guards and exclusive synchronization with Quit/background saves. Advanced Settings can disable rewind snapshot capture and its runtime cost. This is source/CI verified at the initial stage, not yet verified on a phone; hold-to-rewind remains open.
- Add per-game NES Zapper touchscreen opt-in, FCEUmm touchscreen default, native viewport pointer routing for ports 1 and 2, controller-port capability matching and switch persistence. Input cancellation releases the pointer; light-gun accuracy needs device acceptance.
- Add an ARM64 ELF 16 KiB PT_LOAD alignment gate for unsigned Play AAB source validation, passing CI 43257644960. Real Android 16 and Play split installation still require testing.

- Remove the redundant setup wizard panel from root Settings, keeping initial setup in onboarding and controller setup access under Controller Appearance.
- Add a dedicated Hardcore mode information page covering current availability, restrictions, separate-save requirement, and Casual play. It does not falsely expose a functioning Hardcore switch.
- Move the Android toolchain toward API 36 (Gradle 8.11.1 / Android Gradle Plugin 8.10.1), with debug APK target verification and a separate **unsigned** Play AAB validation workflow. Native 16 KiB, signing and device acceptance remain open.

- Replace the two-choice Tilt Sensor pause dialog with a single **Dpad tilt control** switch, preserving the selected on/off state until the pause menu closes and restricting it to supported NES D-pad tilt input.

- Tracked Casual rewind (#11), Zapper touchscreen (#12) and independent controller hitbox improvements (#13) as first-release requirements. Rewind and Zapper now have source implementations, with hardware acceptance pending; controller hitboxes remain open.
- Committed Google Play AAB / Play App Signing delivery and Play-managed updates (#14); no in-app updater. Added API 36, production privacy/IP and debug-to-Play save migration gates.

- Offer a ROM-folder reconnection action when indexed Documents games lose their selected folder or persisted Android read grant; preserve existing library and saves.
- Let an already indexed game start during background library scanning, while still guarding concurrent save synchronization; supersede stale queued scans when a new scan is requested.

- Fix missing Android foreground-service base permission for game startup and enforce both permissions in the APK inspection gate.
- Replace the generic dead-end game error with a safe category for core, ROM, save and rendering failures, plus a return-to-library control.

- Replaced inherited Lemuroid issue templates with OpenNES Android-specific bug and feature reports, including safe log/screenshot guidance.

- Bounded RomM pending-request journal parsing, preserving damaged data without replaying or overwriting it.

- Reviewed leading Android NES emulator gameplay capabilities and documented a scoped OpenNES comparison with rewind and Zapper candidates (not yet implemented).

- Pin Libretro cheat index and file downloads to the same immutable upstream revision, with filename traversal guards.

- Cancel optional NES cheat catalogue HTTP calls when the finder closes; bound response reads and reject stalled remote streams.

- Replaced unbounded RomM catalogue cache reads with a verified size-limited reader and stalled-stream tests.
- Updated project status documentation to distinguish native Casual RetroAchievements implementation from unverified live awards and server sync.

- Linked Fix Match and online metadata lookup cancellations to their running coroutine jobs, stopping network work when search UI is dismissed or changed.
- Documented the security boundary, privacy/network endpoints, proof-based device test matrix and developer handoff expectations.

- Version each CI debug APK using the workflow run number and a single `VERSION` source file; reject APKs whose built package ID, versionCode or versionName differs before publishing.
- Keep the debug signing identity and package ID stable across upgrades; release signing remains separate.


## Unreleased — Library box art and conditional Favorites

- Standardize box art at the original NES retail package proportions (5 × 7.125 inches) across the featured game, library shelves, search, and details.
- Fit the full cover in its frame rather than cropping the printed art.
- Remove the redundant tagline beneath Your NES Library.
- Show the Favorites shelf and bottom navigation destination only when at least one NES game is favorited.
- Update Favorites navigation reactively when favorites are added or removed; return to Home if the last favorite is removed while that destination is open.


## Unreleased — Automatic NES library enrichment

- Automatically enqueue rate-limited, network-constrained metadata jobs after ROM discovery without blocking the emulator or the ROM import process.
- Look up one verified NES Wikidata entry, then use that exact entity's English Wikipedia sitelink to retrieve an attributed article summary.
- Persist description/genre/year and Wikipedia article attribution in Room schema 16; migrate existing games without losing saves, favorites, custom art or edited text.
- Restore eligibility for previously unmatched or short-description games when upgrading so cached negative results do not prevent new enrichment.
- Process at most eight games per background worker, queue additional batches for larger libraries, and retry transient service failures with backoff.
- Add a default-on automatic lookup switch under Settings → Library maintenance; manual refresh remains available and the Home screen has no maintenance panel.
- Display descriptions on Continue Playing and show clickable Wikimedia source attribution in game details.


## Unreleased — Direct on-screen controller dragging

- Add a drag-edit mode launched from the existing controller editor. The D-pad and A/B clusters receive visible outlines and can be moved by touch.
- Preview movement immediately without writing preferences on every pointer update; persist the final position when a drag ends.
- Suppress virtual gameplay input while drag-edit mode is active, and support Done, Android Back and Fine-tune (return to sliders).
- Keep previously configured per-orientation and per-side size and position values. Rotation exits drag mode to prevent editing the wrong orientation.
- The original PadKit controls remain in place for normal NES gameplay and external controller handling.
- Direct dragging is bounded by the existing cluster offset limits; device ergonomics and gesture reliability still require testing.

## Independent NES controller positioning

- Give the D-pad/Select and A/B/Start clusters separate live size, horizontal, and vertical position controls.
- Display actual horizontal and vertical movement in dp instead of unlabeled sliders; support positive and negative offsets with bounded movement.
- Save the left and right clusters independently for portrait and landscape, retaining older saved shared scale and margin settings.
- Allow each cluster to reset independently without changing the other, with existing per-orientation full Reset unchanged.
- Move the underlying PadKit controls with their visual elements so touch hit regions track adjustments.
- Direct on-screen dragging remains future work and real-device layout verification is still needed.

## NES touch controller redesign (first milestone)

- Replace the inherited virtual controller appearance with an original warm-gray/charcoal/deep-red NES-inspired material palette.
- Draw raised cross-shaped D-pad segments, red A/B buttons and capsule-style Start/Select controls while keeping existing PadKit button/axis mappings intact.
- Add an opacity slider in the in-game control editor; visual opacity does not shrink or change the input hit regions.
- Improve independent portrait and landscape controller starting scales, while preserving previously saved per-orientation adjustments.
- Existing menu, multi-touch behavior, external gamepad support, and saved layouts remain handled by the upstream input framework.
- Device testing and deeper independently positioned/dragged control layout customization remain outstanding.

## Bounded library metadata queue

- Add explicit library-wide **Check missing details** action with progress and Stop controls; no unsolicited API requests at startup.
- Process at most 12 eligible NES games per tap, sequentially, with at least a 2.5-second pause between distinct lookups.
- Cache successful/unmatched game checks for 30 days in Room schema 15, and deduplicate identical titles within a batch.
- Only fill blank genre, year and description fields when Wikidata returns one verified NES match; preserve manually entered details, games, saves and playtime.
- Stop a batch on unavailable/rate-limited API responses instead of repeatedly retrying; network failures are not cached as successful checks.
- Process is scoped to the Home ViewModel and ends when the user stops it or the screen is destroyed. No background sync service.

## Verified online NES information

- Add key-free, user-requested lookup from Wikidata's CC0 game catalogue for matching NES titles.
- Verify an exact normalized title, the Wikidata video-game type and the Nintendo Entertainment System platform before suggesting an online result; ambiguous records are rejected.
- Show candidate genre, first publication year and short description before the player confirms the match.
- Fill only empty profile fields via a targeted database update. Existing descriptions, genre, dates, custom names, artwork, ROM paths, playtime and saves remain untouched.
- Store and display a link to the source Wikidata record, removable when the user edits those profile fields manually.
- Add a non-destructive Room 13→14 migration for source provenance; remote provider failures do not block emulator operation.
- This is an explicit lookup feature, not yet an unattended library-wide metadata scraper. The bundled NES catalogue remains the first line of ROM identification.

## Game profile information

- Add optional genre, release year and description fields to each NES game, including a native edit/save interface in game details.
- Preserve existing records through Room 12→13 migration; missing fields remain blank rather than displaying invented metadata.
- Use targeted SQL updates for both personal game details and selected catalogue matches to avoid overwriting concurrent playtime, favorite status or custom artwork.
- Keep existing game saves, ROM paths, custom covers and title overrides untouched.
- External enrichment of these fields is not yet implemented; they can be entered manually until a verified provider is connected.

## User-controlled metadata correction

- Add an offline **Find game info** search inside game details, using the bundled NES Libretro catalogue.
- Present candidate titles and developers for explicit selection; do not automatically assign uncertain matches.
- Applying a chosen catalogue match corrects the base title, developer and box art while preserving custom names, user artwork, saved games, favorites and playtime.
- No new internet provider, account or credential required. ROM file paths and emulator-core data are not altered.

## NES artwork gallery and caching

- Display available NES title screens and gameplay screenshots in the game-details panel, using trusted URLs derived from matched Libretro box art.
- Load gallery images lazily; unavailable images disappear instead of leaving broken previews.
- Prefetch up to 24 shelf cover images into Coil's disk cache for faster repeat browsing and best-effort offline access.
- Suppress only permanent missing-thumbnail (404/410) requests; transient 429/5xx server errors remain retryable.
- Keep manual custom covers, ROMs and saves unchanged.

## Metadata enrichment foundation

- Recheck previously imported NES ROMs when their indexed title, developer, or default box art is incomplete, without requiring users to remove and reimport games.
- Cache the last metadata check per game and defer unsuccessful or incomplete repeat lookups for 30 days to avoid unnecessary work on each library scan.
- Restrict filename, CRC and serial metadata queries to NES at the SQL level and cautiously match region-tagged ROM filenames against catalogue names only when the title match is unambiguous.
- Preserve favorites, custom names, user-supplied covers, saves and cumulative playtime when enriching records.
- Add a non-destructive Room 11→12 database migration. New enrichment uses the existing bundled NES metadata; external Plex-style provider matching remains future work.

## NES audio pacing experiment (Issue #3)

- Request a display mode near 60 Hz for phone NES gameplay when available, to test whether more consistent frame pacing resolves intermittent audio cutouts on high-refresh-rate displays.
- Add a default-on **Prefer 60 Hz NES gameplay** Advanced setting, with a user-controlled opt-out for comparison. Mode selection never changes display resolution.
- Preserve the existing low-latency audio option (off by default) independently.
- **Unverified fix:** actual sound quality must be checked on affected hardware with the setting both on and off.

OpenNES-specific history; upstream Lemuroid release history is not reproduced.

## Unreleased — Library details and artwork fixes

- Tap a game on the OpenNES shelf to see its NES game-detail panel: existing cover, title, developer when available, ROM filename, last played, and recorded playtime.
- Provide direct Play and More options actions using existing functional game/context handlers.
- Switch Libretro box-art URLs to HTTPS for newly scanned games and upgrade legacy HTTP links at display time without changing custom user cover URIs.
- This uses existing indexed metadata; automatic enrichment, artwork matching beyond Libretro, and RetroAchievements remain separate ongoing work.

## Simple APK distribution

- Publish a directly downloadable `OpenNES-debug.apk` to a rolling GitHub development prerelease after every successful master build and Kotlin lint pass.
- Update the same download URL after successful builds and keep the previous known-good APK if validation fails.
- Use direct commits to `master` for routine development rather than new pull requests; retain the unsigned-production-key debug build path.

## OpenNES game library (M2, first batch)

- Introduce an original NES-inspired home library: recently played, favorites, discovery shelf, and a prominent resume-game panel.
- Add true cumulative foreground gameplay session tracking, displayed on game tiles; paused/background time is excluded, and prior sessions are intentionally reported as untracked.
- Add a Room 10→11 migration that preserves existing games and saves while initializing historic playtime to zero.
- Provide direct search and settings controls on the new home screen instead of the inherited top bar.
- Achievement progress is not fabricated: RetroAchievements remains a separate implementation milestone.

## NES-only cleanup (M1)

- Reduced the debug APK from **222,012,846** to **32,367,426 bytes** (85.4% smaller), eliminating all 76 unrelated Libretro core binaries while retaining FCEUmm across four ABIs.
- Restricted registered game systems and library discovery to NES/Famicom.
- Removed non-NES dynamic-feature builds, 23 unrelated touchscreen layouts, 20 non-NES system icons, and the multi-console navigation entry.
- Removed unnecessary core-selection and BIOS settings links.
- Fixed Home initialization for a single NES core, plus the old Game Boy default controller.
- Removed DS microphone/DeSmuME Home warnings and unused microphone permission.
- Hardened game metadata identification to ignore non-NES matches in the inherited database.
- Added CI SQLite trimming: 104,073 original records reduced to 29,246 NES records; database size 12,775,424 to 3,706,880 bytes.
- Made CI inspect and reject any non-NES packaged Libretro core.

**Not finished:** On-device verification, unused metadata/source pruning, original OpenNES UI, custom controller skins and RetroAchievements.

## 0.1.0 foundation (M0)

- Established OpenNES's app label, version, unique Android package ID, and open-source roadmap.
- Added GitHub Actions debug APK builds with independent Kotlin lint and an installable APK artifact.
- Added README, build/contribution guides, and NES-only audit.
- Removed the inherited Lemuroid publisher and corrected baseline Kotlin formatting.
