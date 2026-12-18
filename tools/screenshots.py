#!/usr/bin/env python3
"""Takes the app screenshots shown on the website.

Build and start first:

    ./gradlew assembleDebug
    two emulators with a network connection, started on ports 5580 and 5582

    python3 tools/screenshots.py

WARNING: this ERASES the app's data on both emulators. It refuses anything but emulators. The
emulators must use English. Two people are played: Alice, whose screen is shown, and Bob.
"""
import base64
import hashlib
import os
import re
import struct
import subprocess
import sys
import time
import xml.etree.ElementTree as ElementTree
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
OUT = ROOT / "website/screenshots"
ADB = os.path.join(os.environ.get("ANDROID_HOME", os.path.expanduser("~/Library/Android/sdk")), "platform-tools/adb")
APP = "com.onionmessenger.app"
FINGERPRINT = r"([0-9a-f]{4} ){15}[0-9a-f]{4}"


class Device:
    def __init__(self, port):
        self.name = f"emulator-{port}"

    def adb(self, *args):
        return subprocess.run([ADB, "-s", self.name, *args], capture_output=True, check=False).stdout

    def sh(self, command):
        return self.adb("shell", command).decode(errors="replace")

    def nodes(self):
        for _ in range(5):
            self.sh("uiautomator dump /data/local/tmp/ui.xml")
            try:
                root = ElementTree.fromstring(self.sh("cat /data/local/tmp/ui.xml"))
            except ElementTree.ParseError:
                time.sleep(1)
                continue
            return [
                (n.get("text") or n.get("content-desc") or "", n.get("class"), [int(v) for v in re.findall(r"\d+", n.get("bounds"))])
                for n in root.iter("node")
            ]
        return []

    def texts(self):
        return [text for text, _, _ in self.nodes() if text]

    def wait(self, text, seconds=120):
        end = time.time() + seconds
        while time.time() < end:
            if any(text in t for t in self.texts()):
                return
            time.sleep(1)
        sys.exit(f"{self.name}: no '{text}' in {self.texts()}")

    def tap_box(self, box):
        self.sh(f"input tap {(box[0] + box[2]) // 2} {(box[1] + box[3]) // 2}")
        time.sleep(1.2)

    def tap(self, label, last=False):
        self.wait(label, 20)
        boxes = [box for text, _, box in self.nodes() if text == label]
        if not boxes:
            sys.exit(f"{self.name}: cannot tap '{label}' in {self.texts()}")
        self.tap_box(boxes[-1 if last else 0])

    def back(self):
        self.sh("input keyevent 4")
        time.sleep(1)

    def scroll_down(self):
        self.sh("input swipe 500 1700 500 700")
        time.sleep(1)

    def type(self, text, field=0):
        fields = []
        for _ in range(30):
            fields = [box for _, kind, box in self.nodes() if kind.endswith("EditText")]
            if fields:
                break
            time.sleep(1)
        self.tap_box(fields[field])
        # Long texts lose characters when sent at once.
        for i in range(0, len(text), 12):
            self.sh("input text '" + text[i : i + 12].replace(" ", "%s") + "'")
            time.sleep(0.3)
        time.sleep(1)
        if "mInputShown=true" in self.sh("dumpsys input_method"):
            self.back()

    def shot(self, name):
        time.sleep(1.5)
        path = OUT / f"{name}.png"
        path.write_bytes(self.adb("exec-out", "screencap", "-p"))
        subprocess.run(["sips", "-Z", "1200", str(path)], capture_output=True, check=True)
        print("saved", path.relative_to(ROOT))

    def tab(self, name):
        while "Chats" not in self.texts():
            self.back()
        self.tap(name, last=True)


def encode(name, fingerprint, address=None):
    """The same format as ContactCode.kt."""
    body = bytes([1, len(name)]) + name.encode()
    body += b"\x00" if address is None else b"\x01" + struct.pack(">H", len(address)) + address.encode()
    body += fingerprint
    return "onionmsg:" + base64.urlsafe_b64encode(body + hashlib.sha256(body).digest()[:4]).decode().rstrip("=")


