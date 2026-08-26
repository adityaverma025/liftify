# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]

### Fixed
- Startup Crash: Fixed a `NullPointerException` in `HomeViewModel` caused by `Gson` failing to correctly deserialize `LocalDateTime` fields. This was resolved by implementing a custom `TypeAdapter` for `java.time` types.
- History: Replaced the workout history date separator with plain text to avoid broken character rendering.
- Performance: Optimized scrolling performance across all major screens by adding stable keys to Lazy lists and caching expensive objects (formatters, enum arrays).
- Workout Exit: Added a confirmation dialog to prevent accidental data loss when backing out of an active workout.
- Header Stability: Fixed the workout timer layout to prevent UI shifting during time updates.
- Rest Timer: Removed automatic start after set completion; replaced with manual start from the workout top bar.
- Workout persistence: Fixed duration calculation to use actual elapsed time.
- Data Integrity: Prevented saving empty workouts (workouts with zero volume or completed sets).
- User Experience: Automatically capitalize workout names and prevented duplicate saves.
- Routine Builder: Fixed form state preservation when navigating to add exercises.
- Active Workout: Disabled "Finish Workout" button when no exercises are present to prevent empty saves.
- Routine Details: Added a new screen to view routine exercises before starting a workout.
- Home Screen: Tapping a routine card now opens details, while the play button starts the workout immediately.
- Workout lifecycle: Starting a new workout now correctly resets all previous states.
- Timer: Workout duration timer now resets upon starting a new workout.
- State Management: Finishing a workout properly clears active session data.

### Added
- Navigation: Introduced 3-tab Bottom Navigation (Home, Workout, Profile).
- Home Dashboard: Refactored Home into a fitness overview with weekly stats, training volume, and workout streaks.
- Workout Hub: Dedicated Workout tab to manage routines, quick start workouts, and browse the exercise library.
- Profile & Settings: New Profile screen with entry to Settings, supporting persistent appearance preferences (Light/Dark/System).
- Firebase Authentication: Implemented Email/Password sign up, login, and password reset. Integrated authentication state into the Profile screen with logout support.
- Google Sign-In: Integrated real Firebase Google Sign-In using Credential Manager on both Welcome and Login screens.
- Account Management: Added logout confirmation dialogs, Account section in Settings, and secure account deletion with re-authentication support.
- Routine Editing: Users can now edit existing routines, including renaming and adding/removing exercises.
- Navigation Animations: Implemented smooth horizontal slide transitions between screens.
- Theme Foundation V2: Migrated to a modern violet/lavender color palette and added support for Light/Dark/System appearance modes with persistence.
- Branding Unification: Unified the Liftify logo across the launcher icon, splash screen, and welcome screen using a single vector source of truth. Improved icon transparency and safe-zone padding.
- Data Persistence: Improved robustness of local JSON storage. Added item-by-item parsing, automatic sanitization of legacy records, and migration logic for missing fields (Total Volume/Sets) to ensure data survives app updates.
- Health Connect Foundation: Integrated AndroidX Health Connect client and implemented permission management for exercise sessions, calories, steps, distance, and heart rate. Increased `minSdkVersion` to 26 to support the Health Connect SDK.
- Workout Summary: Automatic calculation of Total Volume (weight × reps) and Total Sets for completed sets.
- State Persistence: Repository updated to handle local routine and workout persistence using JSON.
- Workout Storage: Completed workouts are now automatically saved to local storage upon finishing.
- Workout History: New screen to view all past workouts with summary stats, sorted by date.
- Authentication Module
    - Login Screen
    - Register Screen
    - Forgot Password Screen
    - AuthViewModel (Login, Register, ForgotPassword)
    - AuthRepository interface and placeholder implementation
- UI Components
    - LiftifyTextField with password visibility toggle
- Navigation
    - Auth flow (Splash -> Welcome -> Login <-> Register/ForgotPassword)
- Resources
    - Authentication related strings
- Dependencies
    - Material Icons Extended
    - Lifecycle ViewModel Compose
