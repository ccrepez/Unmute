# API Pertanyaan

Endpoint untuk membaca pertanyaan mahasiswa dan jawaban dosen setelah sesi kuliah berakhir.

- Base URL: `http://localhost:3000/api`
- Semua endpoint butuh header `Authorization: Bearer <Firebase ID token>`.
- Boleh dipakai oleh **dosen pemilik kelas** dan **mahasiswa yang terdaftar di kelas** itu.
- Semua respons memakai bentuk yang sama:

```json
{ "data": ..., "message": "..." }
```

Kalau gagal, `data` berisi `null` dan `message` berisi alasannya.

## Error umum

| Status | Kapan | `message` |
|---|---|---|
| 401 | Token tidak dikirim | `Token tidak ada. Silakan login terlebih dahulu` |
| 401 | Token salah atau kedaluwarsa | `Token tidak valid atau sudah kedaluwarsa` |
| 403 | Akun belum mendaftarkan profil | `Profil belum terdaftar. Lengkapi registrasi terlebih dahulu` |
| 500 | Kesalahan di server | `Terjadi kesalahan di server` |

---

## Alur data pertanyaan

Selama sesi **LIVE**, pertanyaan tidak lewat REST API. Aplikasi menulis dan membaca langsung ke Firestore:

```
sessions/{sessionId}
 ├─ activeQuestionId               ← pertanyaan yang sedang dijawab dosen
 ├─ captions/{id}                  ← seq, text, createdAt
 └─ questions/{id}
      studentId, studentName, text,
      isAnswered, createdAt,
      answerStartedAt              ← dosen menekan "Jawab"
      answeredAt                   ← dosen menekan "Selesai menjawab"
      answerText                   ← jawaban suara dosen, disimpan saat "Selesai menjawab"
```

1. Mahasiswa mengirim pertanyaan, lalu dokumen baru dibuat di `questions` dengan `isAnswered: false`.
2. Dosen menekan **Jawab**. Field `answerStartedAt` diisi dan `activeQuestionId` di dokumen sesi menunjuk ke pertanyaan itu.
3. Dosen menjawab dengan suara. Ucapannya tetap ditulis sebagai caption biasa.
4. Dosen menekan **Selesai menjawab**. Field `answeredAt` dan `isAnswered: true` diisi. Caption sejak Jawab, ditambah kalimat yang masih diucapkan, disimpan ke `answerText`. Teks ini muncul di chat pertanyaan mahasiswa.
5. Kalau dosen hanya menekan **Sudah dijawab** tanpa Jawab, `isAnswered` menjadi `true` dan `answerText` tetap kosong.

Saat sesi diakhiri (`POST /sessions/:id/end`), backend menyalin semua pertanyaan dari Firestore ke tabel `session_questions` di PostgreSQL. Endpoint di bawah membaca hasil salinan itu.

---

## GET /sessions/:id/questions

Mengambil semua pertanyaan sebuah sesi yang sudah berakhir, beserta jawaban dosen, urut dari yang paling awal dikirim.

Kalau pertanyaan sesi itu belum pernah direkap, misalnya karena rekap gagal saat sesi diakhiri, backend merekapnya dulu sebelum mengirim respons.

### Path parameter

| Parameter | Tipe | Keterangan |
|---|---|---|
| `id` | string | ID sesi |

### Contoh request

```http
GET /api/sessions/8f065c62-0e27-4e29-867a-e082e9fec088/questions
Authorization: Bearer <Firebase ID token>
```

### 200 OK

```json
{
  "data": [
    {
      "id": "c2b1e7a4-5d3f-4a8e-9b6c-1f2e3d4c5b6a",
      "studentName": "Sinta Wijaya",
      "text": "Apa itu rekursi?",
      "isAnswered": true,
      "answerText": "Rekursi adalah fungsi yang memanggil dirinya sendiri. Contohnya faktorial.",
      "createdAt": "2026-12-15T03:12:45.000Z"
    },
    {
      "id": "7a9d0c3e-2b1f-4e6a-8c5d-9e0f1a2b3c4d",
      "studentName": "Budi Santoso",
      "text": "Apakah materi ini masuk ujian?",
      "isAnswered": true,
      "answerText": null,
      "createdAt": "2026-12-15T03:20:10.000Z"
    }
  ],
  "message": "OK"
}
```

| Field | Tipe | Keterangan |
|---|---|---|
| `id` | string | ID pertanyaan di PostgreSQL |
| `studentName` | string | Nama mahasiswa yang bertanya |
| `text` | string | Isi pertanyaan |
| `isAnswered` | boolean | `true` kalau dosen sudah menjawab atau menandai sudah dijawab |
| `answerText` | string \| null | Jawaban suara dosen. `null` kalau dosen menandai tanpa menjawab dengan suara |
| `createdAt` | string (ISO 8601) | Waktu pertanyaan dikirim |

Kalau sesi tidak punya pertanyaan, `data` berisi array kosong `[]`.

### Error

| Status | Kapan | `message` |
|---|---|---|
| 400 | Format `id` bukan UUID | `ID sesi tidak valid` |
| 403 | Bukan dosen pemilik kelas dan tidak terdaftar di kelas | `Kamu bukan anggota kelas ini` |
| 404 | Sesi tidak ada | `Sesi tidak ditemukan` |
| 409 | Sesi masih LIVE | `Sesi masih berjalan, pertanyaan belum direkap` |

---

## Jawaban di catatan kuliah

Saat catatan kuliah dibuat, setiap pertanyaan yang dijawab dengan suara disisipkan ke transkrip tepat sebelum jawabannya:

```
Pertanyaan dari Sinta Wijaya: Apa itu rekursi?
Jawaban dosen: Rekursi adalah fungsi yang memanggil dirinya sendiri. Contohnya faktorial.
```

Lihat `backend/src/lib/questionRecap.ts` (`buildTranscriptWithAnswers`).
