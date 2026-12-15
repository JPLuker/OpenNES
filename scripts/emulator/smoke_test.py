#!/usr/bin/env python3
"""Drive the OpenNES debug APK on an Android emulator and record what happens.

Runs in GitHub Actions (see .github/workflows/emulator-smoke.yml). It installs
nothing itself: the workflow installs the APK and pushes two homebrew ROMs to
/sdcard/Download/OpenNESDemo before calling this script.

Every screen it sees is saved to out/ as a PNG and a text dump, so a failed
run can be read without rerunning it. The script exits non-zero only for hard
failures: an app crash, an ANR, or the game error screen. Steps it cannot
reach (a label that changed, a dialog it doesn't know) are recorded as
"skipped" with the screen it was looking at.

This is an emulator check. It is not device acceptance.
"""

import json
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.jpluker.opennes.debug"
# Store mode: only LAN Master (CC0) is on the device, the status bar shows a
# clean demo clock, and only the screens a Play listing needs are visited.
STORE = os.environ.get("STORE_SHOTS") == "1"
OUT = Path(sys.argv[1] if len(sys.argv) > 1 else "out")
OUT.mkdir(parents=True, exist_ok=True)

ERROR_WORDS = (
    "Game error code",
    "Return to library",
    "could not start this game",
    "could not finish the game session",
    "could not be opened",
    "emulator core could not load",
    "could not initialize graphics",
    "keeps stopping",
    "has stopped",
    "isn't responding",
)

results: list[dict] = []
counter = 0


def adb(*args, check=True, capture=False, timeout=60):
    return subprocess.run(
        ["adb", *args],
        check=check,
        stdout=subprocess.PIPE if capture else subprocess.DEVNULL,
        stderr=subprocess.PIPE if capture else subprocess.DEVNULL,
        timeout=timeout,
    )


def record(name, status, detail=""):
    results.append({"check": name, "status": status, "detail": detail})
    print(f"[{status}] {name} {detail}".rstrip(), flush=True)


