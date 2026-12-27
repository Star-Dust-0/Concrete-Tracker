#!/usr/bin/env python3
"""Capture One UI screenshots of the release APK on a running emulator.

Used by .github/workflows/emulator-smoke.yml. Everything lands in out/shots/, which the
workflow commits to the ci/diagnostics branch so the shots can be reviewed from the repo.
"""
import os
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.aistudio.concretecalc.vwxyz"
ACTIVITY = f"{PKG}/com.example.MainActivity"
OUT = "out/shots"


def adb(*args, **kwargs):
    return subprocess.run(["adb", *args], capture_output=True, text=True, **kwargs)


def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml").stdout


def node_bounds(xml, res_id):
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return None
    for node in root.iter("node"):
        rid = node.get("resource-id", "")
        if rid.endswith(":id/" + res_id):
            raw = node.get("bounds", "")
            nums = [int(v) for v in raw.replace("[", ",").replace("]", ",").split(",") if v.strip()]
            if len(nums) == 4:
                return nums
    return None


def tap(res_id, fx=0.5, fy=0.5, wait=1.0):
    bounds = node_bounds(dump(), res_id)
    if not bounds:
        print(f"!! {res_id} not found on screen", flush=True)
        return False
    x = int(bounds[0] + (bounds[2] - bounds[0]) * fx)
    y = int(bounds[1] + (bounds[3] - bounds[1]) * fy)
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(wait)
    return True


def text_bounds(xml, label):
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return None
    for node in root.iter("node"):
        if (node.get("text") or "").strip() == label:
            raw = node.get("bounds", "")
            nums = [int(v) for v in raw.replace("[", ",").replace("]", ",").split(",") if v.strip()]
            if len(nums) == 4:
                return nums
    return None


def tap_text(label, wait=1.5):
    bounds = text_bounds(dump(), label)
    if not bounds:
        print(f"!! text not found: {label}", flush=True)
        return False
    x = int((bounds[0] + bounds[2]) / 2)
    y = int((bounds[1] + bounds[3]) / 2)
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(wait)
    return True


def shot(name):
    os.makedirs(OUT, exist_ok=True)
    path = f"{OUT}/{name}.png"
    with open(path, "wb") as handle:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=handle, check=False)
    print("shot", path, os.path.getsize(path), flush=True)


def record_open(name, res_id):
    """Record the sheet opening so the enter animation can be inspected frame by frame."""
    os.makedirs(OUT, exist_ok=True)
    remote = f"/sdcard/{name}.mp4"
    rec = subprocess.Popen(
        ["adb", "shell", "screenrecord", "--time-limit", "3", "--bit-rate", "4000000", remote],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    time.sleep(0.8)
    tap(res_id, wait=0.2)
    rec.wait(timeout=30)
    time.sleep(0.5)
    local = f"{OUT}/{name}.mp4"
    with open(local, "wb") as handle:
        subprocess.run(["adb", "exec-out", "cat", remote], stdout=handle, check=False)
    adb("shell", "rm", "-f", remote)
    print("video", local, os.path.getsize(local), flush=True)


def launch():
    adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    time.sleep(2.5)


def close_sheet():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.2)


def set_night(mode):
    adb("shell", "cmd", "uimode", "night", mode)
    time.sleep(3)


def capture(theme):
    launch()
    shot(f"main_{theme}")

    # Add / edit sheet
    opened = tap("fab_add_batch", wait=3.0)
    if opened and not node_bounds(dump(), "btn_save"):
        print("sheet did not open, tapping again", flush=True)
        opened = tap("fab_add_batch", wait=3.5)
    if opened and node_bounds(dump(), "btn_save"):
        shot(f"sheet_{theme}")
        tap("btn_quick_yesterday", wait=1.2)
        shot(f"sheet_{theme}_yesterday")
        tap("btn_quick_today", wait=1.2)
        shot(f"sheet_{theme}_today")
        close_sheet()
        record_open(f"sheet_open_{theme}", "fab_add_batch")
        close_sheet()
    else:
        print("!! sheet never opened", flush=True)

    # Date calculator tab
    if tap_text("Date calculator"):
        shot(f"calculator_{theme}")
        tap("chip_7", wait=0.8)
        shot(f"calculator_{theme}_preset7")
        tap_text("Days In Between", wait=1.2)
        shot(f"calculator_{theme}_between")
        tap_text("Samples", wait=1.0)

    # About screen, which shows the app icon
    if tap_text("More options", wait=1.0):
        if tap_text("About app", wait=2.0):
            shot(f"about_{theme}")
            adb("shell", "input", "keyevent", "4")
            time.sleep(1.2)

    # Launcher icon as the system draws it: home screen, then the app drawer
    adb("shell", "input", "keyevent", "3")
    time.sleep(2.0)
    shot(f"launcher_{theme}")
    adb("shell", "input", "swipe", "540", "2000", "540", "500", "300")
    time.sleep(2.0)
    shot(f"appdrawer_{theme}")

    adb("shell", "am", "start", "-a", "android.settings.APPLICATION_DETAILS_SETTINGS",
        "-d", f"package:{PKG}")
    time.sleep(2.0)
    shot(f"appinfo_{theme}")


def main():
    print("== shots: dark", flush=True)
    set_night("yes")
    capture("dark")
    print("== shots: light", flush=True)
    set_night("no")
    capture("light")
    print("== shots done", flush=True)


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:  # never fail the build because of the screenshot pass
        print("shots failed:", exc, file=sys.stderr, flush=True)
