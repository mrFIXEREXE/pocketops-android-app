<div align="center">

<img src="app/src/main/res/drawable/ic_pocketops_logo.jpg" alt="PocketOps Logo" width="110" />

# PocketOps

**Your projects. Your tasks. Your control.**
*Flagship Productivity & Personal Operations App by **ADEM TECH***

![Platform](https://img.shields.io/badge/Platform-Android-35C99A?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin-7568F5?style=for-the-badge&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20M3-172438?style=for-the-badge&logo=jetpackcompose&logoColor=7568F5)
![Storage](https://img.shields.io/badge/Database-Room%20%2B%20DataStore-101827?style=for-the-badge)
![Version](https://img.shields.io/badge/Version-1.0.0-35C99A?style=for-the-badge)

</div>

---

## Overview

**PocketOps** is a commercial-grade Android productivity and personal operations hub engineered in **Kotlin** and **Jetpack Compose (Material 3)**. Designed around a calm, high-contrast dark identity with full **English (LTR)** and **Arabic (RTL)** localization, it keeps all project tracking, task workflows, scheduling, analytics, and local backups reliably stored on-device with **Room** and **DataStore**.

<div align="center">
  <img src="app/src/main/res/drawable/img_empty_workspace.jpg" alt="PocketOps Workspace Visual" width="520" />
</div>

---

## Visual Identity

| Token | Hex | Role |
| :--- | :--- | :--- |
| **Primary Background** | `#101827` | Deep navy canvas for calm focus |
| **Card Surface** | `#172438` | Elevated 18dp rounded content cards |
| **Accent Purple** | `#7568F5` | Primary CTAs, active navigation, highlights |
| **Success Green** | `#35C99A` | Completion states, progress bars, KPIs |

- **Typography**: Bundled local Google Fonts (`Plus Jakarta Sans` for English, `Cairo` for Arabic).
- **Themes**: Dark Mode (default), Light Mode, and System theme switching.
- **Responsive Design**: Adaptive `NavigationBar` on phones and `NavigationRail` on wide screens (`840dp+`).

---

## Core Screens & Capabilities

### 1. Dashboard (`Home`)
- Time-aware greeting with local profile avatar and live formatted date.
- **Today's Overview** card driven directly by Room queries: Active Projects, Total Tasks, Completed, Pending, and animated Productivity `%`.
- **My Projects** carousel and **Upcoming Tasks** feed with 1-tap completion and **Quick Add (`+`)**.

### 2. Projects & Project Details
- Full lifecycle statuses: `Active`, `On Hold`, `Completed`, and `Archived`.
- Custom project colors, Material icon picker, start date, and optional deadlines.
- Dedicated **Project Details** screen displaying project progress, overdue metrics, task list, edit modal, archive/restore toggle, and safe deletion (`SET_NULL` keeps orphaned tasks accessible).

### 3. Tasks & Sub-Workflows
- Real-time search across titles, descriptions, and project names.
- Smart filters (`All`, `Today`, `Overdue`, `Unassigned`, `Completed`), priority chips (`High`, `Medium`, `Low`), and sorting (`Due Date`, `Priority`, `Newest`).
- Built-in **Quick Templates** (`Daily Standup`, `Deep Work Sprint`, `Weekly Review`, `Client Follow-up`).
- **Task Details** sheet with interactive **Subtasks**, timestamped **Task Notes**, **Recurring Tasks** (`Daily`, `Weekly`, `Monthly`), delete confirmation dialog, and **Undo** Snackbar.

### 4. Interactive Calendar
- Seamless switching between **Month**, **Week**, and **Day** views.
- Respects user-configured week start day (`Saturday`, `Sunday`, `Monday`).
- Visual task dot indicators per date and 1-tap **Add Task for Date** pre-filled with the selected day.

### 5. Real-Time Statistics
- 100% live data computed from Room (deleted tasks are never counted as completed).
- KPI cards (`Completed Tasks`, `Overdue Tasks`, `Completion Rate`, `Completed Projects`).
- Custom Compose `Canvas` charts for **Weekly Productivity** and **Monthly Productivity**, plus **Priority Distribution** progress bars.

### 6. Settings, Notifications & Backup
- **Local Profile**: Editable display name and avatar.
- **Localization**: Instant in-app switch between English (`LTR`) and العربية (`RTL`).
- **Local Notifications**: Scheduled task reminders via `AlarmManager` + `BroadcastReceiver` with runtime `POST_NOTIFICATIONS` permission handling and permission-denied guidance.
- **JSON Backup & Restore**: Zero-permission Android Storage Access Framework (`CreateDocument` / `OpenDocument`) powered by Moshi with schema validation.

---

## Database Schema (Room)

| Entity | Key Columns & Relationships |
| :--- | :--- |
| **`projects`** | `id`, `name`, `description`, `color`, `iconKey`, `createdAt`, `deadline`, `status` |
| **`tasks`** | `id`, `title`, `description`, `projectId` (`FK -> projects.id`, `SET_NULL`), `priority`, `status`, `dueDate`, `dueTimeMinutes`, `reminderEnabled`, `recurrence`, `createdAt`, `completedAt` |
| **`subtasks`** | `id`, `taskId` (`FK -> tasks.id`, `CASCADE`), `title`, `isCompleted`, `createdAt` |
| **`task_notes`** | `id`, `taskId` (`FK -> tasks.id`, `CASCADE`), `content`, `createdAt` |
| **`task_reminders`** | `id`, `taskId` (`FK -> tasks.id`, `CASCADE`), `triggerAt`, `isEnabled` |

---

## Project Structure

```text
app/src/main/java/com/example/
├── PocketOpsApplication.kt
├── MainActivity.kt
├── data/
│   ├── dao/             # ProjectDao, TaskDao
│   ├── entity/          # ProjectEntity, TaskEntity, SubtaskEntity, TaskNoteEntity, TaskReminderEntity
│   ├── local/           # PocketOpsDatabase, PreferencesManager (DataStore)
│   └── repository/      # PocketOpsRepository, BackupManager (Moshi JSON)
├── domain/
│   ├── model/           # Domain models, enums, UiState, UserPreferences
│   └── usecase/         # DashboardCalculator
├── navigation/          # PocketOpsNavigation (5-tab BottomBar / Rail + detail routes)
├── notifications/       # TaskReminderScheduler, TaskReminderReceiver
├── presentation/
│   ├── components/      # CommonComponents, ProjectFormSheet, TaskFormSheet, TaskDetailSheet
│   ├── dashboard/       # DashboardScreen, DashboardViewModel
│   ├── projects/        # ProjectsScreen, ProjectDetailScreen, ProjectsViewModel
│   ├── tasks/           # TasksScreen, TasksViewModel
│   ├── calendar/        # CalendarScreen, CalendarViewModel
│   ├── statistics/      # StatisticsScreen, StatisticsViewModel
│   └── settings/        # SettingsScreen, SettingsViewModel
└── ui/theme/            # Color, Type, Theme
```

---

## Build & Testing

### Requirements
- **Android Studio** (or Gradle CLI) with **JDK 11+**
- **Android SDK 36** (`minSdk = 24`, `targetSdk = 36`)

### Run Unit Tests
```bash
gradle :app:testDebugUnitTest --tests com.example.ExampleUnitTest
```

### Build Debug APK
```bash
gradle :app:assembleDebug
```

---

<div align="center">
  <sub>Built with precision for <strong>ADEM TECH</strong> — PocketOps v1.0.0</sub>
</div>