def code_of(device, name):
    device.tab("My code")
    time.sleep(2)
    texts = device.texts()
    device.scroll_down()
    texts += device.texts()
    address = next(t for t in texts if t.endswith(".onion"))
    fingerprint = next(t for t in texts if re.fullmatch(FINGERPRINT, t))
    device.tab("Chats")
    return encode(name, bytes.fromhex(fingerprint.replace(" ", "")), "tor:" + address)


def add(device, code, note=None):
    device.tab("Chats")
    device.tap("Add contact")
    device.type(code)
    if note:
        device.type(note, field=1)
    device.scroll_down()
    device.tap("Add contact")
    device.wait(note or "Say hello to")


def say(sender, receiver, text):
    sender.type(text)
    sender.tap("Send")
    receiver.wait(text, 240)


def choose_file(device, name):
    """Picks a file from Downloads, up to the question whether to send it."""
    device.tap("Add a file or picture")
    device.tap("Send a file")
    device.wait("Show roots", 30)
    if name not in device.texts():
        device.tap("Show roots")
        device.tap("Downloads", last=True)
    device.tap(name)
    device.wait("Send this file?", 30)


def start(device):
    """Debug builds started this way allow screenshots, which the app blocks by default."""
    device.sh(f"am start -W -n {APP}/.MainActivity --ez screenshots true")


def scroll_to(device, text):
    for _ in range(8):
        if text in device.texts():
            return
        device.scroll_down()
    sys.exit(f"{device.name}: no '{text}' in {device.texts()}")


def prepare(device, name):
    device.adb("install", "-r", "-g", str(APK))
    device.sh(f"pm clear {APP}")
    device.adb("install", "-r", "-g", str(APK))
    device.sh("cmd uimode night no")
    for command in ("enter", "clock -e hhmm 1000", "notifications -e visible false",
                    "battery -e level 100 -e plugged false", "network -e wifi show -e level 4 -e fully true"):
        device.sh("settings put global sysui_demo_allowed 1")
        device.sh(f"am broadcast -a com.android.systemui.demo -e command {command}")
    start(device)
    device.wait("Create profile")
    if name == "Alice":
        device.shot("welcome")
    device.type(name)
    device.tap("Create profile")
    device.wait("Continue")
    if name == "Alice":
        device.shot("background")
    device.tap("Continue")


