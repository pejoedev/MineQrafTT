#!/usr/bin/env python3
"""Send a package to a MineQrafTT PO Box, acting like a Package Depot.

The PO Box handshake:
  1. publish {"package": <item>, "id": <new uuid>}  to the PO Box's address
  2. a PO Box with room answers {"ack": <id>, "box": <box id>}
  3. answer the first box with {"granted": <id>, "box": <box id>}  -> the items appear in that box

Every send uses a new package id, so you can send the same package as often as you like.

Needs paho-mqtt 2.x (pip install paho-mqtt). The window also needs Tk (on Arch: sudo pacman -S tk).

Window:        python3 send_package.py
Command line:  python3 send_package.py Meow package.json [--host ... --port ... --username ... --password ...]
               cat package.json | python3 send_package.py myworld/Meow -
               python3 send_package.py Meow --json '{"id":"minecraft:shulker_box","count":1}'
"""

import argparse
import json
import os
import sys
import threading
import uuid
from dataclasses import dataclass, asdict

try:
    import paho.mqtt.client as mqtt
except ImportError:
    sys.exit("paho-mqtt is missing: pip install paho-mqtt")

SETTINGS_FILE = os.path.join(os.path.expanduser("~"), ".config", "mineqraftt", "send_package.json")


@dataclass
class Settings:
    host: str = "test.mosquitto.org"
    port: int = 1883
    username: str = ""
    password: str = ""
    tls: bool = False
    topic: str = ""
    sender_name: str = "send_package.py"
    sender_uuid: str = "00000000-0000-0000-0000-000000000000"
    timeout: float = 10


def parse_item(text: str) -> dict:
    """The item to send, from a whole Depot message (its "package" part) or a bare item. Raises ValueError."""
    data = json.loads(text)
    item = data.get("package", data) if isinstance(data, dict) else data
    if not isinstance(item, dict) or "id" not in item:
        raise ValueError('that is not an item: expected something like {"id": "minecraft:shulker_box", ...}')
    return item


def send_package(settings: Settings, item: dict, log=print):
    """Runs the handshake. Returns the id of the PO Box that got the package, or None."""
    package_id = str(uuid.uuid4())
    package_message = json.dumps({
        "package": item,
        "id": package_id,
        "sender": {"name": settings.sender_name, "uuid": settings.sender_uuid},
    }, separators=(",", ":"))

    done = threading.Event()
    result = {"box": None}

    def on_connect(client, userdata, flags, reason_code, properties):
        if reason_code.is_failure:
            log(f"Could not connect: {reason_code}")
            done.set()
            return
        log(f"Connected to {settings.host}:{settings.port}")
        # Subscribe first, so the PO Box's answer can't be missed.
        client.subscribe(settings.topic, qos=1)

    def on_subscribe(client, userdata, mid, reason_codes, properties):
        log(f"Sending package {package_id} to '{settings.topic}'...")
        client.publish(settings.topic, package_message, qos=1)

    def on_message(client, userdata, msg):
        try:
            data = json.loads(msg.payload)
        except ValueError:
            return
        if not isinstance(data, dict) or data.get("ack") != package_id or result["box"]:
            return
        box = data.get("box")
        if not isinstance(box, str):
            return
        # Only the first box that answers gets the package.
        result["box"] = box
        info = client.publish(msg.topic, json.dumps({"granted": package_id, "box": box}, separators=(",", ":")), qos=1)
        info.wait_for_publish(5)
        done.set()

    client = mqtt.Client(mqtt.CallbackAPIVersion.VERSION2, client_id=f"send-package-{package_id[:8]}")
    if settings.username:
        client.username_pw_set(settings.username, settings.password or None)
    if settings.tls:
        client.tls_set()
    client.on_connect = on_connect
    client.on_subscribe = on_subscribe
    client.on_message = on_message

    log(f"Connecting to {settings.host}:{settings.port}...")
    try:
        client.connect(settings.host, settings.port, keepalive=30)
    except (OSError, ValueError) as e:
        log(f"Could not connect to {settings.host}:{settings.port}: {e}")
        return None
    client.loop_start()
    done.wait(settings.timeout)
    client.loop_stop()
    client.disconnect()

    if result["box"]:
        log(f"Delivered to PO Box {result['box']}")
    else:
        log(f"No PO Box answered within {settings.timeout:g}s. Check that the world is not paused (singleplayer pauses "
            "when Minecraft loses focus: press F3+P, or open to LAN), the topic (and topicPrefix), that the box has an "
            "empty mail slot, and for a Sealed note the Sender UUID. The game log says why a box skipped a package.")
    return result["box"]


# ---------------------------------------------------------------- window

def load_settings() -> Settings:
    try:
        with open(SETTINGS_FILE, encoding="utf-8") as f:
            saved = json.load(f)
        known = {k: v for k, v in saved.items() if k in Settings.__dataclass_fields__ and k != "password"}
        return Settings(**known)
    except (OSError, ValueError, TypeError):
        return Settings()


def save_settings(settings: Settings) -> None:
    """Remembers everything except the password."""
    data = asdict(settings)
    data.pop("password")
    try:
        os.makedirs(os.path.dirname(SETTINGS_FILE), exist_ok=True)
        with open(SETTINGS_FILE, "w", encoding="utf-8") as f:
            json.dump(data, f, indent=2)
    except OSError:
        pass


