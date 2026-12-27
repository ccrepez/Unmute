# ERD dan Struktur Data Unmute

Unmute memakai dua penyimpanan data:
1. PostgreSQL (lewat Prisma) untuk data permanen: pengguna, kelas, pendaftaran mahasiswa, riwayat sesi, rekap pertanyaan, dan catatan kuliah AI.
2. Cloud Firestore (Firebase) untuk data real-time selama sesi kuliah berjalan, yaitu caption live dan pertanyaan masuk tanpa perlu refresh.

---

## 1. ERD PostgreSQL (6 Tabel)

```mermaid
erDiagram
    users ||--o{ classrooms : "mengajar (lecturer_id)"
    users ||--o{ enrollments : "terdaftar (user_id)"
    classrooms ||--o{ enrollments : "diikuti (classroom_id)"
    classrooms ||--o{ sessions : "memiliki (classroom_id)"
    sessions ||--o| session_notes : "menghasilkan (session_id)"
    sessions ||--o{ session_questions : "memiliki (session_id)"
    users ||--o{ session_questions : "bertanya (student_id)"

    users {
        uuid id PK
        string name
        string email UK
        string firebase_uid UK
        Role role "DOSEN | MAHASISWA"
        datetime created_at
    }

    classrooms {
        uuid id PK
        string name
        string course_code
        string join_code UK
        uuid lecturer_id FK
    }

    enrollments {
        uuid classroom_id PK,FK
        uuid user_id PK,FK
        datetime joined_at
    }

    sessions {
        uuid id PK
        uuid classroom_id FK
        string title
        SessionStatus status "LIVE | ENDED"
        datetime started_at
        datetime ended_at "nullable"
    }

    session_notes {
        uuid id PK
        uuid session_id UK,FK
        string transcript
        json summary "nullable"
        NoteStatus status "PROCESSING | READY | FAILED"
        datetime created_at
    }

    session_questions {
        uuid id PK
        uuid session_id FK
        uuid student_id FK
        string text
        boolean is_answered
        string answer_text "nullable"
        datetime created_at
    }
```

### Ringkasan Relasi dan Aturan Delete

- `users` -> `classrooms` (1 : N): satu dosen (`lecturer_id`) bisa mengajar banyak kelas.
- `users` <-> `classrooms` lewat `enrollments` (M : N): mahasiswa bisa ikut banyak kelas, dan satu kelas diikuti banyak mahasiswa. Primary key gabungan `(classroom_id, user_id)` mencegah pendaftaran ganda.
- `classrooms` -> `sessions` (1 : N): satu kelas punya banyak sesi kuliah.
- `sessions` -> `session_notes` (1 : 1): satu sesi punya maksimal satu catatan AI (`session_id` bersifat `UNIQUE`).
- `sessions` -> `session_questions` (1 : N): satu sesi bisa punya banyak pertanyaan mahasiswa.
- `users` -> `session_questions` (1 : N): satu mahasiswa (`student_id`) bisa mengirim banyak pertanyaan.
- Cascade Delete (`ON DELETE CASCADE`): menghapus kelas otomatis menghapus data `enrollments`, `sessions`, `session_notes`, dan `session_questions` di bawahnya.

### Enum PostgreSQL

- `Role`: `DOSEN`, `MAHASISWA`
- `SessionStatus`: `LIVE`, `ENDED`
- `NoteStatus`: `PROCESSING`, `READY`, `FAILED`

---

## 2. Struktur Cloud Firestore (Data Real-Time)

Selama sesi kuliah berstatus `LIVE`, aplikasi Android menulis dan membaca langsung ke Firestore supaya caption dan pertanyaan tampil real-time. ID dokumen sesi di Firestore sama dengan `sessions.id` (UUID) di PostgreSQL.

```text
sessions/ (collection)
└── {sessionId} (document)
    ├── classroomId: string          # UUID kelas di PostgreSQL
    ├── title: string                # Judul sesi kuliah
    ├── status: "LIVE" | "ENDED"     # Status sesi saat ini
    ├── liveText: string             # Kalimat sementara yang sedang diucapkan dosen
    ├── activeQuestionId: string?    # ID pertanyaan yang sedang dijawab dosen (opsional)
    ├── startedAt: Timestamp         # Waktu sesi dimulai
    ├── endedAt: Timestamp?          # Waktu sesi diakhiri (diisi saat ENDED)
    │
    ├── captions/ (subcollection)
    │   └── {captionId} (document)
    │       ├── seq: number          # Nomor urut kalimat supaya susunan paragraf konsisten
    │       ├── text: string         # Kalimat final hasil SpeechRecognizer dosen
    │       └── createdAt: Timestamp # Waktu kalimat ditulis
    │
    └── questions/ (subcollection)
        └── {questionId} (document)
            ├── studentId: string           # UUID mahasiswa (users.id)
            ├── studentName: string         # Nama mahasiswa penanya
            ├── text: string                # Isi pertanyaan mahasiswa
            ├── isAnswered: boolean         # Status sudah dijawab atau belum
            ├── createdAt: Timestamp        # Waktu pertanyaan dikirim
            ├── answerStartedAt: Timestamp? # Waktu dosen menekan tombol Jawab
            ├── answeredAt: Timestamp?      # Waktu dosen menekan Selesai menjawab
            └── answerText: string?         # Jawaban lisan dosen yang direkam dari caption
```

---

## 3. Alur Sinkronisasi Firestore ke PostgreSQL

1. Mulai sesi (`POST /api/sessions`): backend membuat baris `sessions` di PostgreSQL sekaligus dokumen `sessions/{sessionId}` di Firestore dengan `status: "LIVE"`.
2. Selama kuliah: HP dosen menulis `liveText` dan `captions` ke Firestore; HP mahasiswa mendengarkan secara real-time dan mengirim `questions` ke Firestore.
3. Akhiri sesi (`POST /api/sessions/:id/end`):
   - Backend mengubah `status` menjadi `ENDED` di Firestore dan PostgreSQL.
   - Backend menyalin seluruh dokumen `sessions/{id}/questions` (termasuk `answerText`) ke tabel `session_questions` di PostgreSQL.
   - Backend membaca seluruh `sessions/{id}/captions` urut `seq`, menggabungkannya dengan pertanyaan dan jawaban dosen, mengirimnya ke Gemini API, lalu menyimpan transkrip dan ringkasan JSON ke tabel `session_notes` di PostgreSQL.