def shot(name):
    path = OUT / f"{name}.png"
    with open(path, "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f, check=True, timeout=30)
    return path


def dump(label=""):
    global counter
    counter += 1
    for _ in range(3):
        try:
            adb("shell", "uiautomator", "dump", "/sdcard/screen.xml", timeout=30)
            xml = adb("exec-out", "cat", "/sdcard/screen.xml", capture=True).stdout
            root = ET.fromstring(xml)
            break
        except (subprocess.SubprocessError, ET.ParseError):
            time.sleep(1.5)
    else:
        root = ET.fromstring("<hierarchy/>")
    words = [v for node in root.iter("node") if (v := node.get("text") or node.get("content-desc"))]
    (OUT / f"screen-{counter:02}-{label}.txt").write_text("\n".join(words))
    print(f"  screen {counter:02} {label}: " + " | ".join(w.replace("\n", " ")[:60] for w in words[:30]), flush=True)
    return root, words


def bounds(el):
    a, b, c, d = map(int, re.findall(r"\d+", el.get("bounds", "[0,0][0,0]")))
    return a, b, c, d


def find(root, *options, contains=False):
    for option in options:
        want = option.casefold()
        for el in root.iter("node"):
            values = [el.get("text", "").casefold(), el.get("content-desc", "").casefold()]
            hit = any(want in v for v in values) if contains else want in values
            if not hit:
                continue
            a, b, c, d = bounds(el)
            if c > a and d > b:
                return el
    return None


def tap_el(el, pause=1.4):
    a, b, c, d = bounds(el)
    adb("shell", "input", "tap", str((a + c) // 2), str((b + d) // 2))
    time.sleep(pause)


def tap(root, *options, contains=False, pause=1.4):
    el = find(root, *options, contains=contains)
    if el is None:
        return False
    tap_el(el, pause)
    return True


def go(*options, label="", contains=False):
    root, _ = dump(label)
    return tap(root, *options, contains=contains)


def wait_for(options, timeout=40, label="wait"):
    end = time.time() + timeout
    while time.time() < end:
        root, words = dump(label)
        joined = "\n".join(words).casefold()
        if any(o.casefold() in joined for o in options):
            return root, words
        time.sleep(2)
    return None, []


def has_error(words):
    joined = "\n".join(words).casefold()
    return next((w for w in ERROR_WORDS if w.casefold() in joined), None)


def key(code, pause=1.3):
    adb("shell", "input", "keyevent", code)
    time.sleep(pause)


def screen_size():
    out = adb("shell", "wm", "size", capture=True).stdout.decode()
    m = re.findall(r"(\d+)x(\d+)", out)[-1]
    return int(m[0]), int(m[1])


def game_pid():
    out = adb("shell", "pidof", f"{PACKAGE}:game", check=False, capture=True).stdout.decode().strip()
    if out:
        return out
    out = adb("shell", "ps", "-A", "-o", "NAME", check=False, capture=True).stdout.decode()
    return next((line for line in out.splitlines() if line.startswith(PACKAGE)), "")


def image_stats(path, box=None):
    from PIL import Image, ImageStat

    im = Image.open(path).convert("L")
    if box:
        im = im.crop(box)
    stat = ImageStat.Stat(im)
    return stat.mean[0], stat.stddev[0], im


def frames_differ(a, b, box):
    from PIL import ImageChops

    _, _, ia = image_stats(a, box)
    _, _, ib = image_stats(b, box)
    diff = ImageChops.difference(ia, ib).getbbox()
    return diff is not None


# ---------------------------------------------------------------- onboarding

def onboarding():
    root, words = wait_for(["Get started", "Your Library", "LAN Master", "Choose NES folder"], 60, "start")
    shot("01-opening")
    if root is None:
        record("app opens", "fail", "no known first screen within 60 s")
        return False
    record("app opens", "pass")

    picked_folder = False
    casual_picked = False
    for step in range(16):
        root, words = dump(f"onboarding-{step}")
        text = "\n".join(words)
        if "LAN Master" in text or "Tobu" in text:
            break
        if not picked_folder and find(root, "Choose NES folder", "Choose folder", "Choose your games folder", contains=True) is not None:
            shot(f"02-setup-step-{step}")
            tap(root, "Choose NES folder", "Choose folder", "Choose your games folder", contains=True)
            picked_folder = pick_folder()
            continue
        # Prefer Casual (once) and skip optional sign-ins.
        if not casual_picked and tap(root, "Casual", contains=False):
            casual_picked = True
            continue
        shot(f"02-setup-step-{step}")
        if not tap(root, "Get started", "Next", "Skip for now", "Skip", "Start playing", "Done", "Continue", "Finish"):
            if tap(root, "Get started", "Next", "Skip", "Start playing", contains=True):
                continue
            # Nothing to press: maybe still scanning.
            time.sleep(3)
    root, words = wait_for(["LAN Master", "Tobu"], 90, "library")
    if root is None:
        record("folder picked and games found", "fail",
               "library never listed the test ROMs" + ("" if picked_folder else " (folder picker never reached)"))
        shot("03-library-missing")
        return False
    adb("shell", "pm", "grant", PACKAGE, "android.permission.POST_NOTIFICATIONS", check=False)
    time.sleep(4)  # covers / letter tiles settle
    record("folder picked and games found", "pass")
    shot("03-library")
    return True


def pick_folder():
    time.sleep(3)
    shot("02-picker")
    root, _ = dump("picker")
    if not tap(root, "OpenNESDemo"):
        tap(root, "Show roots", "Show navigation drawer", "Open navigation drawer")
        go("Downloads", "Download", label="picker-roots")
        time.sleep(2)
        if not go("OpenNESDemo", label="picker-download"):
            record("folder picker", "fail", "OpenNESDemo not visible")
            return False
    time.sleep(2)
    if not go("Use this folder", "USE THIS FOLDER", label="picker-use"):
        record("folder picker", "fail", "no Use this folder button")
        return False
    time.sleep(1.5)
    go("Allow", "ALLOW", label="picker-allow")
    record("folder picker", "pass")
    time.sleep(6)
    return True


# ---------------------------------------------------------------- gameplay

def dismiss_game_intro(name):
    """Handle the first-launch controller guide and system tips."""
    for _ in range(6):
        root, words = dump(f"{name}-intro")
        if has_error(words):
            return root, words
        if "Make your controller yours" in words or any("controller yours" in w for w in words):
            shot(f"{name}-controller-guide")
            if not tap(root, "Play with this layout", "Save controller & continue", "Continue", "Done"):
                w, h = screen_size()
                adb("shell", "input", "swipe", str(w // 2), str(int(h * .8)), str(w // 2), str(int(h * .3)), "400")
                time.sleep(1)
                go("Play with this layout", "Save controller & continue", "Continue", "Done", label=f"{name}-guide2")
            continue
        if tap(root, "Got it", "GOT IT", "OK"):
            continue
        return root, words
    return dump(f"{name}-after-intro")


def game_box(root):
    """The emulator surface, or the top half of the screen."""
    for el in root.iter("node"):
        cls = el.get("class", "")
        if "SurfaceView" in cls or "GLSurfaceView" in cls or "TextureView" in cls:
            a, b, c, d = bounds(el)
            if (c - a) > 200 and (d - b) > 150:
                return a, b, c, d
    w, h = screen_size()
    return 0, int(h * .12), w, int(h * .45)


def press_around(box):
    """Tap where A/B and Start usually sit, to move past a title screen."""
    w, h = screen_size()
    taps = [(int(w * .80), int(h * .80)), (int(w * .62), int(h * .86)), (int(w * .56), int(h * .94)),
            (int(w * .44), int(h * .94)), (int(w * .80), int(h * .80))]
    for x, y in taps:
        adb("shell", "input", "touchscreen", "swipe", str(x), str(y), str(x), str(y), "140")
        time.sleep(0.9)


def in_pause_menu(root):
    return find(root, "Quit", "Game menu", "PAUSED", "Restart") is not None


def open_pause_menu(name):
    """The on-screen MENU button pauses. Back leaves the game (by design)."""
    for attempt in range(3):
        root, words = dump(f"{name}-pause-{attempt}")
        if in_pause_menu(root):
            return root, words
        el = find(root, "MENU", "Menu")
        if el is None:
            return None, []
        # MENU opens after a 500 ms hold (a quick tap only flashes it).
        a, b, c, d = bounds(el)
        x, y = (a + c) // 2, (b + d) // 2
        adb("shell", "input", "touchscreen", "swipe", str(x), str(y), str(x), str(y), "1200")
        time.sleep(2.5)
    root, words = dump(f"{name}-pause-last")
    return (root, words) if in_pause_menu(root) else (None, [])


def play_game(name, label, *, screenshot_prefix):
    root, words = dump(f"{label}-library")
    if not tap(root, name, contains=True):
        record(f"{label}: open game", "fail", f"'{name}' not on library screen")
        return False
    time.sleep(1.5)
    root, words = dump(f"{label}-details")
    shot(f"{screenshot_prefix}-details")
    if not tap(root, "Play", "Resume", "Start", "Play game"):
        record(f"{label}: start", "skipped", "no Play button on details")
        return False

    time.sleep(8)
    root, words = dismiss_game_intro(label)
    err = has_error(words)
    if err:
        shot(f"{screenshot_prefix}-ERROR")
        record(f"{label}: game starts (issue #10)", "fail", f"error screen: {err}")
        key("KEYCODE_BACK")
        go("Return to library", label=f"{label}-error-back")
        return False
    pid = game_pid()
    first = shot(f"{screenshot_prefix}-game-1")
    box = game_box(root)
    mean, sd, _ = image_stats(first, box)
    time.sleep(2)
    press_around(box)
    root, words = dump(f"{label}-after-press")
    if in_pause_menu(root):
        tap(root, "Resume", "Continue", "Back to game", pause=2)
    time.sleep(2.5)
    second = shot(f"{screenshot_prefix}-game-2")
    moving = frames_differ(first, second, box)
    if sd < 2 and mean < 8 and not moving:
        record(f"{label}: game starts (issue #10)", "fail", "screen stayed black")
        return False
    record(f"{label}: game starts (issue #10)", "pass",
           f"game process {'running' if pid else 'not found'}, picture {'changes' if moving else 'static'}")
    return True


def pause_menu_checks(label, prefix):
    root, words = open_pause_menu(label)
    if root is None:
        record(f"{label}: pause menu", "fail", "Back did not open the game menu")
        return False
    shot(f"{prefix}-pause-menu")
    record(f"{label}: pause menu", "pass")

    # Save state into slot 1, then load it.
    if tap(root, "Save"):
        root, words = dump(f"{label}-save")
        if tap(root, "State 1", contains=True):
            time.sleep(2)
            root, words = dump(f"{label}-after-save")
            record(f"{label}: save state", "pass" if not has_error(words) else "fail", has_error(words) or "")
        else:
            record(f"{label}: save state", "skipped", "no State 1 slot")
            key("KEYCODE_BACK")
    root, words = open_pause_menu(label) if not find(dump(f"{label}-check")[0], "Load") else dump(f"{label}-menu")
    if root is not None and tap(root, "Load"):
        root, words = dump(f"{label}-load")
        if tap(root, "State 1", contains=True):
            time.sleep(3)
            root, words = dump(f"{label}-after-load")
            err = has_error(words) or ("not compatible" if any("not compatible" in w for w in words) else None)
            record(f"{label}: load state", "fail" if err else "pass", err or "")
        else:
            record(f"{label}: load state", "skipped", "no State 1 slot")
            key("KEYCODE_BACK")
    return True


def quit_game(label):
    root, words = dump(f"{label}-quit-check")
    if find(root, "Your Library") is not None:
        record(f"{label}: quit to library", "pass", "already in the library")
        return True
    if not find(root, "Quit"):
        root, words = open_pause_menu(label)
    if root is None or not tap(root, "Quit"):
        record(f"{label}: quit to library", "fail", "no Quit in game menu")
        return False
    time.sleep(1)
    root, words = dump(f"{label}-quit-confirm")
    tap(root, "Quit", "OK", "Yes")
    root, words = wait_for(["LAN Master", "Tobu"], 25, f"{label}-back-in-library")
    record(f"{label}: quit to library", "pass" if root is not None else "fail")
    return root is not None


def rewind_check(label, prefix):
    time.sleep(8)  # build up rewind history
    root, words = dump(f"{label}-rewind")
    el = find(root, "Hold to rewind", "Rewind", "HOLD TO REWIND", contains=True)
    if el is None:
        record(f"{label}: rewind button (issue #11)", "skipped", "no rewind control in the accessibility tree")
        return
    a, b, c, d = bounds(el)
    x, y = (a + c) // 2, (b + d) // 2
    before = shot(f"{prefix}-before-rewind")
    adb("shell", "input", "touchscreen", "swipe", str(x), str(y), str(x), str(y), "2500")
    time.sleep(1)
    after = shot(f"{prefix}-after-rewind")
    root, words = dump(f"{label}-after-rewind")
    err = has_error(words)
    box = game_box(root)
    record(f"{label}: rewind button (issue #11)", "fail" if err else "pass",
           err or f"picture {'changed' if frames_differ(before, after, box) else 'unchanged'} after a 2.5 s hold")


def landscape_shot(prefix):
    adb("shell", "settings", "put", "system", "accelerometer_rotation", "0", check=False)
    adb("shell", "settings", "put", "system", "user_rotation", "1", check=False)
    time.sleep(4)
    shot(f"{prefix}-landscape")
    root, words = dump("landscape")
    record("landscape gameplay", "fail" if has_error(words) else "pass", has_error(words) or "")
    adb("shell", "settings", "put", "system", "user_rotation", "0", check=False)
    time.sleep(3)


def controller_editor(label, prefix):
    root, words = open_pause_menu(label)
    if root is None or not tap(root, "Edit Controls", "Edit touch controls", "Edit controls"):
        record(f"{label}: controller editor (issue #13)", "skipped", "no Edit Controls entry")
        return
    time.sleep(3)
    root, words = dump(f"{label}-editor")
    path = shot(f"{prefix}-controller-editor")
    err = has_error(words)
    # Drag in the lower right, where A/B sit by default, and see the editor redraw.
    w, h = screen_size()
    adb("shell", "input", "touchscreen", "swipe", str(int(w * .78)), str(int(h * .80)),
        str(int(w * .70)), str(int(h * .72)), "900")
    time.sleep(1.5)
    moved = shot(f"{prefix}-controller-editor-dragged")
    changed = frames_differ(path, moved, (0, int(h * .55), w, h))
    root, words = dump(f"{label}-editor-dragged")
    record(f"{label}: controller editor (issue #13)", "fail" if has_error(words) or err else "pass",
           f"lower half {'redrew' if changed else 'did not change'} after a drag")
    # Leave without keeping the drag.
    if not tap(root, "Cancel", "Discard", "Reset"):
        key("KEYCODE_BACK")
    root, words = dump(f"{label}-editor-exit")
    tap(root, "Discard", "Don't save", "Cancel", "OK")
    time.sleep(1)


def settings_shots():
    root, words = dump("library-for-settings")
    if not tap(root, "Settings", "Open settings", contains=True):
        record("settings screen", "skipped", "no Settings control on library")
        return
    time.sleep(2)
    shot("40-settings")
    root, words = dump("settings")
    record("settings screen", "fail" if has_error(words) else "pass")
    if tap(root, "Controls"):
        time.sleep(1.5)
        shot("41-settings-controls")
        key("KEYCODE_BACK")
    key("KEYCODE_BACK")
    wait_for(["Your Library"], 10, "back-from-settings")


def open_zapper_switch(label):
    """The Zapper switch is in the game's More actions sheet."""
    root, _ = dump(label)
    el = find(root, "Zapper", contains=True)
    if el is not None:
        return el
    if not tap(root, "More actions", contains=True):
        return None
    root, _ = dump(f"{label}-more")
    return find(root, "Zapper", contains=True)


def zapper_check():
    root, words = dump("zapper-library")
    if not tap(root, "Tobu", contains=True):
        record("Zapper switch (issue #12)", "skipped", "Tobu not on library")
        return
    time.sleep(1.5)
    el = open_zapper_switch("zapper-details")
    if el is None:
        record("Zapper switch (issue #12)", "skipped", "no Zapper switch under More actions")
        key("KEYCODE_BACK")
        return
    tap_el(el)
    shot("50-zapper-switch")
    key("KEYCODE_BACK")
    time.sleep(1)
    root, words = dump("zapper-on")
    if not tap(root, "Play", "Resume", "Start"):
        record("Zapper switch (issue #12)", "skipped", "no Play after switch")
        return
    time.sleep(8)
    root, words = dismiss_game_intro("zapper")
    box = game_box(root)
    a, b, c, d = box
    for fx, fy in ((.3, .4), (.6, .5), (.5, .7)):
        x, y = int(a + (c - a) * fx), int(b + (d - b) * fy)
        adb("shell", "input", "tap", str(x), str(y))
        time.sleep(.6)
    shot("51-zapper-game")
    root, words = dump("zapper-game")
    err = has_error(words)
    record("Zapper switch (issue #12)", "fail" if err else "pass",
           err or "game ran with the Zapper on and survived touches (Tobu doesn't read a Zapper)")
    quit_game("zapper")
    root, words = dump("zapper-off")
    if tap(root, "Tobu", contains=True):
        time.sleep(1)
        el = open_zapper_switch("zapper-details-2")
        if el is not None:
            tap_el(el)
        key("KEYCODE_BACK")
        key("KEYCODE_BACK")


def crash_scan():
    log = adb("logcat", "-d", "-v", "threadtime", capture=True, timeout=90).stdout.decode(errors="replace")
    (OUT / "logcat.txt").write_text(log)
    problems = []
    lines = log.splitlines()
    for i, line in enumerate(lines):
        if "FATAL EXCEPTION" in line:
            block = "\n".join(lines[i:i + 3])
            if PACKAGE in block or "opennes" in block.lower():
                problems.append(block)
        if "ANR in " + PACKAGE in line:
            problems.append(line)
        if "Fatal signal" in line and "opennes" in line.lower():
            problems.append(line)
        if ">>> " + PACKAGE in line:  # tombstone header
            problems.append(line)
    if problems:
        record("no crashes or ANRs in logcat", "fail", problems[0][:400])
    else:
        record("no crashes or ANRs in logcat", "pass")


def demo_status_bar():
    adb("shell", "settings", "put", "global", "sysui_demo_allowed", "1", check=False)
    for extra in (
        ["-e", "command", "enter"],
        ["-e", "command", "clock", "-e", "hhmm", "1000"],
        ["-e", "command", "battery", "-e", "level", "100", "-e", "plugged", "false"],
        ["-e", "command", "network", "-e", "wifi", "show", "-e", "level", "4", "-e", "mobile", "hide"],
        ["-e", "command", "notifications", "-e", "visible", "false"],
    ):
        adb("shell", "am", "broadcast", "-a", "com.android.systemui.demo", *extra, check=False)


def main():
    adb("logcat", "-c", check=False)
    adb("shell", "pm", "grant", PACKAGE, "android.permission.POST_NOTIFICATIONS", check=False)
    if STORE:
        demo_status_bar()
    adb("shell", "monkey", "-p", PACKAGE, "-c", "android.intent.category.LAUNCHER", "1", check=False, timeout=90)
    time.sleep(3)
    if not onboarding():
        crash_scan()
        return finish()

    if play_game("LAN Master", "lan", screenshot_prefix="10-lan"):
        rewind_check("lan", "11-lan")
        landscape_shot("12-lan")
        pause_menu_checks("lan", "13-lan")
        controller_editor("lan", "14-lan")
        quit_game("lan")
    if STORE:
        settings_shots()
        crash_scan()
        return finish()
    if play_game("Tobu", "tobu", screenshot_prefix="20-tobu"):
        quit_game("tobu")
    # Relaunch the first game: process restart, autosave resume.
    if play_game("LAN Master", "lan-again", screenshot_prefix="30-lan-relaunch"):
        quit_game("lan-again")
    settings_shots()
    zapper_check()
    crash_scan()
    return finish()


def finish():
    (OUT / "results.json").write_text(json.dumps(results, indent=2))
    lines = ["| Check | Result | Detail |", "| --- | --- | --- |"]
    lines += [f"| {r['check']} | {r['status']} | {r['detail'].replace('|', '/')} |" for r in results]
    (OUT / "summary.md").write_text("\n".join(lines) + "\n")
    print("\n".join(lines))
    return 1 if any(r["status"] == "fail" for r in results) else 0


if __name__ == "__main__":
    sys.exit(main())
