# Upstream Integration Matrix

| Capability | Source | Reuse strategy | Prebot change |
|---|---|---|---|
| Android Compose UI | cl0udly-mobile `ui/` | Copy/adapt as app-owned source | Branding, navigation, diagnostics |
| OpenCode REST client | cl0udly-mobile `api/` | Reuse | Version contract tests |
| SSE event stream | cl0udly-mobile `api/EventHub` | Reuse | Device scoping/reconnect tests |
| QR/deep-link pairing | cl0udly-mobile `data/ConnectLink`, `ui` | Reuse | Product copy and security warning |
| Remote devices | cl0udly-mobile `data/Devices` | Reuse | Capability/state diagnostics |
| Local OpenCode server | cl0udly-mobile `runtime/` | Reuse | Version manifest and update policy |
| Ubuntu/proot | cl0udly-mobile native/runtime assets | Reuse under original licenses | ABI/release checks |
| OpenCode server binary | OpenCode releases | Download pinned artifact | Checksum and upgrade record |
| OpenCode source/packages | OpenCode repository | Reference only for MVP | Do not merge desktop/server source into Android |
| GitHub/skills/phone tools | cl0udly-mobile `data/` | Reuse where supported | Audit permissions and secrets |

## Provenance rule

Copied source must retain the upstream copyright/license notices. Files with meaningful Prebot changes should include a short header or changelog entry naming the source path and the reason for the change. Third-party native libraries, fonts, icons, Ubuntu, and OpenCode artifacts must remain separately attributed.

## Update rule

1. Record old and new upstream commit/version.
2. Read upstream changelog and API changes.
3. Build and run local-mode smoke tests.
4. Run remote pairing and SSE tests.
5. Review security and license changes.
6. Update this matrix and the developer guide.
7. Keep one known-good rollback version.

