# HYDRA VPN

**A redesigned, dark-themed Android VPN client powered by Xray-core.**

---

## Overview

**HYDRA VPN** is a custom fork of v2rayNG built in **Kotlin**, featuring a complete visual overhaul, custom iconography, and streamlined configuration management while retaining full compatibility with **Xray-core**.

---

## Features

- **Custom Dark UI & Branding:** Redesigned interface with custom backgrounds, dragon iconography, and distraction-free navigation.
- **Full Xray-core Support:** Compatible with VLESS, VMess, Trojan, Shadowsocks, Socks, and WireGuard protocols.
- **Modern Transport & Security:** Supports XTLS-Reality, Vision, gRPC, WebSocket, and HTTPUpgrade.
- **Smart Routing & Subscriptions:** Fast subscription updates, per-app proxy rules, and custom routing profiles.
- **Lightweight & Fast:** Optimized for quick connection startup and low battery overhead on Android.

---

## Installation

1. Go to the **Releases** section of this repository.
2. Download the latest APK file matching your device architecture (usually `arm64-v8a` for modern Android devices).
3. Install the APK and import your configuration via QR code, clipboard, or subscription link.

---

## Build from Source

### Prerequisites
- Android Studio (Ladybug or newer)
- JDK 17 or higher
- Android SDK 34 or higher

### Build Commands
```bash
./gradlew assembleRelease
