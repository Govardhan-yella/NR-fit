# NRfit - Fitness & Nutrition Tracker

**NRfit** is a comprehensive Android fitness application built with Kotlin, featuring workout tracking and a full nutrition/calorie counter system. This is an independent, clean-room implementation - not affiliated with any existing fitness app.

## ✨ Features

### 🏋️ Workout Tracking
- **Program-based training** - Follow structured workout programs
- **Exercise logging** - Track sets, reps, weight for each exercise
- **Workout history** - View past sessions and progress
- **Time-based exercises** - Perfect for circuits and HIIT
- **Progress tracking** - Visual charts for strength progression

### 🥗 Nutrition & Calorie Counter
- **Full macro tracking** - Calories, Protein, Carbs, Fat
- **Micronutrient tracking** - Sodium, Calcium, Iron, Vitamin A, Vitamin C, Potassium
- **Fiber, Sugar, Cholesterol** - Detailed nutritional breakdown
- **Water intake tracker** - Monitor hydration
- **Meal categorization** - Breakfast, Lunch, Dinner, Snack, Pre/Post-workout
- **Manual entry** - Add any food with complete nutritional info
- **Quick macros calculator** - See percentages at a glance

### 💪 Program Management
- Browse and start workout programs
- Track program completions
- Progress through structured training

### 🔄 Data Persistence
- SQLite Room database for offline use
- Sync capabilities when online
- No data lost between sessions

## 📱 Screenshots

### Home Dashboard
```
+----------------------------------+
|           Welcome back!          |
+----------------------------------+
|  Next Workout: Upper Body        |
|  3 exercises • 45 min            |
+----------------------------------+
|  Workouts: 12    Streak: 5 days   |
+----------------------------------+
|  Weight: 75 kg                   |
+----------------------------------+
```

### Calorie Counter
```
+----------------------------------+
|     Daily Nutrition Tracker      |
+----------------------------------+
|  Calories: 1800 / 2000 kcal [====]|
|  Protein: 120 / 150 g    [======] |
|  Carbs: 200 / 250 g      [======] |
|  Fat: 65 / 80 g          [======] |
+----------------------------------+
|  Water: 2.5 L / 3.5 L          |
+----------------------------------+
|  [📷 Scan Food]  [Add Food]    |
+----------------------------------+
```

## 🛠️ Tech Stack

- **Language:** Kotlin
- **Architecture:** MVVM (Model-View-ViewModel)
- **Database:** Room Persistence Library
- **UI:** Material Design 3
- **Navigation:** Android Jetpack Navigation Component
- **Minimum SDK:** Android 8.0 (API 26)
- **Target SDK:** Android 14 (API 34)

## 📦 Dependencies

```kotlin
implementation("androidx.core:core-ktx:1.12.0")
implementation("androidx.appcompat:appcompat:1.6.1")
implementation("com.google.android.material:material:1.10.0")
implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
implementation("androidx.room:room-runtime:2.5.0")
kapt("androidx.room:room-compiler:2.5.0")
```

## 🚀 Getting Started

### Prerequisites
- Android Studio Flamingo (2022.2.1) or later
- Android SDK 34
- JDK 17

### Building the Project

1. Clone the repository
```bash
git clone https://github.com/yourusername/nrfit.git
cd nrfit
```

2. Open in Android Studio
   - File → Open → Select the `nrfit` folder

3. Sync Gradle
   - Click "Sync Now" when prompted

4. Run on device
   - Connect your Android device or start an emulator
   - Click the Run button (▶️) or press Shift+F10

### Project Structure

```
NRfit/
├── app/                     # Mobile app source
│   └── src/main/
│       ├── java/com.yourbrand.fitness/
│       │   ├── MainActivity.kt          # Main navigation
│       │   ├── data/                       # Data layer
│       │   │   ├── model/                   # Entity classes
│       │   │   └── repository/             # DAOs & Repository
│       │   └── ui/                         # UI components
│       │       ├── home/
│       │       ├── calories/
│       │       ├── programs/
│       │       ├── progress/
│       │       └── profile/
│       └── res/                          # Resources
│           ├── layout/                     # XML layouts
│           ├── values/                     # Colors, strings, themes
│           ├── menu/                       # Navigation menu
│           └── drawable/                   # Icons & backgrounds
├── build.gradle.kts              # Project-level config
├── app/build.gradle.kts          # App-level config
└── settings.gradle.kts           # Project settings
```

## 🍽️ Nutrition Features Details

### Macro Tracking
- **Protein:** For muscle repair and growth
- **Carbs:** For energy and glycogen storage
- **Fat:** For hormones and essential fatty acids

### Micronutrient Tracking
- **Sodium:** Monitor salt intake
- **Calcium & Iron:** Bone health and blood formation
- **Vitamin A & C:** Immune support and vision
- **Potassium:** Heart health and muscle function

### Food Entry Methods
1. **Manual Entry** - Enter any food with nutritional values
2. **Barcode Scanning** - Scan packaged foods (requires API)
3. **Image Recognition** - 📷 Take photo to identify food (requires ML model)

## 🔧 Configuration

### Edit App Name & Brand
Edit `app/src/main/res/values/strings.xml`:
```xml
<string name="app_name">NRfit</string>
```

### Change Colors
Edit `app/src/main/res/values/colors.xml`:
```xml
<color name="nr_primary">#FF1B7C6B</color>      <!-- Teal Green -->
<color name="nr_secondary">#FFFFA726</color>    <!-- Orange Accent -->
```

### Update Version
Edit `app/build.gradle.kts`:
```kotlin
versionCode = 1
versionName = "1.0"
```

## 📈 Roadmap

- [ ] Image-based food recognition (ML Kit)
- [ ] Barcode scanning integration
- [ ] USDA food database sync
- [ ] Workout timer with intervals
- [ ] Progress charts with MPAndroidChart
- [ ] User authentication (Firebase)
- [ ] Cloud backup/sync
- [ ] Social features & challenges

## 🤝 Contributing

This is your personal fork! Feel free to:
1. Explore the codebase
2. Add your own workout programs
3. Customize the nutrition database
4. Add new features as needed

## 📄 License

This is a personal project for educational use. All code is clean-room implemented from scratch.

## 🙏 Acknowledgments

This app was built as a clean-room implementation. No copyrighted code from existing applications was used.

---

**Made with ❤️ for fitness enthusiasts**
**NRfit - Your personal fitness companion**