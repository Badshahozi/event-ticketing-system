#!/usr/bin/env python3
"""Creates the private .env file with a random administrator password.

    python3 scripts/setup_env.py           # create .env (does nothing if it exists)
    python3 scripts/setup_env.py --force   # replace it (the admin password changes)
"""
import os, secrets, sys
from pathlib import Path

path = Path(__file__).resolve().parent.parent / ".env"
if path.exists() and "--force" not in sys.argv:
    print(f"{path} already exists - left unchanged (use --force to replace it).")
    sys.exit(0)

lines = [
    "# Private settings for Event Ticketing. Do NOT commit this file.",
    f"TIX_ADMIN_PASSWORD={secrets.token_urlsafe(12)}",
    "",
]
path.write_text("\n".join(lines))
os.chmod(path, 0o600)
print(f"Created {path}")
print("Open it to see the administrator password (user name: admin).")
print("Everyone else creates their own account on the sign-up page.")
