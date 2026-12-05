# Changelog

## [1.0.6] - 2026-12-05

### Added
- Add a real-world inventory reservation example showing token injection and an atomic database fencing check.

## [1.0.5] - 2026-12-05

### Added
- Allow `@FencedLock` to pass the acquired fencing token to a configured `long` or `Long` method parameter using `tokenParameterIndex`.
- Document annotation configuration, token injection, and Spring proxy behavior in the README.

### Tests
- Cover token injection, invalid parameter types, default argument behavior, and lock release.