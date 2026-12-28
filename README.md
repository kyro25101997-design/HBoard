# HBoard
HBoard is a data-driven Android keyboard for Myanmar Unicode and English.

## Foundation
- Kotlin Android application, package com.hboard
- Minimum Android API 24
- Android IME service with my_MM and en_US subtypes
- JSON-backed keyboard layout schema and validation
- Unit tests for Myanmar Unicode preservation and invalid layouts
- GitHub Actions: unit tests, lint, and debug APK build

## Architecture rules
- Keyboard positions and key definitions live in JSON assets, not in the IME service.
- Myanmar composition, Unicode normalization, spelling validation, and prediction
  remain separate layers. Unicode normalization is not a spell checker.
- No successful APK build is claimed until CI passes.