def main():
    OUT.mkdir(exist_ok=True)
    alice, bob = Device(5580), Device(5582)
    prepare(alice, "Alice")
    prepare(bob, "Bob")
    for device in (alice, bob):
        device.wait("Tor")
        while any("Connecting" in t for t in device.texts()):
            time.sleep(2)

    # A picture for Alice, chosen the way a user would.
    for device in (alice, bob):
        device.adb("push", str(ROOT / "branding/logo.png"), "/sdcard/Pictures/logo.png")
        device.sh("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/logo.png")
    alice.tab("Settings")
    alice.tap("Alice")
    alice.tap("Choose picture")
    time.sleep(4)
    alice.tap_box(next(box for text, _, box in alice.nodes() if text.startswith("Photo taken")))
    alice.tap("Done")
    alice.wait("Remove")
    alice.shot("profile")
    alice.tap("Backup")
    alice.shot("backup")

    codes = code_of(alice, "Alice"), code_of(bob, "Bob")
    for name in ("Dario", "Carla"):
        add(alice, encode(name, hashlib.sha256(name.encode()).digest()))
    alice.tab("Chats")
    alice.tap("Add contact")
    alice.type(codes[1])
    alice.shot("add-contact")
    alice.tab("Chats")

    # Bob asks to be added.
    add(bob, codes[0], "Hi, it is Bob from the climbing club")
    alice.wait("Contact requests", 300)
    alice.shot("chats-request")
    alice.tap("Contact requests")
    alice.shot("requests")
    alice.tap("Accept")
    alice.wait("climbing club", 240)
    bob.wait("Delivered", 240)
    alice.tap("Contact details")
    alice.tap("Verify contact")
    alice.shot("verify")
    alice.tap("Mark as verified")
    alice.wait("Remove verification")
    alice.tab("Chats")
    alice.tap("Bob")
    say(alice, bob, "Hi Bob, are you at the station?")
    say(bob, alice, "Yes, platform 4")
    say(alice, bob, "Great, see you there")
    alice.wait("Delivered")
    alice.adb("push", str(ROOT / "branding/logo.png"), "/sdcard/Download/platform.png")
    bob.sh("head -c 184000 /dev/zero > /sdcard/Download/ticket.pdf")
    choose_file(bob, "ticket.pdf")
    bob.tap("Send")
    alice.wait("ticket.pdf", 240)
    bob.adb("push", str(ROOT / "branding/logo.png"), "/sdcard/Download/mascot.png")
    choose_file(bob, "mascot.png")
    bob.tap("Send")
    alice.wait("mascot.webp", 240)
    choose_file(alice, "platform.png")
    alice.shot("send-file")
    alice.tap("Cover faces")
    alice.wait("Drag over")
    alice.sh("input swipe 330 560 760 1000 600")
    alice.shot("cover")
    alice.tap("Cancel")
    alice.tap("ticket.pdf")
    alice.shot("open-file")
    alice.back()
    time.sleep(3)
    alice.tap("Voice message")
    alice.wait("Record", 30)
    alice.tap("Woman")
    alice.shot("voice")
    alice.tap("Cancel")
    alice.shot("chat")
    alice.tap("Emoji")
    alice.shot("emoji")
    alice.back()
    alice.tap("Contact details")
    alice.shot("contact")
    scroll_to(alice, "1 day")
    alice.tap("1 day")
    alice.shot("disappearing")
    alice.tab("Chats")
    bob.type("I have your ticket")
    bob.tap("Send")
    alice.wait("your ticket")
    alice.shot("chats")
    alice.sh("cmd uimode night yes")
    alice.shot("chats-dark")
    alice.sh("cmd uimode night no")
    alice.tab("My code")
    alice.shot("my-code")
    alice.tab("Settings")
    alice.tap("Contact requests")
    alice.tap("New invitation")
    alice.wait("Valid until")
    alice.shot("invitation")
    alice.tab("Settings")
    alice.shot("settings")
    alice.tap("Connections")
    alice.shot("connections")
    alice.tab("Settings")
    scroll_to(alice, "Share the app")
    alice.tap("Share the app")
    alice.shot("share-app")
    alice.tab("Settings")
    scroll_to(alice, "New versions")
    alice.tap("New versions")
    alice.shot("updates")
    for entry, name in (("Data and downloads", "data"), ("Connection check", "check"), ("Safety guide", "guide")):
        alice.tab("Settings")
        scroll_to(alice, entry)
        alice.tap(entry)
        time.sleep(3)
        alice.shot(name)

    # If the phone is taken.
    password = "screenshots"
    alice.tab("Settings")
    scroll_to(alice, "Lock and privacy")
    alice.tap("Lock and privacy")
    alice.tap("Set a password")
    alice.type(password, field=0)
    alice.type(password, field=1)
    alice.tap("Save")
    alice.wait("Change password")
    alice.shot("privacy")
    scroll_to(alice, "Calculator")
    alice.tap("Calculator")
    alice.shot("disguise")
    while "Lock now" not in alice.texts():
        alice.sh("input swipe 500 700 500 1700")
        time.sleep(1)
    alice.tap("Lock now", last=True)
    time.sleep(5)
    # Started again the same way, so that screenshots stay allowed on the lock screen.
    alice.sh(f"am force-stop {APP}")
    start(alice)
    # Disguised, the app opens as a working calculator. Holding "=" asks for a password with letters.
    alice.wait("÷")
    for key in ("1", "2", "×", "7", "="):
        alice.tap(key, last=True)
    alice.shot("calculator")
    equals = [box for text, _, box in alice.nodes() if text == "="][-1]
    x, y = (equals[0] + equals[2]) // 2, (equals[1] + equals[3]) // 2
    alice.sh(f"input swipe {x} {y} {x} {y} 1200")
    alice.wait("Enter your password")
    alice.shot("lock")
    alice.type(password)
    alice.tap("Unlock")
    alice.wait("Chats", 60)
    alice.tab("Settings")
    scroll_to(alice, "Lock and privacy")
    alice.tap("Lock and privacy")
    scroll_to(alice, "Onion Messenger")
    alice.tap("Onion Messenger")

    alice.tab("Chats")
    alice.sh(f"cmd locale set-app-locales {APP} --locales ar")
    alice.shot("chats-arabic")
    alice.sh(f"cmd locale set-app-locales {APP} --locales en")


if __name__ == "__main__":
    main()
