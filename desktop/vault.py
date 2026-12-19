"""Local encrypted desktop notes; never syncs to Android or the web."""
from __future__ import annotations
import os
import tempfile
from pathlib import Path
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.kdf.pbkdf2 import PBKDF2HMAC
from cryptography.hazmat.primitives import hashes

MAGIC = b"YUGEN1"
ROUNDS = 600_000
MAX_TEXT = 1024 * 1024

def derive(password: str, salt: bytes) -> bytes:
    if len(password) < 12:
        raise ValueError("Choose a password of at least 12 characters.")
    return PBKDF2HMAC(algorithm=hashes.SHA256(), length=32, salt=salt, iterations=ROUNDS).derive(password.encode("utf-8"))

def encrypt(text: str, password: str) -> bytes:
    message = text.encode("utf-8")
    if len(message) > MAX_TEXT:
        raise ValueError("Notes exceed 1 MiB.")
    salt, nonce = os.urandom(16), os.urandom(12)
    header = MAGIC + salt + nonce
    return header + AESGCM(derive(password, salt)).encrypt(nonce, message, header)

def decrypt(payload: bytes, password: str) -> str:
    if not 50 <= len(payload) <= MAX_TEXT + 50 or payload[:6] != MAGIC:
        raise ValueError("Invalid vault.")
    salt, nonce = payload[6:22], payload[22:34]
    return AESGCM(derive(password, salt)).decrypt(nonce, payload[34:], payload[:34]).decode("utf-8")

def atomic_save(path: Path, payload: bytes) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, temp = tempfile.mkstemp(prefix=".vault-", dir=path.parent)
    try:
        with os.fdopen(fd, "wb") as file:
            file.write(payload)
            file.flush()
            os.fsync(file.fileno())
        os.replace(temp, path)
    finally:
        if os.path.exists(temp):
            os.unlink(temp)
