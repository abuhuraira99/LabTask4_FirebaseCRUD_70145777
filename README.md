<div align="center">

<img src="docs/screenshots/10_list_six_applications.png" alt="UOL Internship Tracker, live list" width="240" />

# UOL Internship Tracker

An Android app in Java where each student signs in with their own account and keeps a private list of internship applications in the Firebase Realtime Database, with full Create, Read, Update and Delete.

Mobile Application Development (CS02310), Lab Task 04, Section S
The University of Lahore, Department of Software Engineering

![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-11-007396?logo=openjdk&logoColor=white)
![Firebase BoM](https://img.shields.io/badge/Firebase%20BoM-34.18.0-FFCA28?logo=firebase&logoColor=black)
![Auth](https://img.shields.io/badge/Firebase-Auth-FFA000?logo=firebase&logoColor=white)
![Realtime Database](https://img.shields.io/badge/Firebase-Realtime%20Database-FF6F00?logo=firebase&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%20Design-3-757575?logo=materialdesign&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-9.4.1-02303A?logo=gradle&logoColor=white)
![CLO-5](https://img.shields.io/badge/CLO--5-PLO--4%20%2F%20GA--4-1D3461)

</div>

| Student | SAP ID | Section | Programme |
|---|---|---|---|
| Abu Huraira | 70145777 | S | BS Software Engineering, 7th semester, Fall 2026 |

## Contents

1. [Overview](#overview)
2. [Features](#features)
3. [Tech stack](#tech-stack)
4. [Architecture](#architecture)
5. [Data model and security rules](#data-model-and-security-rules)
6. [How each CRUD operation is written](#how-each-crud-operation-is-written)
7. [Screenshots](#screenshots)
8. [Test results](#test-results)
9. [Realtime Database and Cloud Firestore](#realtime-database-and-cloud-firestore)
10. [Project structure](#project-structure)
11. [Setup and running](#setup-and-running)
12. [Design notes](#design-notes)
13. [Lab task coverage](#lab-task-coverage)

## Overview

Most students in the 7th semester apply to several companies at once and lose track of where they applied, which interviews are coming and which offers still need a reply. UOL Internship Tracker gives every student a private list for this.

A student creates an account or logs in with Firebase Authentication. Every record they save goes to `users/<uid>/applications` in the Realtime Database, where `<uid>` comes from `getCurrentUser().getUid()` and is never typed into the code. The database rules allow a signed-in user to read and write only the node named by their own uid, so two students on the same project can never see each other's data.

The lab is split into two scenarios of the same app:

| Scenario | Screens | CRUD |
|---|---|---|
| 1. Sign in and add an application (5 marks) | `LoginActivity`, `AddEditActivity` in add mode | Create |
| 2. The live list (5 marks) | `MainActivity`, `AddEditActivity` in edit mode | Read, Update, Delete |

## Features

Sign-in and accounts

- Log in with `signInWithEmailAndPassword()` and register with `createUserWithEmailAndPassword()` from the same screen.
- `setError()` on an empty email, a malformed email and a password shorter than six characters. The errors clear as soon as the student starts typing.
- A "Remember my email" checkbox stores the address in `SharedPreferences` and fills it in on the next launch.
- A student who is already signed in skips the login screen and lands on the list.
- A Logout action in the app bar calls `signOut()` and clears the back stack, so Back cannot return to the list.

Applications

- Add an application with company, role, status (a `Spinner` with Applied, Interview, Offer and Rejected), an applied-on date chosen in a `DatePickerDialog`, and notes.
- The list is a `RecyclerView` of `MaterialCardView` cards, newest first, with a coloured status label, a monogram tinted by status, the role, the date and the notes.
- The header counts applications per status and shows whether the app is connected to Firebase right now (it listens to `.info/connected`).
- Tap a card to edit it. Only the fields that changed are sent with `updateChildren()`, so the same card changes in place.
- Long-press a card to delete it after a confirmation dialog. A Snackbar offers UNDO for six seconds and writes the same object back under the same id.
- Any change made in the Firebase Console reaches the list without a refresh.

## Tech stack

| Area | Choice |
|---|---|
| IDE and language | Android Studio (latest stable), Java 11, Empty Views Activity template |
| Build | Android Gradle Plugin 9.2.1, Gradle 9.4.1, Kotlin DSL with a version catalog |
| SDK levels | `compileSdk 36`, `targetSdk 36`, `minSdk 24` |
| Backend | Firebase BoM 34.18.0 with `firebase-auth` and `firebase-database`, google-services plugin 4.6.0 |
| Lists (Lab 7) | `androidx.recyclerview:recyclerview:1.3.2`, `MaterialCardView` |
| Interface | Material Components 1.14.0 (Material 3 theme), Inter typeface bundled in `res/font` |
| Test device | Android Emulator, Pixel 9 profile |
| Firebase project | `uol-internship-70145777`, Realtime Database in `us-central1` |

## Architecture

The app has three activities and one model class. Firebase is the only data source: no screen keeps its own copy of the data beyond what the last `onDataChange()` delivered.

```mermaid
flowchart LR
    subgraph Device["Android app"]
        L["LoginActivity<br/>(launcher)"]
        M["MainActivity<br/>live list"]
        A["AddEditActivity<br/>add / edit"]
        AD["ApplicationAdapter<br/>+ static ViewHolder"]
        SP[("SharedPreferences<br/>remembered email")]
    end
    subgraph Firebase["Firebase project uol-internship-70145777"]
        AU["Authentication<br/>Email/Password"]
        DB[("Realtime Database<br/>users/&lt;uid&gt;/applications")]
        R{{"Security rules<br/>auth.uid === $uid"}}
    end

    L -- "signIn / createUser" --> AU
    L <--> SP
    L -- "signed in" --> M
    M -- "addValueEventListener()" --> DB
    M --> AD
    M -- "putExtra(APP_ID)" --> A
    M -- "removeValue() / setValue() for UNDO" --> DB
    A -- "push().getKey() + setValue()" --> DB
    A -- "updateChildren(map)" --> DB
    DB --- R
    AU -. "uid" .-> R
```

### Flow of one record

```mermaid
sequenceDiagram
    actor S as Student
    participant L as LoginActivity
    participant M as MainActivity
    participant A as AddEditActivity
    participant F as Realtime Database

    S->>L: email + password
    L->>L: setError() checks
    L->>F: signInWithEmailAndPassword()
    L->>M: start, uid known
    M->>F: addValueEventListener(users/uid/applications)
    F-->>M: onDataChange(snapshot)
    S->>A: Add Application
    A->>F: id = push().getKey(); child(id).setValue(app)
    F-->>M: onDataChange(): new card on top
    S->>A: tap card (APP_ID extra)
    A->>F: child(id).updateChildren(changed fields)
    F-->>M: onDataChange(): same card changes
    S->>M: long-press, Delete
    M->>F: child(id).removeValue()
    F-->>M: onDataChange(): card disappears
    S->>M: UNDO
    M->>F: child(id).setValue(same object)
    F-->>M: onDataChange(): card returns
```

### Screen navigation

```mermaid
stateDiagram-v2
    [*] --> Login
    Login --> List: log in / create account
    Login --> List: already signed in
    List --> AddEdit: Add Application
    List --> AddEdit: tap card (edit mode)
    AddEdit --> List: save or back
    List --> DeleteDialog: long-press card
    DeleteDialog --> List: Cancel / Delete (+ UNDO Snackbar)
    List --> Login: Logout (signOut)
```

## Data model and security rules

`InternshipApplication` has private `String` fields `id`, `company`, `role`, `status`, `appliedOn` and `notes`, a public no-argument constructor that Firebase needs for `getValue(InternshipApplication.class)`, a constructor that sets every field, and a getter and setter for each. The date is stored as `yyyy-MM-dd` so it sorts and parses reliably, and the card shows it as `18 Nov 2026`.

```text
users
├── 9pwjDrMRgabahdrzmIbAZObIorK2          student 1 (iamabuhuraira7@gmail.com)
│   └── applications
│       └── -P8ORTHORc5lLZmakmaR
│           ├── appliedOn: "2026-11-18"
│           ├── company:   "Systems Limited"
│           ├── id:        "-P8ORTHORc5lLZmakmaR"
│           ├── notes:     "Online test on 2 Dec"
│           ├── role:      "Associate Software Engineer Intern"
│           └── status:    "Interview"
└── q5Yx8pTKWPb9ohlrjdb9frmKjfZ2          student 2 (second test account)
    └── applications
        └── ...
```

The published rules are kept in [`database.rules.json`](database.rules.json):

```json
{
  "rules": {
    "users": {
      "$uid": {
        ".read": "auth != null && auth.uid === $uid",
        ".write": "auth != null && auth.uid === $uid"
      }
    }
  }
}
```

There is no rule at the root or at `users`, so nobody can list all users. Database URL: `https://uol-internship-70145777-default-rtdb.firebaseio.com`

## How each CRUD operation is written

| Operation | Where | Call |
|---|---|---|
| Create | `AddEditActivity.create()` | `String id = ref.push().getKey();` then `ref.child(id).setValue(app)` with a Toast and `finish()` on success |
| Read | `MainActivity.attachReadListener()` | `ref.addValueEventListener(...)`; `onDataChange()` clears the list, adds each child with `getValue(InternshipApplication.class)`, reverses it and notifies the adapter; removed in `onDestroy()` |
| Update | `AddEditActivity.update()` | `ref.child(id).updateChildren(map)` where the map holds only the fields that differ from the loaded record |
| Delete | `MainActivity.delete()` | `ref.child(id).removeValue()`, then UNDO calls `ref.child(id).setValue(application)` |

Here `ref` is `FirebaseDatabase.getInstance().getReference("users").child(uid).child("applications")`.

## Screenshots

All screenshots come from the Pixel 9 emulator and the Firebase Console during the tests described below. Each one is in [`docs/screenshots`](docs/screenshots).

### Firebase setup (Scenario 1, step 1)

| Project with the Android app | Email/Password enabled | Per-user rules published |
|---|---|---|
| <img src="docs/screenshots/01_firebase_project_android_app.png" width="300"/> | <img src="docs/screenshots/02_auth_email_password_enabled.png" width="300"/> | <img src="docs/screenshots/03_rules_published.png" width="300"/> |

### Login and Create (Scenario 1, steps 2 to 4)

| setError() on login | New account, empty list | Create refused without company and role |
|---|---|---|
| <img src="docs/screenshots/04_login_seterror.png" width="220"/> | <img src="docs/screenshots/05_account1_empty_list.png" width="220"/> | <img src="docs/screenshots/06_add_validation.png" width="220"/> |

| DatePickerDialog | Filled Add form | Saved, Toast shown |
|---|---|---|
| <img src="docs/screenshots/07_datepicker_dialog.png" width="220"/> | <img src="docs/screenshots/08_add_form_filled.png" width="220"/> | <img src="docs/screenshots/09_create_toast.png" width="220"/> |

### Create and rules test (Scenario 1, step 5)

| Six applications | Rest of the list | Email remembered after Logout |
|---|---|---|
| <img src="docs/screenshots/10_list_six_applications.png" width="220"/> | <img src="docs/screenshots/11_list_six_applications_scrolled.png" width="220"/> | <img src="docs/screenshots/12_logout_remembered_email.png" width="220"/> |

| Second account, empty list | Second account's own record |
|---|---|
| <img src="docs/screenshots/13_account2_empty_list.png" width="220"/> | <img src="docs/screenshots/14_account2_own_application.png" width="220"/> |

| Two accounts in Authentication | users tree with both uids |
|---|---|
| <img src="docs/screenshots/15_auth_users_two_accounts.png" width="420"/> | <img src="docs/screenshots/16_console_users_two_uids.png" width="420"/> |

| One record's fields | Rules Playground: student 2 reads student 1, denied |
|---|---|
| <img src="docs/screenshots/17_console_record_fields.png" width="420"/> | <img src="docs/screenshots/18_rules_playground_denied.png" width="420"/> |

| Denied on line 5 (`.read`) | Control: student 1 reads own node, allowed |
|---|---|
| <img src="docs/screenshots/19_rules_playground_result_details.png" width="420"/> | <img src="docs/screenshots/20_rules_playground_allowed_owner.png" width="420"/> |

### Update (Scenario 2, step 3)

| Edit Application, filled from Firebase | Status Spinner | Changed fields |
|---|---|---|
| <img src="docs/screenshots/22_edit_application_screen.png" width="220"/> | <img src="docs/screenshots/23_status_spinner_open.png" width="220"/> | <img src="docs/screenshots/24_edit_changed_fields.png" width="220"/> |

| Same card changed in place | Console after the update |
|---|---|
| <img src="docs/screenshots/25_update_card_changed_in_place.png" width="220"/> | <img src="docs/screenshots/26_console_after_update.png" width="460"/> |

### Live Read from a Console edit (Scenario 2, step 5a)

| Before (Jazz: Interview) | Editing status in the Console | After, with no tap (Jazz: Offer) |
|---|---|---|
| <img src="docs/screenshots/27_live_before_console_edit.png" width="220"/> | <img src="docs/screenshots/28_console_editing_status.png" width="380"/> | <img src="docs/screenshots/29_live_after_console_edit.png" width="220"/> |

### Delete with UNDO (Scenario 2, step 4)

| Confirmation dialog | Snackbar with UNDO | Restored by UNDO |
|---|---|---|
| <img src="docs/screenshots/30_delete_confirmation_dialog.png" width="220"/> | <img src="docs/screenshots/31_undo_snackbar.png" width="220"/> | <img src="docs/screenshots/32_after_undo_restored.png" width="220"/> |

| Console after UNDO, same id | Console after a delete (NetSol key gone) |
|---|---|
| <img src="docs/screenshots/33_console_after_undo_same_id.png" width="420"/> | <img src="docs/screenshots/34_console_after_delete.png" width="420"/> |

## Test results

| # | Test | Expected | Result |
|---|---|---|---|
| 1 | Log in with an empty email and a 3-character password | Both fields show `setError()` | Passed |
| 2 | Create account 1, then add six applications with four statuses | Six cards, newest first, counts 2/2/1/1 | Passed |
| 3 | Save with an empty company and role | Both fields refused with `setError()` | Passed |
| 4 | Log out | Back on Login, email filled in from `SharedPreferences` | Passed |
| 5 | Create account 2 | Empty list, "No applications yet" | Passed |
| 6 | Console tree | `users` holds two uids, each with its own `applications` | Passed |
| 7 | Rules Playground, uid 2 reads `/users/<uid 1>/applications` | Denied on line 5 | Passed |
| 8 | Rules Playground, uid 1 reads its own node | Allowed | Passed |
| 9 | Relaunch while signed in | Opens `MainActivity` directly | Passed |
| 10 | Edit Arbisoft: status Applied to Interview, new notes | Same card changes, count stays 6, same id in Console | Passed |
| 11 | Change Jazz status in the Console | Card turns Offer with no tap | Passed |
| 12 | Long-press NetSol, Delete | Dialog, card removed, key gone in Console | Passed |
| 13 | Delete Arbisoft, tap UNDO | Card back, same push key and fields in Console | Passed |

The first UNDO attempt during testing missed because Material's `LENGTH_LONG` hides the Snackbar after 2.75 seconds. The Snackbar now stays for six seconds (commit `Keep the UNDO Snackbar on screen for six seconds`).

## Realtime Database and Cloud Firestore

The same four operations written for Cloud Firestore (Labs 10 and 12), with the user's applications as a subcollection:

| Operation | Realtime Database (this app) | Cloud Firestore |
|---|---|---|
| Reference | `db.getReference("users").child(uid).child("applications")` | `fs.collection("users").document(uid).collection("applications")` |
| Create | `String id = ref.push().getKey(); ref.child(id).setValue(app);` | `DocumentReference d = col.document(); app.setId(d.getId()); d.set(app);` or `col.add(app)` |
| Read (live) | `ref.addValueEventListener(listener)`, then `snapshot.getChildren()` and `child.getValue(InternshipApplication.class)` | `col.orderBy("appliedOn", DESCENDING).addSnapshotListener((qs, e) -> ...)`, then `qs.toObjects(InternshipApplication.class)` |
| Update | `ref.child(id).updateChildren(map)` | `col.document(id).update(map)` |
| Delete | `ref.child(id).removeValue()` | `col.document(id).delete()` |
| UNDO | `ref.child(id).setValue(app)` | `col.document(id).set(app)` |
| Stop listening | `ref.removeEventListener(listener)` | `registration.remove()` on the `ListenerRegistration` |
| Rules | JSON, `auth.uid === $uid` on `users/$uid` | `match /users/{uid}/{document=**} { allow read, write: if request.auth.uid == uid; }` |

The Realtime Database suits this app because each student's data is one small JSON tree that is always read whole. One `addValueEventListener()` on `users/<uid>/applications` returns the full list on every change with very low latency, and push keys already sort by time, so newest first needs no query or index. Firestore's strengths are compound queries across large collections and per-document billing, and this app needs neither.

## Project structure

```text
LabTask4_FirebaseCRUD_70145777/
├── app/
│   ├── build.gradle.kts                Firebase BoM, auth, database, RecyclerView, Material
│   ├── google-services.json            Firebase config (kept out of Git by .gitignore)
│   └── src/main/
│       ├── AndroidManifest.xml         INTERNET permission, LoginActivity as launcher
│       ├── java/com/uol/internshiptracker/
│       │   ├── InternshipApplication.java   Model: six String fields, both constructors, getters and setters
│       │   ├── LoginActivity.java           Log in, create account, setError(), remembered email, skip when signed in
│       │   ├── MainActivity.java            Live Read, empty state, status counts, delete with UNDO, Logout
│       │   ├── AddEditActivity.java         Create with push()/setValue(), Update with updateChildren()
│       │   ├── ApplicationAdapter.java      RecyclerView adapter with a static ViewHolder and its listeners
│       │   └── Ui.java                      Status colours, date formatting, window insets
│       └── res/
│           ├── layout/                 activity_login, activity_main, activity_add_edit, item_application, Spinner rows
│           ├── values/                 colors, strings (with the status array), Material 3 theme and type scale
│           ├── drawable/               vector icons, card and header shapes, adaptive launcher icon
│           ├── menu/menu_main.xml      Logout action
│           └── font/                   Inter (regular, medium, semibold, bold)
├── docs/screenshots/                   35 screenshots from the emulator and the Firebase Console
├── database.rules.json                 The published per-user rules
├── build.gradle.kts, settings.gradle.kts, gradle/libs.versions.toml
└── README.md
```

## Setup and running

1. Clone the repository and open the folder in Android Studio.
2. Create a Firebase project, add an Android app with the package name `com.uol.internshiptracker`, and download `google-services.json` into `app/`. The file is in `.gitignore`, so the repository does not include it.
3. In Authentication, enable the Email/Password provider.
4. Create a Realtime Database and publish the rules from `database.rules.json`.
5. Run the `app` configuration on an emulator or a device with internet access.
6. Tap Create account with any email and a password of six or more characters, then add applications from the list.

Command line build:

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Design notes

The interface follows Material 3 with a UOL navy brand colour and the Inter typeface. A few decisions came from usability rules rather than looks:

- Every status has its own tonal colour pair (blue, amber, green, red) and its name is always written on the label, so colour is never the only signal.
- Touch targets are at least 48 dp, including the "Create account" link and the checkbox row.
- Errors appear next to the field that caused them and disappear as soon as the student edits it.
- Deleting asks first and can be undone, and the undo window is long enough to react to.
- The Save button sits in a bar above the keyboard, so it stays reachable on a long form.
- The applied-on date is picked rather than typed, and future dates are disabled.
- The FAB shrinks to an icon while scrolling down so it covers less of the list.
- Each card has a content description for TalkBack (company, role and status).

## Lab task coverage

| Lab requirement | Where it is met |
|---|---|
| S1.1 Firebase, Email/Password, Realtime Database, BoM, INTERNET, per-user rules | `app/build.gradle.kts`, `AndroidManifest.xml`, `database.rules.json`, screenshots 01 to 03 |
| S1.2 LoginActivity with both Firebase calls, setError(), remembered email, signed-in skip | `LoginActivity.java`, screenshots 04, 12, 21 |
| S1.3 Model class, AddEditActivity with EditTexts, Spinner and DatePickerDialog | `InternshipApplication.java`, `activity_add_edit.xml`, screenshots 07, 08, 23 |
| S1.4 Create with push().getKey() and setValue(), Toast and finish() | `AddEditActivity.create()`, screenshots 06, 09 |
| S1.5 Six records, second account empty, two uids, Rules Playground denied | screenshots 10, 11, 13 to 20 |
| S2.1 item_application.xml with MaterialCardView, adapter with static ViewHolder | `item_application.xml`, `ApplicationAdapter.java` |
| S2.2 Live Read, newest first, empty message, listener removed in onDestroy() | `MainActivity.attachReadListener()`, `onDestroy()`, screenshots 05, 10 |
| S2.3 Update through an Intent extra and updateChildren() | `AddEditActivity.update()`, screenshots 22 to 26 |
| S2.4 Delete with AlertDialog, removeValue() and UNDO | `MainActivity.delete()`, screenshots 30 to 33 |
| S2.5 Console edit seen live, Console after update and delete, Logout, Firestore table | screenshots 26 to 29 and 34, `menu_main.xml`, the comparison above |
