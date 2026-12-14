#!/bin/sh
# Connect ForgePilot to OpenCode using OpenCode's official one-time pairing tunnel.
# `opencode pair --remote` enables the remote tunnel, issues a five-minute one-use
# pairing code, and prints a QR payload containing the tunnel URL and code.
#
# Run this on the computer that hosts OpenCode:
#   sh tools/connect-qr.sh
set -e

if ! command -v opencode >/dev/null 2>&1; then
  echo "OpenCode is not installed or is not on PATH. Install it from your ForgePilot-managed package source first."
  exit 1
fi

echo
echo "OpenCode will ask for consent before enabling remote access."
echo "Run the command, then scan the displayed QR with ForgePilot."
echo
exec opencode pair --remote
