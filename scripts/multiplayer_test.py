#!/usr/bin/env python3
"""Plays one Minecraft version and loader for real: a server and a client, joined twice at two ports.

Checks what only shows with two sides connected: a guest keeps map and markers when the world comes back at
another address, a marker shared in chat can be added, older maps are recovered, and the map item rule. Takes
screenshots for the rest (claims with --claims, which needs an Open Parties and Claims jar in both mods folders).

Needs a display (Xvfb is enough), xdotool and ImageMagick. Used by .github/workflows/multiplayer-test.yml:
  python3 scripts/multiplayer_test.py --minecraft 1.21.1 --loader neoforge --out shots
"""
import argparse
import base64
import json
import os
import pathlib
import re
import signal
import socket
import struct
import subprocess
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parent.parent
RCON_PORT = 25599
RCON_PASSWORD = "local-test"
OPENED = re.compile(r"Opened map for (\S+)")


class Failed(Exception):
    pass


class Game:
    """One Gradle run task, with its output in a file."""

    def __init__(self, workspace, task, log, args=()):
        self.log = log
        init = ROOT / "build" / "multiplayer-test.init.gradle"
        init.parent.mkdir(exist_ok=True)
        init.write_text("""
def extra = (System.getenv('GAME_ARGS') ?: '').tokenize(' ')
allprojects { afterEvaluate { tasks.matching { it.name in ['runClient', 'runServer'] && it instanceof JavaExec }.configureEach {
    args(extra)
    // Loom starts a hidden display of its own on CI, where nothing can type or take pictures.
    if (it.hasProperty('useXvfb')) { it.useXvfb = false }
} } }
""")
        env = dict(os.environ, GAME_ARGS=" ".join(args))
        self.out = open(log, "w")
        self.process = subprocess.Popen(["./gradlew", "--no-daemon", "--console=plain", "-I", str(init), task], cwd=workspace,
                                        stdout=self.out, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, env=env,
                                        start_new_session=True)

    def text(self):
        return pathlib.Path(self.log).read_text(errors="replace")

    def wait(self, pattern, seconds, what):
        end = time.time() + seconds
        while time.time() < end:
            match = re.search(pattern, self.text())
            if match:
                return match
            if self.process.poll() is not None:
                raise Failed(f"{what}: the game stopped (exit {self.process.returncode})")
            time.sleep(1)
        raise Failed(f"{what}: not seen within {seconds} s")

    def stop(self, seconds=60):
        try:
            self.process.wait(seconds)
        except subprocess.TimeoutExpired:
            pass
        for sig in (signal.SIGTERM, signal.SIGKILL):
            try:
                os.killpg(self.process.pid, sig)
                self.process.wait(20)
            except (ProcessLookupError, subprocess.TimeoutExpired):
                pass
        self.out.close()


def rcon(*commands):
    answers = []
    with socket.create_connection(("127.0.0.1", RCON_PORT), 20) as s:
        def call(kind, body):
            data = struct.pack("<ii", 1, kind) + body.encode() + b"\0\0"
            s.sendall(struct.pack("<i", len(data)) + data)
            size = struct.unpack("<i", s.recv(4))[0]
            answer = b""
            while len(answer) < size:
                answer += s.recv(size - len(answer))
            return answer[8:-2].decode(errors="replace")
        call(3, RCON_PASSWORD)
        for c in commands:
            answers.append(call(2, c))
            print(f"  server> {c}\n          {answers[-1]}")
    return answers


def x(*args):
    subprocess.run(["xdotool", *args], check=False)


def window():
    """The game's window. Looks again for a while: the title changes while joining."""
    for _ in range(20):
        # xdotool's own search misses the 26.3 window.
        tree = subprocess.run(["xwininfo", "-root", "-tree"], capture_output=True, text=True).stdout
        found = re.search(r'(0x[0-9a-f]+) "Minecraft.* [0-9]+\.[0-9]', tree)
        if found:
            return found.group(1)
        time.sleep(0.5)
    raise Failed("no game window on the display")


