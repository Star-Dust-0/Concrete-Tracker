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

PKG = "com.stardust.mixtracker"
ACTIVITY = f"{PKG}/com.stardust.mixtracker.MainActivity"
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
        if ((node.get("text") or "").strip() == label
                or (node.get("content-desc") or "").strip() == label):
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


def record_action(name, point, delay=3.6, limit=8):
    """Record a sheet open/close: the target coordinates are resolved BEFORE recording starts, so
    the uiautomator dump (about a second) does not eat the animation."""
    os.makedirs(OUT, exist_ok=True)
    remote = f"/sdcard/{name}.mp4"
    rec = subprocess.Popen(
        ["adb", "shell", "screenrecord", "--time-limit", str(limit), "--size", "540x1200",
         "--bit-rate", "4000000", remote],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    time.sleep(delay)
    if point:
        adb("shell", "input", "tap", str(point[0]), str(point[1]))
    rec.wait(timeout=30)
    time.sleep(0.4)
    local = f"{OUT}/{name}.mp4"
    with open(local, "wb") as handle:
        subprocess.run(["adb", "exec-out", "cat", remote], stdout=handle, check=False)
    adb("shell", "rm", "-f", remote)
    print("video", local, os.path.getsize(local), flush=True)


def center(bounds):
    return None if not bounds else ((bounds[0] + bounds[2]) // 2, (bounds[1] + bounds[3]) // 2)


def reset_app():
    """Force-stop and relaunch, so the rest of the capture works even if the sheet got stuck."""
    adb("shell", "am", "force-stop", PKG)
    time.sleep(1.0)
    launch()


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
    fab = center(node_bounds(dump(), "fab_add_batch"))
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

        cancel = center(node_bounds(dump(), "btn_cancel"))
        print(f"[{theme}] fab={fab} cancel={cancel}", flush=True)

        # close with Cancel (this is the user path) and verify
        tap("btn_cancel", wait=1.8)
        closed = node_bounds(dump(), "btn_cancel") is None
        print(f"[{theme}] Cancel closes the sheet: {closed}", flush=True)

        # record the open animation from the (now closed) main screen
        record_action(f"sheet_open_{theme}", fab)
        opened_again = node_bounds(dump(), "btn_save") is not None
        print(f"[{theme}] sheet reopened for the close recording: {opened_again}", flush=True)

        if opened_again:
            record_action(f"sheet_close_{theme}", center(node_bounds(dump(), "btn_cancel")))
            print(f"[{theme}] sheet closed after the close recording: "
                  f"{node_bounds(dump(), 'btn_cancel') is None}", flush=True)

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

def set_anim_scale(scale):
    """Slow the system animations down (10 = ten times slower) so the sheet motion can be
    measured frame by frame, then put the emulator back the way it was."""
    for key in ("animator_duration_scale", "transition_animation_scale", "window_animation_scale"):
        adb("shell", "settings", "put", "global", key, str(scale))
    time.sleep(0.5)


def slowmo():
    """One extra pass with 10x slower animations: the open/close motion gets enough frames to be
    measured and compared with the reference recording."""
    set_anim_scale(10)
    set_night("yes")
    reset_app()
    fab = center(node_bounds(dump(), "fab_add_batch"))
    record_action("slow_open_dark", fab, delay=4.0, limit=12)
    print(f"[slowmo] sheet open: {node_bounds(dump(), 'btn_save') is not None}", flush=True)
    if node_bounds(dump(), "btn_save") is not None:
        cancel = center(node_bounds(dump(), "btn_cancel"))
        record_action("slow_close_dark", cancel, delay=4.0, limit=12)
        print(f"[slowmo] sheet closed: {node_bounds(dump(), 'btn_cancel') is None}", flush=True)
    set_anim_scale(1)
    print("== slow motion done", flush=True)


def node_attr(res_id, attr):
    xml = dump()
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return None
    for node in root.iter("node"):
        if node.get("resource-id", "").endswith(":id/" + res_id):
            return node.get(attr)
    return None


def node_text(res_id):
    return node_attr(res_id, "text")


def set_locale(tag):
    """Switch the emulator locale (the framework has to restart) so the Arabic RTL pass is real
    rather than a text swap."""
    adb("root")
    time.sleep(1.5)
    adb("shell", "setprop", "persist.sys.locale", tag)
    adb("shell", "setprop", "ctl.restart", "zygote")
    time.sleep(25)
    adb("shell", "wm", "dismiss-keyguard")
    time.sleep(1.0)


def check_pinned_header(theme):
    """The drag handle, the title and the Cancel/Save bar must not move when the form scrolls."""
    launch()
    if not tap("fab_add_batch", wait=3.0):
        return
    if node_bounds(dump(), "btn_save") is None:
        print("[pinned] sheet did not open", flush=True)
        return
    before_title = node_bounds(dump(), "tv_sheet_title")
    before_save = node_bounds(dump(), "btn_save")
    adb("shell", "input", "swipe", "540", "1900", "540", "900", "400")
    time.sleep(1.2)
    shot(f"sheet_{theme}_scrolled")
    after_title = node_bounds(dump(), "tv_sheet_title")
    after_save = node_bounds(dump(), "btn_save")
    print(f"[pinned] title {before_title} -> {after_title}", flush=True)
    print(f"[pinned] save  {before_save} -> {after_save}", flush=True)
    print(f"[pinned] PASS={before_title == after_title and before_save == after_save}", flush=True)
    tap("btn_cancel", wait=1.5)


def check_search_and_tabs(theme):
    """Search mode has to end when the calculator tab is selected, and the FAB has to come back."""
    launch()
    if not tap("menu_search", wait=1.5):
        print("[search] search action not found", flush=True)
        return
    shot(f"search_{theme}")
    if not tap_text("Date calculator", wait=2.0):
        print("[search] calculator tab not reachable from search mode", flush=True)
        return
    shot(f"calculator_{theme}_from_search")
    print(f"[search] search action hidden on calculator: "
          f"{node_bounds(dump(), 'menu_search') is None}", flush=True)
    tap_text("Samples", wait=1.5)
    print(f"[search] fab visible on samples: "
          f"{node_bounds(dump(), 'fab_add_batch') is not None}", flush=True)


def check_rotation(theme):
    """Rotating with the sheet open must keep the chosen date and still save."""
    launch()
    if not tap("fab_add_batch", wait=3.0):
        return
    if node_bounds(dump(), "btn_pick_date") is None:
        print("[rotate] sheet did not open", flush=True)
        return
    tap("btn_quick_today", wait=1.2)
    before = node_text("btn_pick_date")
    adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
    adb("shell", "settings", "put", "system", "user_rotation", "1")
    time.sleep(3.0)
    shot(f"sheet_{theme}_rotated")
    after = node_text("btn_pick_date")
    print(f"[rotate] date before={before!r} after={after!r} "
          f"preserved={bool(before) and before == after}", flush=True)
    adb("shell", "settings", "put", "system", "user_rotation", "0")
    time.sleep(2.5)
    if node_bounds(dump(), "btn_save") is not None:
        tap("btn_save", wait=2.5)
        print(f"[rotate] saved and closed: {node_bounds(dump(), 'btn_save') is None}", flush=True)
    else:
        print("[rotate] sheet gone after rotation", flush=True)


def capture_rtl():
    """Arabic RTL pass: the sheet layout has to mirror, not just translate."""
    set_locale("ar-EG")
    set_night("yes")
    launch()
    shot("main_ar")
    if tap("fab_add_batch", wait=3.0) and node_bounds(dump(), "btn_save") is not None:
        shot("sheet_ar")
        tap("btn_quick_today", wait=1.2)
        shot("sheet_ar_today")
        tap("btn_cancel", wait=1.8)
        print(f"[rtl] sheet closed: {node_bounds(dump(), 'btn_cancel') is None}", flush=True)
    else:
        print("[rtl] sheet did not open", flush=True)
    set_locale("en-US")
    set_night("no")


def main():
    print("== shots: dark", flush=True)
    set_night("yes")
    capture("dark")
    print("== shots: light", flush=True)
    set_night("no")
    capture("light")
    for name, check in (("pinned", check_pinned_header),
                        ("search", check_search_and_tabs),
                        ("rotate", check_rotation)):
        try:
            check("light")
        except Exception as exc:  # a check must never take the build down
            print(f"check {name} failed: {exc}", flush=True)
    print("== shots: arabic", flush=True)
    capture_rtl()
    print("== shots done", flush=True)
    slowmo()


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:  # never fail the build because of the screenshot pass
        print("shots failed:", exc, file=sys.stderr, flush=True)
