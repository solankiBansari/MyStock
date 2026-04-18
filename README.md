# MyStock - Professional Inventory Management System

MyStock is a high-performance, cloud-synced Android application designed for modern businesses to track products, manage stock levels, and analyze inventory value in real-time. Built with a "Local-First" architecture, it ensures seamless operation even in areas with spotty network coverage while maintaining global data integrity through Firebase.

## 🚀 Key Features

*   **Global Cloud Sync**: Seamlessly access your inventory from any device. Powered by **Firebase Firestore**.
*   **Secure Authentication**: Enterprise-grade login and registration system using **Firebase Auth**.
*   **Smart Barcode Scanning**: Instant product identification and quick quantity updates using **Google ML Kit** and **CameraX**.
*   **Real-Time Analytics**: Visual breakdown of stock by category with interactive pie charts (**MPAndroidChart**).
*   **Intelligent Notifications**: Advanced 24/7 background monitoring for low stock levels using **AlarmManager**. Features an immediate alert, a 5-minute reminder, and 6-hour recurring notifications.
*   **Automated Valuation**: Automatic calculation of "Total Inventory Value" and unit price prediction during restocks.
*   **Premium UI/UX**: Professional Glassmorphism design with support for both **System Dark** and **Light** modes.
*   **Offline Support**: Local caching via **Room Database** ensures your data is always accessible instantly.

## 📸 Screenshots

> **Note:** To see your screenshots here, take photos of your app, name them exactly as shown below, and place them in a folder named `screenshots` at the root of your project.

| Dashboard | Inventory List | Barcode Scanner |
| :---: | :---: | :---: |
| <img src="screenshots/dashboard.png" width="200"/> | <img src="screenshots/inventory.png" width="200"> | <img src="screenshots/scanner.png" width="200"> |

| Analytics | Settings | Edit Profile |
| :---: | :---: | :---: |
| <img src="screenshots/analytics.png" width="200"> | <img src="screenshots/settings.png" width="200"> | <img src="screenshots/profile.png" width="200"> |

## 🛠 Tech Stack

*   **Language**: Kotlin (Modern Android Development)
*   **Architecture**: MVVM with Repository Pattern
*   **Database**: Room (Local) & Firebase Firestore (Cloud)
*   **Auth**: Firebase Authentication
*   **Scanning**: ML Kit Barcode Vision API
*   **Background Tasks**: AlarmManager (High-Reliability) & WorkManager
*   **UI Components**: Material 3, Glassmorphism, Material Design
*   **Monitoring**: Firebase Crashlytics & Analytics

## 👨‍💻 Developed By

**SOLANKI BANSARI SURESHBHAI**  
[![LinkedIn](https://img.shields.io/badge/LinkedIn-Profile-blue?style=flat-square&logo=linkedin)](https://www.linkedin.com/in/bansariben-solanki-90a4833a9)

**KHUNGALA SOHAM NARESHBHAI**  
[![LinkedIn](https://img.shields.io/badge/LinkedIn-Profile-blue?style=flat-square&logo=linkedin)](https://www.linkedin.com/in/soham-khungala-b31b8a304)

---
*Created as a professional inventory solution for Android.*