def focus():
    x("windowactivate", "--sync", window())


def key(name):
    focus()
    x("key", name)
    time.sleep(1.5)


def click_newest_chat_line():
    """Opens the chat and clicks the start of its lowest line."""
    key("t")
    size = subprocess.run(["xdotool", "getwindowgeometry", "--shell", window()], capture_output=True, text=True).stdout
    height = int(re.search(r"HEIGHT=(\d+)", size).group(1))
    scale = 2 if height >= 480 else 1  # what guiScale 2 comes to at this size
    x("mousemove", "--window", window(), "30", str(height - 44 * scale))
    time.sleep(1)
    x("click", "1")


def chat(text):
    key("t")
    x("type", "--delay", "40", text)
    time.sleep(0.5)
    x("key", "Return")
    time.sleep(1.5)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--minecraft", required=True)
    p.add_argument("--loader", required=True)
    p.add_argument("--out", required=True)
    p.add_argument("--claims", action="store_true")
    a = p.parse_args()
    workspace = ROOT / a.minecraft
    out = pathlib.Path(a.out).resolve()
    out.mkdir(parents=True, exist_ok=True)
    server_dir = workspace / a.loader / "runs" / "server"
    client_dir = workspace / a.loader / "runs" / "client"
    server_dir.mkdir(parents=True, exist_ok=True)
    client_dir.mkdir(parents=True, exist_ok=True)
    (server_dir / "eula.txt").write_text("eula=true\n")
    (client_dir / "options.txt").write_text("onboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\n"
                                            "tutorialStep:none\npauseOnLostFocus:false\nrenderDistance:6\nguiScale:2\n"
                                            "soundCategory_master:0.0\nnarrator:0\n")
    worlds = client_dir / "remnantminimaps" / "worlds"
    # What an older version left behind for this host.
    old = worlds / "mp_127.0.0.1_50001"
    old.mkdir(parents=True, exist_ok=True)
    (old / "markers.json").write_text(json.dumps({"version": 1, "markers": [
        {"id": "old", "name": "Old base", "icon": "HOME", "dimension": "minecraft:overworld", "x": 40, "y": 70, "z": 40, "hasY": True}]}))
    # Forge 1.20.1 stops in development runs (not in the released Forge) when it announces a server to the LAN.
    defaults = server_dir / "defaultconfigs"
    defaults.mkdir(exist_ok=True)
    (defaults / "forge-server.toml").write_text("[server]\n\tadvertiseDedicatedServerToLan = false\n")
    server_settings = server_dir / "config" / "remnantminimaps-server.json"
    done = []

    def shot(name):
        file = out / f"{a.minecraft}-{a.loader}-{name}.jpg"
        subprocess.run(["import", "-window", "root", "-quality", "70", str(file)], check=False)
        if file.exists():
            # Also in the log, for whoever can read the log but not the attachments.
            print(f"picture {file.name} {base64.b64encode(file.read_bytes()).decode()}", flush=True)

    def names(folder):
        return [m["name"] for m in json.loads((folder / "markers.json").read_text())["markers"]]

    def expect(ok, what):
        if not ok:
            raise Failed(what)
        done.append(what)
        print("ok:", what, flush=True)

    def visit(number, port, play):
        (server_dir / "server.properties").write_text(
            f"online-mode=false\nserver-port={port}\nenable-rcon=true\nrcon.port={RCON_PORT}\nrcon.password={RCON_PASSWORD}\n"
            "view-distance=6\nsimulation-distance=4\nspawn-protection=0\nmax-tick-time=-1\ngamemode=creative\n"
            "enforce-secure-profile=false\nwhite-list=false\nenforce-whitelist=false\nlevel-seed=42\n")
        server = Game(workspace, f":{a.loader}:runServer", out / f"{a.minecraft}-{a.loader}-server{number}.log", ("--nogui",))
        client = None
        try:
            server.wait(r"RCON running on", 900, "server start")
            print(f"server {number} is up on port {port}", flush=True)
            client = Game(workspace, f":{a.loader}:runClient", out / f"{a.minecraft}-{a.loader}-client{number}.log",
                          ("--quickPlayMultiplayer", f"127.0.0.1:{port}"))
            folder = client.wait(OPENED, 900, "client joins and opens its map").group(1)
            time.sleep(12)
            play(client, folder)
            rcon("kick @a done")
            client.wait(r"Saving map for", 30, "map saved on leaving")
            time.sleep(3)
            return folder
        except Failed:
            shot(f"failed{number}")
            subprocess.run(["xwininfo", "-root", "-tree"], check=False)
            raise
        finally:
            if client:
                client.stop(1)
            try:
                rcon("stop")
            except OSError:
                pass
            server.stop()

    def first(client, folder):
        world_id = (server_dir / "world" / "remnantminimaps" / "world-id.txt").read_text().strip()
        expect(folder == "mp_" + world_id, "the map goes by the world's id, not by the address")
        rcon("time set day", "say Map marker: Home base [10, 64, 10] in minecraft:overworld (home, #e0705a)")
        client.wait(r"\[Add to map\] Home base \(10, 64, 10\)", 15, "offer to add the shared marker")
        shot("offer")
        click_newest_chat_line()
        shot("click")
        try:
            client.wait(r"Home base is on your map now", 10, "shared marker added")
            expect(True, "one click on [Add to map] adds the marker")
        except Failed:
            print("note: the click on [Add to map] did not arrive, typing the command instead", flush=True)
            key("Return")
            chat("/remnantmap accept 1")
            client.wait(r"Home base is on your map now", 15, "shared marker added")
        key("Return")  # closes the chat, and does nothing when the click already did
        time.sleep(1)
        expect("Home base" in names(worlds / folder), "a marker shared in chat is added and saved")
        chat("/remnantmap recover")
        client.wait(r"Found 1 older maps", 15, "older map found")
        chat("/remnantmap recover confirm")
        client.wait(r"Added 1 markers", 15, "older map recovered")
        time.sleep(4)
        expect(set(names(worlds / folder)) >= {"Home base", "Old base"}, "markers of an older map are added, current ones stay")
        if a.claims:
            rcon("execute as @p at @s run oclaims claim", "execute as @p at @s positioned ~16 ~ ~ run oclaims claim",
                 "execute as @p at @s run tp @s ~32 ~ ~", "execute as @p at @s run oclaims claim",
                 "execute as @p at @s run tp @s ~ ~ ~16", "execute as @p at @s run oclaims claim")
            time.sleep(6)
            problem = re.search(r".*(Open Parties and Claims is not supported|Reading land claims failed).*", client.text())
            expect(problem is None, "claims are read without errors")
        shot("minimap")
        key("m")
        time.sleep(3)
        shot("worldmap")
        key("Escape")

    def second(client, folder):
        expect({"Home base", "Old base"} <= set(names(worlds / folder)), "markers are still there at the new port")
        shot("needs-item")
        key("m")
        shot("needs-item-worldmap")
        key("Escape")
        key("Escape")
        rcon("give @a minecraft:filled_map")
        time.sleep(4)
        shot("has-item")
        key("m")
        time.sleep(3)
        shot("has-item-worldmap")
        key("Escape")

    try:
        before = visit(1, 25571, first)
        settings = json.loads(server_settings.read_text())
        expect(settings["mapItem"]["required"] is False, "the map item rule is off by default")
        settings["mapItem"]["required"] = True
        server_settings.write_text(json.dumps(settings))
        after = visit(2, 25572, second)
        expect(before == after, "same map folder at another port")
    except Failed as e:
        print("FAILED:", e)
        for log in sorted(out.glob(f"{a.minecraft}-{a.loader}-*.log")):
            print(f"--- end of {log.name}")
            print("\n".join(log.read_text(errors="replace").splitlines()[-60:]))
        return 1
    print(f"{a.minecraft} {a.loader}: all {len(done)} checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
