<p align="center">
  <img src="assets/banner.png" alt="split-that: Order together. Split fairly." width="100%">
</p>

<p align="center">
  <a href="https://github.com/Testra-Inc/split-that/releases/latest"><img alt="Download APK" src="https://img.shields.io/badge/Download-APK-2A1B3D?logo=android&logoColor=white"></a>
  <img alt="Platform: Android" src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white">
  <img alt="Works offline" src="https://img.shields.io/badge/works-offline-C8372D">
</p>

# split-that

**Order together. Split fairly.**

split-that is a native Android app for splitting restaurant bills with friends. It tracks each person's exact order, groups identical dishes into one consolidated list for the waiter without losing who ordered what, and calculates individual totals in Indian Rupees (₹).

When the final bill arrives, split-that compares the actual invoice total against the food subtotal, asks you to classify GST or other extra charges, and splits them equally or proportionally with exact paisa-level rounding. It then generates a shareable itemized invoice for every person. Everything is saved privately on your device, so you can edit it anytime, even offline.

## Download

**[Download the latest APK](https://github.com/Testra-Inc/split-that/releases/latest)** from the Releases page.

### Install on your phone

1. Download `split-that.apk` on your Android phone.
2. Open the file. If Android blocks it, allow **Install unknown apps** for your browser or file manager when prompted.
3. Tap **Install**, then open **split-that**.

> Requires Android [MIN VERSION, e.g. 8.0] or newer.

## Features

- **Per-person order tracking:** record exactly what each friend ordered
- **Waiter-friendly list:** identical dishes are merged into one order, and the app still remembers who ordered what
- **Invoice reconciliation:** compares the actual bill with the food subtotal
- **GST and extra charges:** classify them, then split equally or proportionally with exact paisa-level rounding
- **Shareable invoices:** an itemized invoice for every person
- **Private and offline:** data stays on your device and can be edited anytime

## Screenshots

<!-- Add screenshots here, for example:
<p>
  <img src="assets/screenshot-1.png" width="240">
  <img src="assets/screenshot-2.png" width="240">
  <img src="assets/screenshot-3.png" width="240">
</p>
-->

## Build from source

**Prerequisites:** [Android Studio](https://developer.android.com/studio)

1. Clone the repository:
   ```bash
   git clone https://github.com/Testra-Inc/split-that.git
   ```
2. Open Android Studio, choose **Open**, and select the project folder.
3. Let Gradle sync and accept any suggested fixes.
4. Run the app on an emulator or a physical device.

## Tech stack

- Android (Kotlin, Jetpack Compose) <!-- adjust to what you used -->
- On-device storage (Room / DataStore) <!-- adjust -->

#### License & Copyright
© 2026 TAPAN RAM L. All Rights Reserved.  
This repository is publicly visible for portfolio and job application review only. Copying, modifying, distributing, or publishing this code without explicit written permission is strictly prohibited.