def run_window() -> int:
    try:
        import tkinter as tk
        from tkinter import ttk, filedialog
        from tkinter.scrolledtext import ScrolledText
    except ImportError as e:
        sys.exit(f"The window needs Tk ({e}). On Arch: sudo pacman -S tk. Or use the command line, see --help.")

    settings = load_settings()
    root = tk.Tk()
    root.title("MineQrafTT: send package")
    root.minsize(560, 520)

    form = ttk.Frame(root, padding=10)
    form.pack(fill="both", expand=True)
    form.columnconfigure(1, weight=1)
    form.columnconfigure(3, weight=1)

    host = tk.StringVar(value=settings.host)
    port = tk.StringVar(value=str(settings.port))
    username = tk.StringVar(value=settings.username)
    password = tk.StringVar()
    tls = tk.BooleanVar(value=settings.tls)
    topic = tk.StringVar(value=settings.topic)
    sender = tk.StringVar(value=settings.sender_name)
    sender_uuid = tk.StringVar(value=settings.sender_uuid)

    def row(r, label, widget, col=0, span=1):
        ttk.Label(form, text=label).grid(row=r, column=col, sticky="w", padx=(0, 6), pady=3)
        widget.grid(row=r, column=col + 1, columnspan=span, sticky="ew", pady=3)

    row(0, "Broker", ttk.Entry(form, textvariable=host))
    row(0, "Port", ttk.Entry(form, textvariable=port, width=8), col=2)
    row(1, "Username", ttk.Entry(form, textvariable=username))
    row(1, "Password", ttk.Entry(form, textvariable=password, show="*"), col=2)
    ttk.Checkbutton(form, text="TLS (e.g. port 8886)", variable=tls).grid(row=2, column=1, sticky="w", pady=3)
    row(3, "Topic", ttk.Entry(form, textvariable=topic), span=3)
    row(4, "Sender name", ttk.Entry(form, textvariable=sender))
    row(4, "Sender UUID", ttk.Entry(form, textvariable=sender_uuid), col=2)

    ttk.Label(form, text="Package JSON (a whole Depot message or just an item)").grid(
        row=5, column=0, columnspan=4, sticky="w", pady=(8, 2))
    content = ScrolledText(form, height=10, wrap="word", font=("monospace", 9))
    content.grid(row=6, column=0, columnspan=4, sticky="nsew")
    form.rowconfigure(6, weight=1)

    log_box = ScrolledText(form, height=6, wrap="word", state="disabled")
    log_box.grid(row=8, column=0, columnspan=4, sticky="nsew", pady=(8, 0))

    def log(text):
        # Called from the MQTT thread; Tk may only be touched on its own thread.
        def append():
            log_box.configure(state="normal")
            log_box.insert("end", text + "\n")
            log_box.see("end")
            log_box.configure(state="disabled")
        root.after(0, append)

    def open_file():
        path = filedialog.askopenfilename(filetypes=[("JSON", "*.json"), ("All files", "*")])
        if path:
            with open(path, encoding="utf-8") as f:
                content.delete("1.0", "end")
                content.insert("1.0", f.read())

    def send():
        try:
            item = parse_item(content.get("1.0", "end"))
        except ValueError as e:
            log(f"Package JSON: {e}")
            return
        if not topic.get().strip():
            log("Enter a topic first.")
            return
        try:
            port_number = int(port.get())
        except ValueError:
            log("The port must be a number.")
            return
        current = Settings(host=host.get().strip(), port=port_number, username=username.get(), password=password.get(),
                           tls=tls.get(), topic=topic.get().strip(), sender_name=sender.get() or "send_package.py",
                           sender_uuid=sender_uuid.get().strip() or Settings.sender_uuid, timeout=settings.timeout)
        save_settings(current)
        send_button.configure(state="disabled")

        def work():
            try:
                send_package(current, item, log)
            finally:
                root.after(0, lambda: send_button.configure(state="normal"))
        threading.Thread(target=work, daemon=True).start()

    buttons = ttk.Frame(form)
    buttons.grid(row=7, column=0, columnspan=4, sticky="e", pady=(6, 0))
    ttk.Button(buttons, text="Open file...", command=open_file).pack(side="left", padx=(0, 6))
    send_button = ttk.Button(buttons, text="Send", command=send)
    send_button.pack(side="left")

    root.mainloop()
    return 0


# ---------------------------------------------------------------- command line

def run_command_line() -> int:
    defaults = Settings()
    parser = argparse.ArgumentParser(description="Send a package to a MineQrafTT PO Box. Run without arguments for a window.")
    parser.add_argument("topic", help="the PO Box's address, including any topicPrefix from the mod config")
    parser.add_argument("file", nargs="?", help="JSON file with the package, or '-' for stdin")
    parser.add_argument("--json", help="the package JSON as text instead of a file")
    parser.add_argument("--host", default=defaults.host)
    parser.add_argument("--port", type=int, default=defaults.port)
    parser.add_argument("--username", default="")
    parser.add_argument("--password", default="")
    parser.add_argument("--tls", action="store_true", help="use TLS (e.g. with --port 8886)")
    parser.add_argument("--sender-name", default=defaults.sender_name)
    parser.add_argument("--sender-uuid", default=defaults.sender_uuid)
    parser.add_argument("--timeout", type=float, default=defaults.timeout, help="seconds to wait for a PO Box")
    args = parser.parse_args()

    if args.json is not None:
        text = args.json
    elif args.file == "-":
        text = sys.stdin.read()
    elif args.file:
        with open(args.file, encoding="utf-8") as f:
            text = f.read()
    else:
        parser.error("give a package file, '-' for stdin, or --json")
    try:
        item = parse_item(text)
    except ValueError as e:
        sys.exit(str(e))

    settings = Settings(host=args.host, port=args.port, username=args.username, password=args.password, tls=args.tls,
                        topic=args.topic, sender_name=args.sender_name, sender_uuid=args.sender_uuid,
                        timeout=args.timeout)
    return 0 if send_package(settings, item) else 1


if __name__ == "__main__":
    sys.exit(run_window() if len(sys.argv) == 1 else run_command_line())
