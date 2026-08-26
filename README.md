\# Liftify



> A fast, offline-first Android workout tracker built to make logging workouts simple, reliable, and frictionless.



Liftify is an Android workout tracking application focused on making workout logging fast and dependable. The project is designed around an offline-first approach, with an emphasis on simplicity, reliability, performance, and user privacy.



\## Current Status



\*\*Version 2.0 | Active Development\*\*



Liftify currently has the core workout tracking experience implemented, including workout logging, routines, workout history, progress information, user authentication, and profile/settings functionality.



The project is actively being developed, with upcoming work focused on improving the home dashboard and expanding workout and progress features.



\---



\## Screenshots



\### Home Dashboard



Quick overview of recent workout activity, weekly volume, streaks, personal records, and the most recent workout.



!\[Liftify Home Dashboard](screenshots/01-home.png)



\### Workouts \& Routines



Start an empty workout or launch saved routines.



!\[Liftify Workouts](screenshots/02-workout.png)



\### Active Workout



Track exercises, sets, weight, repetitions, notes, and workout duration during an active session.



!\[Liftify Active Workout](screenshots/03-active-workout.png)



\### Workout Completion



Review workout duration, exercises, sets, volume, streaks, and newly achieved personal records after completing a session.



!\[Liftify Workout Complete](screenshots/04-workout-complete.png)



\### Workout History



Browse completed workouts with their dates, duration, total volume, and number of sets.



!\[Liftify Workout History](screenshots/05-workout-history.png)



\### Profile \& Progress



Track body weight, weight changes, and historical body-weight progress.



!\[Liftify Profile](screenshots/06-profile.png)



\### Settings



Configure appearance, Health Connect, measurement units, weight reminders, and account settings.



!\[Liftify Settings](screenshots/07-settings.png)



\---



\## Features



\### Workout Tracking



\- Log exercises and sets

\- Track weight and repetitions

\- Active workout timer

\- Rest timers

\- Workout completion validation

\- Workout summary calculations

\- Local workout persistence

\- Workout history



\### Routines



\- Create workout routines

\- Edit existing routines

\- Routine details

\- Exercise library

\- Persistent routine data



\### Dashboard \& Progress



\- Workout statistics

\- Weekly volume

\- Recent workout information

\- Workout history

\- Personal record tracking

\- Streak tracking

\- Body-weight tracking



\### Account \& Settings



\- Email and password authentication

\- Google Sign-In

\- Logout confirmation

\- Account settings

\- Account deletion

\- Appearance settings

\- Measurement preferences



\### Health



\- Health Connect foundation

\- Offline-first workout data handling



\---



\## Tech Stack



| Area | Technology |

|---|---|

| Language | Kotlin |

| UI | Jetpack Compose |

| Design System | Material 3 |

| Architecture | MVVM |

| Dependency Injection | Hilt |

| Navigation | Navigation Compose |

| Authentication | Firebase Authentication |

| Cloud | Firebase Firestore |

| Background Tasks | WorkManager |

| Billing | Google Play Billing |

| Health Data | Health Connect |



\---



\## Architecture



Liftify follows an \*\*MVVM architecture\*\* with an offline-first design.



The application is structured around:



\- \*\*UI\*\* - Jetpack Compose screens and components

\- \*\*ViewModels\*\* - UI state and user interaction

\- \*\*Repositories\*\* - Data access and application logic

\- \*\*Local persistence\*\* - Workout data stored locally

\- \*\*Firebase\*\* - Authentication and cloud functionality



The architecture is designed so that the core workout logging experience does not depend on an active internet connection.



\---



\## Offline-First Design



Workout logging is designed around a local-first approach.



The core principle is:



```text

User action

&#x20;   ↓

Local persistence

&#x20;   ↓

Workout continues without internet

&#x20;   ↓

Cloud synchronization when available

