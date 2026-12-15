# API Sesi

Endpoint untuk dosen memulai dan mengakhiri sesi kuliah live.

- Base URL: `http://localhost:3000/api`
- Semua endpoint butuh header `Authorization: Bearer <Firebase ID token>`.
- Hanya akun dengan role `DOSEN` yang boleh memakai endpoint ini.
- Semua respons memakai bentuk yang sama:

```json
{ "data": ..., "message": "..." }
```

Kalau gagal, `data` berisi `null` dan `message` berisi alasannya.

## Error umum

Error ini bisa muncul di semua endpoint sesi.

| Status | Kapan | `message` |
|---|---|---|
| 401 | Token tidak dikirim | `Token tidak ada. Silakan login terlebih dahulu` |
| 401 | Token salah atau kedaluwarsa | `Token tidak valid atau sudah kedaluwarsa` |
| 403 | Akun belum mendaftarkan profil | `Profil belum terdaftar. Lengkapi registrasi terlebih dahulu` |
| 403 | Akun bukan dosen | `Kamu tidak punya akses untuk aksi ini` |
| 500 | Kesalahan di server | `Terjadi kesalahan di server` |

---

## POST /sessions

Memulai sesi live di sebuah kelas.

Satu dosen hanya boleh punya **satu sesi LIVE** dalam satu waktu:
- Kalau dosen sudah punya sesi LIVE di **kelas yang sama**, sesi itu dilanjutkan (200), tidak dibuat sesi baru.
- Kalau dosen masih punya sesi LIVE di **kelas lain**, permintaan ditolak (409).

### Body

| Field | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `classroomId` | string | ya | ID kelas |
| `title` | string | ya | Judul sesi, misalnya `Struktur Data - 15 Desember 2026` |

```json
{
  "classroomId": "3f1c2a9e-8b4d-4e2a-9c1f-2d7b6a5e4c3b",
  "title": "Struktur Data - 15 Desember 2026"
}
```

### 201 Created — sesi baru dibuat

```json
{
  "data": {
    "id": "8f065c62-0e27-4e29-867a-e082e9fec088",
    "title": "Struktur Data - 15 Desember 2026",
    "status": "LIVE"
  },
  "message": "Sesi dimulai"
}
```

Selain baris di tabel `sessions` (PostgreSQL), backend juga membuat dokumen Firestore `sessions/{id}` dengan ID yang sama:

```json
{
  "classroomId": "...",
  "title": "...",
  "status": "LIVE",
  "liveText": "",
  "startedAt": "<server timestamp>"
}
```

Dokumen ini dipakai aplikasi untuk caption live dan pertanyaan mahasiswa.

### 200 OK — melanjutkan sesi yang masih berjalan

Dosen sudah punya sesi LIVE di kelas ini. Yang dikembalikan adalah sesi lama itu, sedangkan `title` di body diabaikan.

```json
{
  "data": {
    "id": "8f065c62-0e27-4e29-867a-e082e9fec088",
    "title": "Struktur Data - 15 Desember 2026",
    "status": "LIVE"
  },
  "message": "Melanjutkan sesi yang masih berjalan"
}
```

### Error

| Status | Kapan | `message` |
|---|---|---|
| 400 | `classroomId` atau `title` kosong | `Kelas dan judul sesi wajib diisi` |
| 403 | Dosen bukan pemilik kelas | `Kamu bukan dosen kelas ini` |
| 404 | Kelas tidak ada | `Kelas tidak ditemukan` |
| 409 | Dosen masih punya sesi LIVE di kelas lain | `Kamu masih punya sesi yang berjalan di kelas <nama kelas>. Akhiri sesi itu dulu sebelum memulai sesi baru.` |

---

## POST /sessions/:id/end

Mengakhiri sesi live.

### Parameter

| Nama | Letak | Keterangan |
|---|---|---|
| `id` | path | ID sesi |

Tidak ada body.

### 200 OK

```json
{
  "data": {
    "id": "8f065c62-0e27-4e29-867a-e082e9fec088",
    "status": "ENDED",
    "endedAt": "2026-12-15T03:20:11.482Z"
  },
  "message": "Sesi diakhiri"
}
```

Saat sesi diakhiri, backend:
1. Mengubah dokumen Firestore `sessions/{id}` menjadi `status: "ENDED"`, mengosongkan `liveText`, dan mengisi `endedAt`.
2. Mengubah status sesi di PostgreSQL menjadi `ENDED`.
3. Menyalin pertanyaan mahasiswa (beserta jawaban dosen) dari Firestore ke tabel `session_questions`.
4. Mulai membuat catatan kuliah AI. Proses ini berjalan di latar belakang; hasilnya bisa diambil lewat `GET /sessions/:id/notes`.

Kalau langkah 3 atau 4 gagal, sesi tetap berhasil diakhiri (200), dan error-nya hanya dicatat di log server.

### Error

| Status | Kapan | `message` |
|---|---|---|
| 403 | Dosen bukan pemilik kelas sesi ini | `Kamu bukan dosen kelas ini` |
| 404 | Sesi tidak ada | `Sesi tidak ditemukan` |
| 409 | Sesi sudah diakhiri sebelumnya | `Sesi sudah diakhiri` |
