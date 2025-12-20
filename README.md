# Delulu: The Safe Social Media Simulator

**Delulu** is a native Android application built with **Kotlin** and **Jetpack Compose**. It is an offline, high-fidelity social media simulator designed to provide a safe, controlled digital environment for content creation and play, without the risks associated with real social networks.

##  Mission: Protecting Developing Brains

In an age where algorithmic feeds and unrestricted internet access impact developing brains, **Delulu** offers a healthy alternative.

Real social media exposes children to:
* ❌ Algorithmic addiction and dopamine loops.
* ❌ Cyberbullying and predator risks.
* ❌ Inappropriate and unmoderated content.

**Delulu solves this by offering the "experience" without the "exposure."** It allows kids to satisfy their curiosity about social media interfaces—creating posts, "going live," and scrolling feeds—using **only their own local content**. They get the fun of creativity without the danger of connectivity.

---

## Key Features

###  Realistic Feed Simulator
* **Safe Scrolling:** A fully functional "infinite scroll" feed populated entirely by photos and videos from the user's local device gallery.
* **No Unexpected Content:** Users see only what is already on their phone. No ads, no strangers, no algorithms.

###  Live Stream Simulator
* **Mock "Go Live":** Uses **CameraX** to create a real-time selfie camera preview overlaid with simulated "comments" and "hearts."
* **Safe Play:** Kids can pretend to be influencers or streamers in a sandbox environment that never connects to the internet.

###  Video Reels & Interactions
* **High-Performance Playback:** Integrated **ExoPlayer** for smooth video playback within the simulated feed.
* **Interactive UI:** Dynamic hearts, like buttons, and badges drawn natively using the **Canvas API** for a responsive, tactile experience.

###  Privacy-First Architecture
* **Offline by Design:** The app has no backend server. It does not require an internet connection.
* **Zero Data Collection:** No user data, location, or usage analytics are collected or transmitted.
* **Scoped Storage:** Uses Android's secure `MediaStore` API to access only the images strictly needed for the simulation.

---

##  Tech Stack & Architecture

This project demonstrates modern Android development practices, built entirely from scratch.

* **Language:** [Kotlin](https://kotlinlang.org/) (100% Native)
* **UI Toolkit:** [Jetpack Compose](https://developer.android.com/jetbrains/compose) (Declarative UI)
* **Architecture:** Single Activity, Unidirectional Data Flow.
* **Hardware Integration:**
    * **CameraX:** For real-time camera previews and lifecycle-aware capture.
    * **Media3 / ExoPlayer:** For handling local video playback.
* **Data & Storage:**
    * **Scoped Storage / ContentResolver:** For secure, permission-compliant media access.
    * **Coroutines & Flow:** For asynchronous image loading and UI state management.
* **Build Tool:** Gradle (Kotlin DSL)

---

## Screenshots

| Simulated Feed | Home Screen | Live Mode |
| :---: | :---: | :---: |
|  <img src="deluluSR.gif" width="250" alt="Simulated Feed"> | <img src="ss1.png" width="250" alt="Home Screen"> |<img src="ss2.png" width="250" alt="Live Mode"> |

---

##  Getting Started

Follow these steps to build and run the project locally.

### Prerequisites
* Android Studio (Koala/Ladybug or newer recommended)
* JDK 17 or higher
* Android Device or Emulator (API Level 24+)

### Installation
1.  **Clone the repository:**
    ```bash
    git clone [https://github.com/yourusername/delulu-android.git](https://github.com/yourusername/delulu-android.git)
    ```
2.  **Open in Android Studio:**
    * Select `File > Open` and choose the cloned folder.
    * Allow Gradle to sync and download dependencies.
3.  **Build and Run:**
    * Connect your Android device via USB (or use an Emulator).
    * Click the **Run** button.

### Permissions Note
On the first launch, the app will request:
* **Camera:** To power the "Live Mode" simulator.
* **Read Media/Images:** To populate the feed with your local photos.
* *Note: If you deny these, the app will show placeholder content.*

---

##  Privacy Policy Summary

* **Data Collection:** None. The app operates locally.
* **Third Parties:** No third-party SDKs or tracking tools are included.
* **Safety:** The app is designed to be compliant with family safety standards by ensuring no external communication is possible.



---

**Built with ❤️ for a safer digital childhood.**
