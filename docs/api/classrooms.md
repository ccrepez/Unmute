# API Kelas

Endpoint untuk mengelola kelas: melihat daftar dan detail kelas, membuat kelas, bergabung dengan kode 6 huruf, mengubah kelas, dan menghapus kelas.

- Base URL: `http://localhost:3000/api`
- Semua endpoint butuh header `Authorization: Bearer <Firebase ID token>`.
- Semua respons memakai bentuk `{ "data": ..., "message": "..." }`. Kalau gagal, `data` berisi `null`.

## Error umum

- 401 (token tidak dikirim): `Token tidak ada. Silakan login terlebih dahulu`
- 401 (token salah atau kedaluwarsa): `Token tidak valid atau sudah kedaluwarsa`
- 403 (akun belum mendaftarkan profil): `Profil belum terdaftar. Lengkapi registrasi terlebih dahulu`
- 403 (role tidak sesuai, misal mahasiswa memanggil endpoint dosen): `Kamu tidak punya akses untuk aksi ini`
- 500 (kesalahan di server): `Terjadi kesalahan di server`

---

## GET /classrooms

Mengambil daftar kelas milik pengguna yang sedang login:
- Jika `DOSEN`: semua kelas yang ia ajar.
- Jika `MAHASISWA`: semua kelas yang ia ikuti.

Kelas yang sedang `LIVE` otomatis diurutkan paling atas.

Tidak ada body.

### 200 OK

```json
{
  "data": [
    {
      "id": "3f1c2a9e-8b4d-4e2a-9c1f-2d7b6a5e4c3b",
      "name": "Struktur Data",
      "courseCode": "CS201",
      "lecturerName": "Dr. Budi Santoso",
      "liveSessionId": "8f065c62-0e27-4e29-867a-e082e9fec088",
      "latestActivityAt": "2026-12-15T03:00:00.000Z",
      "memberCount": 42
    }
  ],
  "message": "OK"
}
```

- `liveSessionId` bernilai `null` jika kelas sedang tidak memiliki sesi LIVE.
- `latestActivityAt` dipakai di aplikasi untuk pengurutan Terbaru (waktu sesi terbaru atau waktu mahasiswa bergabung).

---

## GET /classrooms/:id

Mengambil detail satu kelas beserta kode gabung, jumlah mahasiswa, sesi live (jika ada), dan daftar riwayat sesi yang sudah selesai (`ENDED`).

Hanya dapat diakses oleh dosen pemilik kelas atau mahasiswa yang terdaftar di kelas tersebut.

### Parameter

- `id` (path, UUID): ID kelas.

### 200 OK

```json
{
  "data": {
    "id": "3f1c2a9e-8b4d-4e2a-9c1f-2d7b6a5e4c3b",
    "name": "Struktur Data",
    "courseCode": "CS201",
    "joinCode": "KMPQRT",
    "lecturerName": "Dr. Budi Santoso",
    "memberCount": 42,
    "liveSessionId": null,
    "sessions": [
      {
        "id": "8f065c62-0e27-4e29-867a-e082e9fec088",
        "title": "Pertemuan 5 - Linked List",
        "status": "ENDED",
        "startedAt": "2026-12-15T02:00:00.000Z",
        "endedAt": "2026-12-15T03:20:00.000Z"
      }
    ]
  },
  "message": "OK"
}
```

### Error

- 400 (format `id` bukan UUID): `ID kelas tidak valid`
- 403 (bukan dosen pemilik dan bukan anggota kelas): `Kamu bukan anggota kelas ini`
- 404 (kelas tidak ditemukan): `Kelas tidak ditemukan`

---

## POST /classrooms

Membuat kelas baru beserta kode gabung 6 huruf acak yang unik. Khusus `DOSEN`.

### Body

- `name` (string, wajib): nama kelas.
- `courseCode` (string, wajib): kode mata kuliah.

```json
{
  "name": "Struktur Data",
  "courseCode": "CS201"
}
```

### 201 Created

```json
{
  "data": {
    "id": "3f1c2a9e-8b4d-4e2a-9c1f-2d7b6a5e4c3b",
    "joinCode": "KMPQRT"
  },
  "message": "Kelas berhasil dibuat"
}
```

### Error

- 400 (`name` atau `courseCode` kosong): `Nama kelas dan kode mata kuliah wajib diisi`

---

## POST /classrooms/join

Bergabung ke kelas menggunakan kode gabung 6 huruf dari dosen. Khusus `MAHASISWA`.

### Body

- `joinCode` (string, wajib): kode gabung kelas (otomatis diubah ke huruf besar dan dibuang spasinya).

```json
{
  "joinCode": "KMPQRT"
}
```

### 201 Created

```json
{
  "data": {
    "classroomId": "3f1c2a9e-8b4d-4e2a-9c1f-2d7b6a5e4c3b"
  },
  "message": "Berhasil bergabung ke kelas"
}
```

### Error

- 400 (`joinCode` kosong): `Kode kelas wajib diisi`
- 404 (tidak ada kelas dengan kode tersebut): `Kode kelas tidak ditemukan`
- 409 (mahasiswa sudah pernah bergabung ke kelas ini): `Kamu sudah tergabung di kelas ini`

---

## PATCH /classrooms/:id

Mengubah nama kelas dan kode mata kuliah. Khusus `DOSEN` pemilik kelas.

### Parameter

- `id` (path, UUID): ID kelas.

### Body

- `name` (string, wajib): nama kelas baru.
- `courseCode` (string, wajib): kode mata kuliah baru.

```json
{
  "name": "Struktur Data & Algoritma",
  "courseCode": "CS202"
}
```

### 200 OK

```json
{
  "data": {
    "id": "3f1c2a9e-8b4d-4e2a-9c1f-2d7b6a5e4c3b",
    "name": "Struktur Data & Algoritma",
    "courseCode": "CS202"
  },
  "message": "Kelas berhasil diperbarui"
}
```

### Error

- 400 (format `id` bukan UUID): `ID kelas tidak valid`
- 400 (`name` atau `courseCode` kosong): `Nama kelas dan kode mata kuliah wajib diisi`
- 403 (bukan dosen pemilik kelas): `Kamu tidak punya akses mengubah kelas ini`
- 404 (kelas tidak ditemukan): `Kelas tidak ditemukan`

---

## DELETE /classrooms/:id

Menghapus kelas secara permanen (otomatis menghapus `enrollments`, `sessions`, `session_notes`, dan `session_questions` terkait lewat `ON DELETE CASCADE`). Khusus `DOSEN` pemilik kelas.

Kelas yang sedang memiliki sesi `LIVE` tidak boleh dihapus.

### Parameter

- `id` (path, UUID): ID kelas.

Tidak ada body.

### 200 OK

```json
{
  "data": {
    "id": "3f1c2a9e-8b4d-4e2a-9c1f-2d7b6a5e4c3b"
  },
  "message": "Kelas berhasil dihapus"
}
```

### Error

- 400 (format `id` bukan UUID): `ID kelas tidak valid`
- 403 (bukan dosen pemilik kelas): `Kamu tidak punya akses menghapus kelas ini`
- 404 (kelas tidak ditemukan): `Kelas tidak ditemukan`
- 409 (kelas masih memiliki sesi `LIVE`): `Kelas yang sedang LIVE tidak boleh dihapus. Akhiri sesi terlebih dahulu.`
