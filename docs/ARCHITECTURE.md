# Prebot Architecture

## System shape

```text
Android UI (Compose)
        |
        v
Application graph / device selector
        |
        +--> Local OpenCodeApi --> 127.0.0.1 --> ServerService --> proot --> Ubuntu rootfs --> opencode serve
        |
        +--> Remote OpenCodeApi --> OpenCode tunnel URL + pairing session token --> opencode serve on computer
        |
        +--> EventHub --> SSE /global/event --> chat/session state
```

## Reuse boundaries

- `ui/`: mobile screens and rendering.
- `api/`: OpenCode REST and SSE transport.
- `data/`: sessions, devices, preferences, memory, GitHub, phone bridge, backup.
- `runtime/`: on-phone Ubuntu/proot and OpenCode process lifecycle.
- OpenCode repository: upstream server/agent implementation and release binary; not an Android module.

## Local mode flow

1. User chooses the phone device.
2. Runtime checks ABI, rootfs, OpenCode binary, and stored readiness state.
3. Missing artifacts download over HTTPS and are checksum-verified.
4. `ServerService` starts `opencode serve` through proot.
5. `OpenCodeApi` uses localhost and the local password.
6. `EventHub` subscribes to SSE and updates the same chat state used by remote mode.

## Remote pairing flow

1. Computer runs `opencode pair --remote`.
2. OpenCode enables its remote tunnel after consent and prints a QR payload containing `{code, urls}`.
3. Phone scans the payload, asks for confirmation, and redeems `GET /auth/connect/{code}`.
4. OpenCode returns a one-use-derived session token; ForgePilot stores it in `Device.token`.
5. API and SSE requests use Basic auth with username `opencode` and that session token.
6. Legacy ForgePilot URL/password links remain supported for local/manual setups.

## State isolation

- Device ID is the boundary for URL, password, current directory, connection state, and server capabilities.
- Empty device ID means the local phone server.
- Remote devices do not have phone-local project paths.
- Local-only features must check the active device before reading/writing local files.
- Events must be scoped to the active connection to prevent stale remote events appearing in another device’s chat.

## Security boundaries

- OpenCode can execute commands and edit files; pairing is equivalent to granting control of the selected workspace.
- QR pairing codes and session tokens are secrets. Do not include them in analytics, logs, screenshots, bug reports, or URLs shared outside the trusted flow.
- The official remote tunnel keeps OpenCode's local server password out of the QR. The OpenCode tunnel service remains an external dependency of `opencode pair --remote`.
- Phone tools are capabilities and need per-feature enable/disable controls.
- Downloaded rootfs and binaries must be pinned and checksum-verified.
- Release builds need reproducible dependency/version records.

## Architecture decisions

### ADR-001: Use cl0udly-mobile as the Android base

**Status:** Accepted for MVP.

**Reason:** It already contains both required operational modes, including local runtime and QR-based remote control. Reusing it minimizes duplicated protocol and lifecycle code.

**Trade-off:** We inherit its Android target/ABI and beta quality constraints.

**Revisit when:** Play distribution, newer Android target requirements, or a non-proot local runtime becomes mandatory.

### ADR-002: Keep OpenCode as an external pinned runtime

**Status:** Accepted for MVP.

**Reason:** The OpenCode repository is a large TypeScript/Rust/desktop/server codebase; copying all packages into an Android build would create a second product and a fragile cross-language build.

**Trade-off:** API/runtime upgrades must be coordinated.

**Revisit when:** OpenCode publishes a supported embeddable Android library.

### ADR-003: One client model, two transports

**Status:** Accepted for MVP.

**Reason:** Local and remote servers expose the same OpenCode API. A device-aware API/EventHub avoids duplicate screens and keeps behavior consistent.

**Trade-off:** Each feature must declare whether it is local-only, remote-safe, or server-capability-dependent.
