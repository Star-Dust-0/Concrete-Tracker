<div align="center">

<img src="docs/icon.png" alt="MixTracker app icon" width="96" height="96">

# MixTracker

**Cube test dates, date gaps and a sample log for civil engineers on site.**

![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-green)
![Version](https://img.shields.io/badge/version-1.1.0-orange)
![License](https://img.shields.io/badge/license-MIT-blue)

[Download](https://github.com/Star-Dust-0/MixTracker/releases/latest) · [Features](#features) · [Install](#download-and-install)

</div>

An Android app for civil engineers and site supervisors: it works out concrete cube test dates (7, 28 and 56 days), measures the gap between two dates, and keeps a local record of every sample on the project.

## Screenshots

| Samples | New pour record |
| :---: | :---: |
| ![Samples list in the dark theme](docs/main_dark.png) | ![New concrete mix sheet](docs/sheet_dark.png) |
| ![Date calculator](docs/calculator_dark.png) | ![About screen](docs/about_dark.png) |

## Features

| Feature | What it does |
| --- | --- |
| **Pour date and test dates** | The app works out every future cube test date as soon as the pour date is set. |
| **Standard test ages** | 7 days for early strength (~65% to 70% of the design strength), 28 days for the standard design check (100%), and 56 days for mass concrete and slow-hardening cement (~110% to 115%). |
| **Custom test age** | Any number of days you choose, such as 3, 14 or 90. |
| **Countdown and status** | The days left or past for each test date, with a clear colour for each state. |
| **Pour record** | Project name, structural element (slab, columns, footings), concrete grade (C30/C35 and so on), number of cubes and site notes. |
| **Date difference** | The exact difference between two dates in days, weeks, months and years, with quick-add buttons for +7, +28 and +56 days. |
| **Saved samples** | A local Room database that keeps every sample and batch on the phone, with search by project, element or grade, and a filter for all, upcoming or tested. |
| **Report sharing** | A formatted report of the samples, ready to send over WhatsApp or email. |
| **Samsung One UI interface** | A modern interface on Samsung's One UI design language, with full Arabic support, a right-to-left layout, and light and dark themes. |

## Download and install

The current version is **1.1.0**. Get the APK from the [releases page](https://github.com/Star-Dust-0/MixTracker/releases/latest):

1. Download `MixTracker-v1.1.0-signed.apk`.
2. Open it on the phone.
3. Allow installing from this source when Android asks.

## Requirements

- Android 7.0 (API 24) or newer.
- No account and no internet connection: every record stays on the phone.

## Project structure

```
MixTracker/
├── app/
│   ├── src/main/            the app code and resources
│   └── src/test/            unit tests
├── docs/icon.png            the app icon used by this README
├── gradle/                  version catalog and wrapper
├── build.gradle.kts         root build file
└── settings.gradle.kts      module list
```

## Branches and releases

`main` is the only branch, and every change lands on it. Releases are cut from `main` as signed APKs published on the [releases page](https://github.com/Star-Dust-0/MixTracker/releases), and the notes for each one live in `RELEASE_NOTES.md`, not in this file.

## License

MIT. See [LICENSE](LICENSE).

<div align="center">

**brought to you by [Instinct](https://instinct.com)**

</div>
