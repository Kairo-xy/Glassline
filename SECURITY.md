# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :--- |
| `1.x` | Yes |

## Security Architecture

- Glassline operates **100% offline** with no analytics, telemetry, or cloud endpoints.
- Two-device QR pairing encrypts exported configuration bundles with **PBKDF2-HMAC-SHA256** (65,536 iterations, random 16-byte salt) and **AES-256-GCM** (random 12-byte IV, authenticated AAD), requiring manual 6-digit PIN confirmation on the receiving device.
- Optional `READ_CONTACTS` and `CAMERA` permissions are requested only when the user explicitly opts into contact search or QR scanning.

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities.
Instead, use GitHub's private vulnerability reporting (**Security → Advisories → Report a vulnerability**) or contact the maintainers privately with steps to reproduce. We aim to acknowledge reports within 72 hours.
