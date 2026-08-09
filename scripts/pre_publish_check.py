#!/usr/bin/env python3
"""Small dependency-free pre-publish check for obvious secrets and unsafe files."""

from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
SKIP_DIRS = {".git", "target", "build", "out", "dist", ".idea"}
BINARY_SUFFIXES = {".png", ".gif", ".jpg", ".jpeg", ".jar", ".class", ".pdf"}
SENSITIVE_SUFFIXES = {".pem", ".key", ".p12", ".pfx", ".jks", ".keystore"}

patterns = {
    "private key": re.compile(r"-----BEGIN (?:RSA |OPENSSH |EC )?PRIVATE KEY-----"),
    "credential in URL": re.compile(r"(?i)(?:postgres(?:ql)?|https?)://[^\s:/]+:[^\s@/]+@"),
    "hard-coded secret": re.compile(
        r"(?i)\b(?:password|passwd|pwd|api[_-]?key|secret|token)\b\s*=\s*[\"'][^\"']{4,}[\"']"
    ),
}

problems = []

for path in ROOT.rglob("*"):
    if any(part in SKIP_DIRS for part in path.parts):
        continue
    if not path.is_file():
        continue

    rel = path.relative_to(ROOT)

    if path.name == ".env":
        problems.append(f"Sensitive environment file: {rel}")
        continue

    if path.suffix.lower() in SENSITIVE_SUFFIXES:
        problems.append(f"Sensitive key/certificate file: {rel}")
        continue

    if path.suffix.lower() in BINARY_SUFFIXES:
        continue

    try:
        text = path.read_text(encoding="utf-8", errors="ignore")
    except OSError:
        continue

    # .env.example deliberately contains placeholders, not real credentials.
    if rel.as_posix() == ".env.example":
        continue

    for label, pattern in patterns.items():
        if pattern.search(text):
            problems.append(f"Possible {label}: {rel}")

if problems:
    print("Pre-publish check found items that need review:\n")
    for problem in sorted(set(problems)):
        print(f"- {problem}")
    sys.exit(1)

print("Pre-publish check passed: no obvious committed secrets were found.")
