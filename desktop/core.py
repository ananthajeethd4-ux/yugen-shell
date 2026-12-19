"""Platform adapters and local, allowlisted commands for YŪGEN Desktop."""
from __future__ import annotations
import configparser
import os
from pathlib import Path
import platform
import shutil
import subprocess
import webbrowser
from dataclasses import dataclass

@dataclass(frozen=True)
class App:
    name: str
    target: str
    kind: str

def data_dir() -> Path:
    if platform.system() == "Windows":
        return Path(os.environ.get("LOCALAPPDATA", str(Path.home()))) / "Yugen"
    return Path(os.environ.get("XDG_DATA_HOME", str(Path.home()/".local"/"share"))) / "yugen"

def parse_desktop_file(path: Path) -> App | None:
    config = configparser.ConfigParser(interpolation=None, strict=False)
    try:
        config.read(path, encoding="utf-8")
        item = config["Desktop Entry"]
        if item.get("Type") != "Application" or item.get("Hidden", "").lower() == "true" or item.get("NoDisplay", "").lower() == "true":
            return None
        name = item.get("Name", "").strip()
        if name and item.get("Exec"):
            return App(name, str(path.absolute()), "desktop")
    except (OSError, UnicodeError, KeyError, configparser.Error):
        pass
    return None

def discover_apps(system: str | None = None) -> list[App]:
    system = system or platform.system()
    out: list[App] = [App("Web browser", "https://www.google.com", "url"), App("Home files", str(Path.home()), "folder")]
    if system == "Windows":
        for env in ("APPDATA", "PROGRAMDATA"):
            if env not in os.environ:
                continue
            root = Path(os.environ[env])/"Microsoft"/"Windows"/"Start Menu"/"Programs"
            for path in root.rglob("*.lnk"):
                if path.is_file():
                    out.append(App(path.stem, str(path.absolute()), "shortcut"))
        out += [App("Settings", "ms-settings:", "settings")]
    elif system == "Linux":
        roots = [Path(os.environ.get("XDG_DATA_HOME", str(Path.home()/".local/share")))]
        roots += [Path(p) for p in os.environ.get("XDG_DATA_DIRS", "/usr/local/share:/usr/share").split(":") if p]
        seen = set()
        for root in roots:
            for path in (root/"applications").rglob("*.desktop"):
                ident = str(path.relative_to(root/"applications")).replace("/", "-")
                if ident in seen:
                    continue
                seen.add(ident)
                app = parse_desktop_file(path)
                if app:
                    out.append(app)
    unique = {}
    for a in out:
        unique.setdefault(a.name.casefold(), a)
    return sorted(unique.values(), key=lambda a: a.name.casefold())

def launch(app: App) -> None:
    if app.kind == "url":
        if not webbrowser.open(app.target): raise RuntimeError("Browser unavailable")
    elif platform.system() == "Windows" and app.kind in {"shortcut", "folder", "settings"}:
        os.startfile(app.target)
    elif platform.system() == "Linux" and app.kind == "desktop":
        if not shutil.which("gio"): raise RuntimeError("Install GIO (gio) to launch desktop entries")
        subprocess.Popen(["gio", "launch", app.target], start_new_session=True)
    elif platform.system() == "Linux" and app.kind == "folder":
        if not shutil.which("xdg-open"): raise RuntimeError("xdg-open unavailable")
        subprocess.Popen(["xdg-open", app.target], start_new_session=True)
    else:
        raise RuntimeError("This app target is not supported on this platform")

def assistant_name(system: str | None = None) -> str:
    return "NOVA" if (system or platform.system()) == "Windows" else "KAI"

def command(raw: str) -> tuple[str, str]:
    raw = raw.strip()
    name = assistant_name().casefold()
    if raw.casefold() == name or raw.casefold() == "hey " + name:
        return "assistant", ""
    for prefix in ("hey " + name, name):
        if raw.casefold().startswith(prefix + " ") or raw.casefold().startswith(prefix + ","):
            raw = raw[len(prefix):].lstrip(" ,")
            break
    head, _, tail = raw.partition(" ")
    head, tail = head.casefold(), tail.strip()
    if head in {"help","status","apps","home","quick","recall","clear","assistant","appearance"} and not tail:
        return head, ""
    if head in {"open","find"} and tail:
        return head, tail
    if head == "mode" and tail.casefold() in {"study","build","founder"}:
        return head, tail.casefold()
    if head == "focus":
        if tail.casefold() == "stop": return "focus", "stop"
        if len(tail) <= 3 and tail.isascii() and tail.isdigit() and 1 <= int(tail) <= 180:
            return "focus", str(int(tail))
    return ("unknown", "") if raw else ("empty", "")
