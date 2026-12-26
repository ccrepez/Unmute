# Unmute

Live captions for the lecture hall, built for deaf and hard-of-hearing students (and anyone sitting too far from the speaker).

The lecturer's phone listens, turns speech into text, and pushes every finished sentence to the students' phones through Firestore, usually within a second or two. Students read along as one running paragraph instead of a chat log, and if something doesn't make sense they can type a question to the lecturer without having to raise a hand or speak up. When the class ends, the transcript and the questions get sent to Gemini, which cleans up the punctuation and writes a short set of lecture notes.

We're building this for the Visual Programming course (semester 3) at Universitas Ciputra.

## What it does

**For students**
- Join a class with a 6-letter code from the lecturer.
- Open the live session and read captions as a single paragraph that keeps growing. The newest line stays pinned at the bottom of the screen, so your eyes don't have to hunt for it.
- Scroll up to reread something; auto-scroll pauses and a "Kembali ke live" button brings you back.
- Make the text bigger or smaller with A− / A+, or switch to a black-and-yellow high contrast mode.
- Send a question to the lecturer from the bottom of the caption screen, then open it to read the lecturer's spoken answer as a chat thread.
- Follow one live session at a time; opening a second one asks whether to go back or switch.
- After the lecturer closes the session, the screen tells you the notes are being prepared and links straight to them.

**For lecturers**
- Create a class and share the join code.
- Start a session; the phone keeps the mic on and restarts Android's `SpeechRecognizer` whenever it stops on silence (it does that a lot).
- See incoming questions with a counter. Press **Jawab**, talk, then **Selesai menjawab**: what you said is sent to the student as the answer. You can also just mark a question as answered.

**After class**
- A summary, key points, terms with short definitions, and any assignments or announcements the lecturer mentioned.
- The full transcript with search, plus the list of questions students asked. Spoken answers appear in the transcript right after their question.
- If Gemini fails, you still get the plain transcript.

Some of this is still in progress. The branch plan lives in the team docs, and `develop` is always ahead of `main`.

## How it fits together

```
Lecturer phone ──speech──▶ SpeechRecognizer ──▶ Firestore  sessions/{id}/captions
                                                    │
Student phone  ◀──────── snapshot listener ─────────┘
Student phone  ──question──▶ Firestore  sessions/{id}/questions ──▶ Lecturer phone

End session ──▶ Express API ──▶ reads Firestore ──▶ Gemini ──▶ PostgreSQL (session_notes)
```

Firestore handles everything that has to show up in real time: captions, the in-progress `liveText`, and questions. The Express API owns the slower stuff (users, classes, enrollments, session history, the question recap, and the AI notes), stored in PostgreSQL through Prisma. Firebase Authentication handles login, and the API checks each request's Firebase ID token with `firebase-admin`.

## Stack

| Part | What we used |
| --- | --- |
| Android app | Kotlin, Jetpack Compose (Material 3), Navigation Compose, ViewModel + StateFlow, Retrofit, OkHttp |
| Realtime | Cloud Firestore |
| Auth | Firebase Authentication (email + password) |
| Backend | Node.js, Express 5, TypeScript, Prisma |
| Database | PostgreSQL |
| AI notes | Gemini API (called from the server only) |

## Repo layout

```
UnmuteApp/   Android project (open this folder in Android Studio)
backend/     Express + Prisma API
docs/api/    API docs: users, sessions, questions
```

The Android app follows MVVM. Under `UnmuteApp/app/src/main/java/com/unmute/app/`:

```
data/         Retrofit services and repositories (Firestore, SharedPreferences)
model/        data classes
viewmodel/    screen state and logic
ui/           Compose screens, one folder per feature
navigation/   routes
util/         speech captioner and small text helpers
```

The app draws every screen 411 dp wide at the default font size (see `MainActivity`), so the layout looks the same on all phones. It does not follow the phone's font size setting; the caption screen has its own A− / A+.

## Running it locally

You'll need Android Studio, JDK 21, Node.js LTS, and PostgreSQL. The Firebase config files aren't in the repo, so ask the team for them.

**Backend**

```bash
cd backend
npm install
cp .env.example .env
```

Fill in `DATABASE_URL` and `FIREBASE_SERVICE_ACCOUNT_PATH` in `.env` and put the `*firebase-adminsdk*.json` file inside `backend/`. Then:

```bash
npx prisma migrate dev
npm run dev
```

The API runs at `http://localhost:3000/api`. More detail in [backend/README.md](backend/README.md).

**Android**

1. Drop `google-services.json` into `UnmuteApp/app/`.
2. Open `UnmuteApp/` in Android Studio and let Gradle sync.
3. On the emulator the app talks to `http://10.0.2.2:3000/api/` by default and needs no setup.
4. Run the `app` configuration.

**Real phone over USB**

Turn on USB debugging, add `api.baseUrl=http://localhost:3000/api/` to `UnmuteApp/local.properties`, sync Gradle, then forward the backend port:

```bash
adb -d reverse tcp:3000 tcp:3000
```

Run the command again after unplugging the cable or restarting the phone. With that `baseUrl`, an emulator running next to the phone needs `adb -e reverse tcp:3000 tcp:3000` as well.

Speech recognition behaves much better on a real Android phone than on the emulator, so test the lecturer side on a device if you can.

## Things to know

- Firestore rules must allow signed-in users (`allow read, write: if request.auth != null;`). Test mode rules expire after 30 days, after which the app shows "Missing or insufficient permissions". A real release would need stricter rules.
- `.env`, the service account JSON and `google-services.json` are git-ignored on purpose; please keep them that way.
- `SpeechRecognizer` decides a sentence is over when the speaker pauses, not when they hit a period. A lecturer who pauses a lot produces many short caption chunks, which is why students see one joined paragraph instead of separate bubbles.

## Team

- **Christa**: lecturer session screen, speech recognition, session start/end API
- **Marsha**: live caption screen, asking the lecturer, question recap API
- **Ina**: login, classes, home and class pages, AI lecture notes
