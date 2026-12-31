<div align="center">

# 🎓 ClassConnect

### A Google Classroom–inspired Learning Management System for Android os

*Create classrooms. Share knowledge. Submit, grade, and never miss a deadline.*

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Backend-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)
![Material](https://img.shields.io/badge/Material%20Design-3-757575?style=for-the-badge&logo=materialdesign&logoColor=white)

![minSdk](https://img.shields.io/badge/minSdk-24-blue?style=flat-square)
![targetSdk](https://img.shields.io/badge/targetSdk-35-blue?style=flat-square)
![Tests](https://img.shields.io/badge/unit%20tests-4%2F4%20passing-brightgreen?style=flat-square)
![Activities](https://img.shields.io/badge/screens-16-purple?style=flat-square)

[✨ Features](#-features) · [🏗 Architecture](#-architecture) · [🚀 Quick Start](#-quick-start) · [🧪 Demo Mode](#-try-it-in-60-seconds-demo-mode) · [🗄 Data Model](#-data-model) · [☁️ Cloud Functions](#️-cloud-functions--reminders) · [🗺 Roadmap](#-roadmap)

</div>

---

## 📖 About

**ClassConnect** is a full-featured Android LMS built for the Mobile Application Development (MAD) courses. Teachers creates classrooms and post announcements, materials, and assignments. Students join with a 6-character code, submit work, chat privately with their teacher, and schedule reminders that arrive even when the app is closed.

What makes it different: a **dual-mode architecture** lets you run the entire app against **live Firebase** *or* a **fully offline mock backend**, with a single boolean flip. No Firebase account is needed to explore it.

---

## ✨ Features

| 👩‍🏫 For Teachers | 🧑‍🎓 For Students | 🔧 Under the Hood |
|---|---|---|
| Create classrooms with auto-generated join codes | Join classes with a 6-char code | Dual-mode backend (Firebase / Mock) |
| Post announcements & upload materials | Browse Stream, Classwork & People tabs | Role-based Firestore security rules |
| Create assignments with due date **and** time | Submit files before the deadline | Cloud Function email reminders |
| Review submissions, grade, give feedback | Late turn-ins auto-flagged `TURNED_IN_LATE` | WorkManager local notification fallback |
| 1-on-1 private chat with any student | 1-on-1 private chat with the teacher | Real-time chat via Firestore |
| Track class members | Custom profile picture upload | ViewBinding + Material Design 3 |

<details>
<summary><b>📂 Click to expand the full feature breakdown</b></summary>

### 🔐 Authentication
- Email/password login with **auto-login** and **password reset**
- Registration with **Teacher / Student** role selection
- Demo quick-fill buttons on the login screen

### 🏫 Classrooms
- Create and join classrooms
- Detail view with three tabs: **Stream**, **Classwork**, **People**
- Private chat button appears on the Teacher row (for students) and on Student rows (for teachers)

### 📝 Assignments & Grading
- `DatePickerDialog` + `MaterialTimePicker` (defaults to **23:59**)
- Past-due indicator and **late submission detection**
- Submission statuses: `submitted` · `TURNED_IN_LATE` · `graded` · `returned` · `missing`
- Teacher grading screen with marks and feedback

### ⏰ Smart Reminders
- Students pick any assignment across all enrolled classes
- Chained date picker (past dates blocked) → time picker → future-timestamp validation
- Saved to Firestore **and** scheduled locally with WorkManager

### 👤 Profile
- Tap the circular avatar to upload a photo (Glide `circleCrop()` → Firebase Storage `profile_pictures/{uid}.jpg`)
- Demo data reset and sign out

### 🏠 Dashboards
- Search bar, GCR-style course cards, upcoming deadlines, FAB
- Bottom navigation: **Classes / To-do / Profile**

</details>

---

## 🏗 Architecture

ClassConnect uses a **Facade / Repository pattern**. Every screen talks to a single class, `FirebaseRepository`, which decides at runtime where the data comes from.

```mermaid
flowchart LR
    UI["📱 Activities & Adapters<br/>(16 screens · 7 adapters)"] --> R{{"FirebaseRepository<br/>(Singleton Facade)"}}
    R -- "DEMO_MODE = false" --> FB["☁️ Firebase<br/>Auth · Firestore · Storage"]
    R -- "DEMO_MODE = true" --> M["🧪 MockDataManager<br/>ConcurrentHashMaps + Gson"]
    M --> J[("classconnect_demo_store.json")]
    FB --> CF["⚙️ Cloud Function<br/>sendDueAssignmentReminders"]
    CF --> E["📧 Email via Nodemailer"]
    UI --> W["⏱ WorkManager<br/>ReminderWorker"]
    W --> N["🔔 Local Notification"]
```

> 💡 **Master switch:** `app/src/main/java/com/example/classconnect/utils/AppConfig.java`
> ```java
> public static final boolean DEMO_MODE = false; // true = offline mock, false = live Firebase
> ```

### 🧰 Tech Stack

| Layer | Technology |
|---|---|
| Language / UI | Java 17 · XML · ViewBinding · Material Design 3 `1.12.0` |
| AndroidX | AppCompat `1.7.0` · ConstraintLayout `2.1.4` · RecyclerView `1.3.2` · CardView · SwipeRefreshLayout · WorkManager `2.9.1` |
| Backend | Firebase BoM `33.1.2` → Auth · Firestore · Storage · Messaging |
| Media / JSON | Glide `4.16.0` · Gson `2.11.0` |
| Serverless | Firebase Cloud Functions v2 (Node 20) · Nodemailer |
| Testing | JUnit `4.13.2` · AndroidX Test `1.2.1` · Espresso `3.6.1` |

---

## 🚀 Quick Start

### Prerequisites
- Android Studio (latest stable) with **JDK 17**
- Android SDK 35
- *(Optional, for live mode)* a Firebase project

### 1️⃣ Clone
```bash
git clone https://github.com/jawahar-prasad/MAD-project.git
cd MAD-project
```

### 2️⃣ Choose your mode

<details>
<summary><b>🧪 Option A: Demo Mode (no setup, works offline)</b></summary>

1. Open `utils/AppConfig.java`
2. Set `DEMO_MODE = true`
3. Hit **Run ▶️**

You still need a placeholder `google-services.json` for the Gradle plugin to build.

</details>

<details>
<summary><b>☁️ Option B: Live Firebase Mode</b></summary>

1. Create a Firebase project and enable **Authentication (Email/Password)**, **Firestore**, and **Storage**.
2. Download `google-services.json` and place it in `app/` (it is gitignored).
3. Keep `DEMO_MODE = false`.
4. Deploy rules and indexes:
   ```bash
   firebase deploy --only firestore:rules,firestore:indexes
   ```
5. Run the app.

</details>

### 3️⃣ Build & test
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
✅ `ClassConnectUnitTest` — 4/4 passing

---

## 🧪 Try It in 60 Seconds (Demo Mode)

Use these pre-seeded accounts (tap the quick-fill on the login screen):

| Role | Name | Email | Password |
|---|---|---|---|
| 👩‍🏫 Teacher | Prof. Priya Sharma | `teacher@classconnect.edu` | `password123` |
| 🧑‍🎓 Student | Arjun Patel | `student@classconnect.edu` | `password123` |
| 🧑‍🎓 Student | Neha Gupta | `neha@classconnect.edu` | `password123` |

**Suggested walkthrough**
1. Log in as **Teacher** → open a class → create an assignment.
2. Log out → log in as **Arjun** → submit it (try after the due date to see `TURNED_IN_LATE`).
3. Back as **Teacher** → grade the submission.
4. As **Arjun** → Profile → **Reminders** → schedule one and watch the notification arrive.
5. Open **People** tab and start a private chat.

> State persists to `filesDir/classconnect_demo_store.json`. Use **Reset demo data** in Profile to start fresh.

---

## 🗄 Data Model

```mermaid
erDiagram
    USER ||--o{ CLASSROOM : "teaches"
    CLASSROOM ||--o{ CLASSROOM_MEMBER : "has"
    USER ||--o{ CLASSROOM_MEMBER : "joins"
    CLASSROOM ||--o{ ANNOUNCEMENT : "posts"
    CLASSROOM ||--o{ LEARNING_MATERIAL : "shares"
    CLASSROOM ||--o{ ASSIGNMENT : "assigns"
    ASSIGNMENT ||--o{ SUBMISSION : "receives"
    USER ||--o{ SUBMISSION : "submits"
    USER ||--o{ REMINDER : "schedules"
    ASSIGNMENT ||--o{ REMINDER : "for"
    CLASSROOM ||--o{ DIRECT_MESSAGE : "threads"
```

<details>
<summary><b>📋 Firestore collections reference (9 collections)</b></summary>

| Collection | Model | Key fields |
|---|---|---|
| `users` | `User` | `userId`, `fullName`, `email`, `role` (`teacher`/`student`), `profilePicUrl`, `createdAt` |
| `classrooms` | `Classroom` | `classroomId`, `classroomName`, `subject`, `section`, `room`, `teacherId`, `classroomCode`, `studentIds` |
| `classroom_members` | `ClassroomMember` | `membershipId`, `classroomId`, `studentId`, `status`, `joinedAt` |
| `announcements` | `Announcement` | `announcementId`, `classroomId`, `teacherId`, `title`, `message`, `createdAt` |
| `learning_materials` | `LearningMaterial` | `materialId`, `classroomId`, `title`, `fileUrl`, `fileType`, `uploadedAt` |
| `assignments` | `Assignment` | `assignmentId`, `classroomId`, `title`, `instructions`, `attachmentUrls`, `totalMarks`, `dueDate` |
| `submissions` | `Submission` | `submissionId`, `assignmentId`, `studentId`, `submissionStatus`, `marks`, `feedback`, `gradedAt` |
| `direct_messages` | `DirectMessage` | `threadId` (`classroomId_studentId_teacherId`), `senderId`, `receiverId`, `text`, `timestamp` |
| `reminders` | `Reminder` | `studentId`, `assignmentId`, `reminderTime`, `status` (`pending`/`sent`/`cancelled`), `sentAt` |

</details>

---

## ☁️ Cloud Functions & Reminders

Reminders use a **two-layer delivery system** so students are notified either way:

| Layer | Mechanism | Delivers |
|---|---|---|
| 🥇 Server | Cloud Function `sendDueAssignmentReminders` runs **every minute**, finds `pending` reminders where `reminderTime <= now`, sends an email via Nodemailer, then marks them `sent` | 📧 Email |
| 🥈 Local | `ReminderWorker` (WorkManager `OneTimeWorkRequest` with initial delay) | 🔔 Push-style notification (Android 8+ channels, Android 13+ permission handled) |

A composite index on `reminders (status ↑, reminderTime ↑)` powers the query.

<details>
<summary><b>🚀 Deploy the Cloud Function</b></summary>

> Requires the Firebase **Blaze** plan (v2 scheduler).

```bash
cd functions
cp .env.example .env        # then fill in your SMTP credentials
npm install
cd ..
firebase deploy --only firestore:rules,firestore:indexes,functions
```

`functions/.env` variables: `SMTP_HOST`, `SMTP_PORT`, `SMTP_SECURE`, `SMTP_USER`, `SMTP_PASS`, `SMTP_FROM`

</details>

---

## 🔒 Security

Firestore rules enforce **role-based access** and **strict schema validation** on all 9 collections. Highlights for `reminders`:

- ✅ Only the owning student can read or cancel their reminders
- ✅ Only users with the `student` role can create, and only with `status == 'pending'`
- ⛔ Clients cannot forge a `sent` status

---

## 📁 Project Structure

```text
MAD-project/
├── app/src/main/java/com/example/classconnect/
│   ├── adapters/        # 7 RecyclerView adapters
│   ├── data/
│   │   ├── model/       # User, Classroom, Assignment, Submission, ...
│   │   └── repository/  # FirebaseRepository (facade) + MockDataManager
│   ├── ui/              # 16 Activities
│   ├── utils/           # AppConfig, Constants
│   └── worker/          # ReminderWorker
├── functions/           # Firebase Cloud Functions (Node 20)
├── firestore.rules
├── firestore.indexes.json
└── firebase.json
```

---

## 📸 Screenshots

> *Add your screenshots to a `/screenshots` folder and uncomment below.*

<!--
<p align="center">
  <img src="screenshots/login.png" width="22%" />
  <img src="screenshots/dashboard.png" width="22%" />
  <img src="screenshots/classroom.png" width="22%" />
  <img src="screenshots/grading.png" width="22%" />
</p>
-->
<img width="367" height="787" alt="Screenshot 2026-12-03 123108" src="https://github.com/user-attachments/assets/e202dd1e-33dd-45bc-a453-14d1933e0940" />
<img width="382" height="790" alt="Screenshot 2026-12-03 123213" src="https://github.com/user-attachments/assets/a711ec13-be09-4ef2-aabe-965750ddb272" />
<img width="380" height="792" alt="Screenshot 2026-12-03 123356" src="https://github.com/user-attachments/assets/87f32cd1-61cc-405d-a132-07048d66c5e3" />
<img width="346" height="742" alt="Screenshot 2026-12-03 123015" src="https://github.com/user-attachments/assets/ec255bff-2d25-408c-a1ee-cb04f9c25c6a" />


---

## ✅ Status

- [x] Build & unit tests passing
- [x] Verified on `Pixel_10a` emulator (role separation, reminders, WorkManager, People tab, private chat)
- [ ] Live Cloud Function deployment (pending SMTP setup + Blaze plan)

## 🗺 Roadmap

- [ ] Push notifications via Firebase Cloud Messaging
- [ ] Comments on announcements and assignments
- [ ] Rubric-based grading
- [ ] Dark theme polish
- [ ] Instrumented UI tests with Espresso

---

## 🤝 Contributing

1. Fork the repo
2. Create a branch: `git checkout -b feature/amazing-feature`
3. Commit: `git commit -m "Add amazing feature"`
4. Push and open a Pull Request

## 📄 License

Add your license here (e.g., MIT). See `LICENSE` for details.

## 👤 Author

**Jawahar Prasad** · [@jawahar-prasad](https://github.com/jawahar-prasad)

<div align="center">

⭐ *If you found this project useful, consider giving it a star!* ⭐

</div>
