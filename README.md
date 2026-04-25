# 🙃 The "Do the Opposite" App

[cite_start]**Your Guide to Hilariously Bad Advice** [cite: 45]

[cite_start]Ever scrolled through endless self-help articles and felt completely uninspired? [cite: 49] [cite_start]This AI-powered Android app delivers absurd, terrible advice to make you laugh, think critically, and make better decisions by learning what *doesn't* work[cite: 56, 57]. 

## 🌟 Key Features

* [cite_start]**AI-Powered Freshness:** Generates unique, hilarious content on demand using the Groq LLaMA API[cite: 111, 156].
* [cite_start]**The "Funnel of Foolishness":** An interactive two-button design where users can either generate more bad advice or reveal the "Backstory" to understand the real-world consequences[cite: 62, 78, 79].
* [cite_start]**Interactive Smart Widget:** Get bad advice right on your home screen without opening the app[cite: 131, 132]. [cite_start]Features a polished dark theme and a "Tap to Refresh" function[cite: 138, 142].
* [cite_start]**Auto-Updating:** The widget uses WorkManager to silently fetch fresh AI advice every 10 seconds in the background[cite: 140, 141].

## 🛠️ My Technical Contributions

As a frontend and UI specialist on this team project, my core responsibilities included:
* [cite_start]**UI/UX Design & Navigation:** Built the primary user journey and interactive screens using Jetpack Compose, ensuring a simple, user-friendly interface[cite: 113].
* **Jetpack Glance Widget:** Engineered the interactive home screen widget, implementing DataStore Preferences for state memory and `ActionCallback` to trigger background updates without launching the main app.
* **Dynamic Theming:** Configured `ColorProvider` logic to ensure the widget and app screens adapt perfectly to Android's Light and Dark modes.

## ⚙️ Tech Stack & Architecture

[cite_start]Built to Android best practices[cite: 146]:
* **Frontend:** Kotlin, Jetpack Compose, Jetpack Glance (Widgets)
* [cite_start]**Architecture:** MVVM, StateFlow, Sealed UiState Classes [cite: 150, 153]
* [cite_start]**Backend Integration:** AdviceRepository isolated networking, WorkManager [cite: 141, 155]
* [cite_start]**AI:** Groq LLaMA API [cite: 156]

## 🚀 How to Run the Project

To run this app locally, you will need to add your own Groq API key:
1. Clone the repository to your local machine.
2. Open the project in Android Studio.
3. Open the `local.properties` file (create one in the root directory if it does not exist).
4. Add your API key like this: `GROQ_API_KEY=your_api_key_here`
5. Sync the project with Gradle files and run on an emulator or physical device.
