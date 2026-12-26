<img src="docs/icon.png" alt="Concrete Tracker app icon" width="192"/>

# 🏗️ Concrete Samples Calculator

![Android](https://img.shields.io/badge/Platform-Android-green.svg?style=flat&logo=android)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg?style=flat&logo=kotlin)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue.svg?style=flat&logo=android)
![Version](https://img.shields.io/badge/Version-v1.1.0-orange.svg)
![License](https://img.shields.io/badge/License-MIT-brightgreen.svg)

An Android app for civil engineers and site supervisors: it works out concrete cube test dates (7, 28 and 56 days), measures the gap between two dates, and keeps a local record of every sample on the project.

---

## 📸 Main features

### 1. 🧪 Pour date and test dates
* **Automatic, exact dates:** the app works out every future cube test date as soon as the pour date is set.
* **Standard and custom test ages:**
  * **7 days:** early strength check (~65% - 70% of the design strength).
  * **28 days:** the standard design check (100%).
  * **56 days:** for mass concrete and slow-hardening cement (~110% - 115%).
  * **Custom date:** any number of days (3, 14 or 90, for example).
* **Countdown and status:** the days left or past for each test date, with a clear colour for each state.
* **Pour record:** project name, structural element (slab, columns, footings), concrete grade (C30/C35 and so on), number of cubes and site notes.

### 2. 📅 Date difference
* Exact difference in **days, weeks, months and years**.
* **Quick-add buttons (+7, +28, +56 days)** for the calculations done on site.
* Today's date in one tap.

### 3. 🗄️ Saved samples (Room database)
* A local database that keeps every sample and concrete batch on the phone.
* **Search and filter:** by project, structural element or concrete grade, and by state (all / upcoming / tested).
* **Report sharing:** a formatted report of the samples, ready to send over WhatsApp or email.
* **Edit and delete:** update or remove a saved sample at any time.

### 4. 🎨 Samsung One UI interface
* A modern interface built on Samsung's **One UI** design language.
* Full Arabic support with a **right-to-left** layout.
* Light and dark themes.

---

## 📥 Download and install

Download the latest release from the [releases page](https://github.com/Star-Dust-0/Concrete-Tracker/releases/latest): open `Concrete-Tracker-v1.1.0-signed.apk` on your phone and allow installing from this source when Android asks. The app needs Android 7.0 (API 24) or newer.

---

## 📜 License

This project is licensed under the **MIT License**.

---

brought to you by <b>Instinct</b>
