# API Catatan Kuliah AI

Endpoint untuk mengambil transkrip dan ringkasan catatan kuliah yang dihasilkan Google Gemini AI setelah sesi selesai, serta memicu pembuatan ulang ringkasan oleh dosen.

- Base URL: `http://localhost:3000/api`
- Semua endpoint butuh header `Authorization: Bearer <Firebase ID token>`.
- Semua respons memakai bentuk `{ "data": ..., "message": "..." }`. Kalau gagal, `data` berisi `null`.

## Error umum

- 401 (token tidak dikirim): `Token tidak ada. Silakan login terlebih dahulu`
- 401 (token salah atau kedaluwarsa): `Token tidak valid atau sudah kedaluwarsa`
- 403 (akun belum mendaftarkan profil): `Profil belum terdaftar. Lengkapi registrasi terlebih dahulu`
- 403 (role tidak sesuai, endpoint regenerate khusus dosen): `Kamu tidak punya akses untuk aksi ini`
- 500 (kesalahan di server): `Terjadi kesalahan di server`

---

## Alur Pembuatan Catatan AI

1. Saat dosen mengakhiri sesi (`POST /api/sessions/:id/end`), backend membaca seluruh caption dari Firestore urut `seq` beserta pertanyaan dan jawaban dosen, lalu menyimpannya ke `session_notes` dengan `status: "PROCESSING"`.
2. Backend memanggil Gemini API di latar belakang untuk merapikan tanda baca transkrip dan menyusun ringkasan JSON (`summary`, `keyPoints`, `terms`, `tasksAndAnnouncements`).
3. Jika berhasil, `status` berubah menjadi `READY`. Jika Gemini gagal, `status` menjadi `FAILED` namun `transcript` tetap tersimpan agar mahasiswa tetap bisa membaca transkrip lengkap.
4. Aplikasi Android melakukan polling ke `GET /sessions/:id/notes` selama `status` masih `PROCESSING`.

---

## GET /sessions/:id/notes

Mengambil judul sesi, status pembuatan catatan, transkrip, dan ringkasan AI untuk sesi yang sudah berakhir.

Hanya dapat diakses oleh dosen pemilik kelas atau mahasiswa yang terdaftar di kelas tersebut. Jika catatan belum pernah dibuat, backend otomatis memicu pembuatannya terlebih dahulu.

### Parameter

- `id` (path, UUID): ID sesi.

Tidak ada body.

### 200 OK (catatan sudah siap / READY)

```json
{
  "data": {
    "title": "Pertemuan 5 - Linked List",
    "status": "READY",
    "transcript": "Hari ini kita membahas Linked List dan penerapannya...",
    "summary": {
      "summary": "Kuliah ini membahas konsep dasar Linked List, perbedaan dengan array, serta operasi tambah dan hapus node.",
      "keyPoints": [
        "Linked List menyimpan elemen dalam node yang saling terhubung lewat pointer.",
        "Penambahan di awal memiliki kompleksitas O(1)."
      ],
      "terms": [
        {
          "term": "Node",
          "definition": "Elemen pada Linked List yang berisi data dan referensi ke node berikutnya."
        }
      ],
      "tasksAndAnnouncements": [
        "Kumpulkan latihan Linked List sebelum Jumat pukul 23.59."
      ]
    }
  },
  "message": "OK"
}
```

### 200 OK (sedang diproses / PROCESSING atau gagal AI / FAILED)

```json
{
  "data": {
    "title": "Pertemuan 5 - Linked List",
    "status": "PROCESSING",
    "transcript": "hari ini kita membahas linked list...",
    "summary": null
  },
  "message": "OK"
}
```

- `status` bernilai `PROCESSING`, `READY`, atau `FAILED`.
- `summary` bernilai `null` ketika `status` masih `PROCESSING` atau `FAILED`.

### Error

- 400 (format `id` bukan UUID): `ID sesi tidak valid`
- 403 (bukan dosen pemilik dan bukan anggota kelas): `Kamu bukan anggota kelas ini`
- 404 (sesi tidak ditemukan): `Sesi tidak ditemukan`
- 409 (sesi masih berstatus `LIVE`): `Sesi masih berjalan, catatan belum tersedia`

---

## POST /sessions/:id/notes/regenerate

Meminta server membuat ulang catatan kuliah AI dari transkrip Firestore menggunakan Gemini API. Khusus `DOSEN` pemilik kelas (berguna jika pembuatan pertama gagal atau hasil ringkasan ingin diperbarui).

### Parameter

- `id` (path, UUID): ID sesi.

Tidak ada body.

### 200 OK

```json
{
  "data": {
    "status": "PROCESSING"
  },
  "message": "Pembuatan ulang catatan sedang diproses"
}
```

### Error

- 400 (format `id` bukan UUID): `ID sesi tidak valid`
- 403 (bukan dosen pemilik kelas sesi ini): `Kamu bukan dosen kelas ini`
- 404 (sesi tidak ditemukan): `Sesi tidak ditemukan`
- 409 (sesi masih berstatus `LIVE`): `Sesi masih berjalan, belum bisa membuat catatan`
