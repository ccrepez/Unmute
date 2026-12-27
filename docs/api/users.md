# API Pengguna

- Base URL: `http://localhost:3000/api`
- Semua endpoint butuh header `Authorization: Bearer <Firebase ID token>`.
- Semua respons memakai bentuk `{ "data": ..., "message": "..." }`. Kalau gagal, `data` berisi `null`.

## Error umum

| Status | Kapan | `message` |
|---|---|---|
| 401 | Token tidak dikirim | `Token tidak ada. Silakan login terlebih dahulu` |
| 401 | Token salah atau kedaluwarsa | `Token tidak valid atau sudah kedaluwarsa` |
| 500 | Kesalahan di server | `Terjadi kesalahan di server` |

---

## POST /users/me

Menyimpan profil pengguna baru ke PostgreSQL setelah daftar di Firebase Authentication. Kalau akun dengan `firebaseUid` yang sama sudah ada, hanya `name` yang diperbarui.

Header: `Authorization: Bearer <Firebase ID token>`

### Body

| Field | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `name` | string | ya | Nama lengkap. Spasi di awal dan akhir dibuang. |
| `role` | string | ya | `DOSEN` atau `MAHASISWA`. |
| `email` | string | tidak | Cadangan kalau email tidak ada di token Firebase. |

```json
{
  "name": "Nadia Putri",
  "role": "MAHASISWA"
}
```

Email wajib memakai domain Universitas Ciputra: `@student.ciputra.ac.id` untuk `MAHASISWA`, dan `@ciputra.ac.id` untuk `DOSEN`.

### 201 Created — profil baru disimpan

```json
{
  "data": {
    "id": "b2a7c1d4-5e6f-4a8b-9c0d-1e2f3a4b5c6d",
    "firebaseUid": "Xy12AbCdEfGh34IjKlMn56OpQr",
    "name": "Nadia Putri",
    "email": "nadia@student.ciputra.ac.id",
    "role": "MAHASISWA"
  },
  "message": "Profil berhasil disimpan"
}
```

### 200 OK — profil sudah ada, nama diperbarui

```json
{
  "data": {
    "id": "b2a7c1d4-5e6f-4a8b-9c0d-1e2f3a4b5c6d",
    "firebaseUid": "Xy12AbCdEfGh34IjKlMn56OpQr",
    "name": "Nadia Putri",
    "email": "nadia@student.ciputra.ac.id",
    "role": "MAHASISWA"
  },
  "message": "Profil diperbarui"
}
```

### Error

| Status | Kapan | `message` |
|---|---|---|
| 400 | `name` kosong, hanya spasi, atau bukan teks | `Nama wajib diisi` |
| 400 | `role` bukan `DOSEN` atau `MAHASISWA` | `Role harus DOSEN atau MAHASISWA` |
| 400 | Email tidak ada di token Firebase maupun body | `Email tidak ditemukan di akun Firebase` |
| 400 | Email mahasiswa bukan `@student.ciputra.ac.id` | `Email mahasiswa harus menggunakan @student.ciputra.ac.id` |
| 400 | Email dosen bukan `@ciputra.ac.id` | `Email dosen harus menggunakan @ciputra.ac.id` |
| 409 | Email sudah dipakai akun lain | `Email sudah dipakai akun lain` |

---

## GET /users/me

Mengambil profil pengguna yang sedang login. Dipakai saat login dan saat membuka ulang aplikasi.

Header: `Authorization: Bearer <Firebase ID token>`

Tidak ada body.

### 200 OK

```json
{
  "data": {
    "id": "b2a7c1d4-5e6f-4a8b-9c0d-1e2f3a4b5c6d",
    "firebaseUid": "Xy12AbCdEfGh34IjKlMn56OpQr",
    "name": "Nadia Putri",
    "email": "nadia@student.ciputra.ac.id",
    "role": "MAHASISWA"
  },
  "message": "OK"
}
```

### Error

| Status | Kapan | `message` |
|---|---|---|
| 403 | Akun belum mendaftarkan profil | `Profil belum terdaftar. Lengkapi registrasi terlebih dahulu` |

---

## PATCH /users/me

Mengganti nama pengguna yang sedang login. Dipakai di layar Profil (tombol **Edit profil**). Bisa dipakai dosen maupun mahasiswa.

Header: `Authorization: Bearer <Firebase ID token>`

### Body

| Field | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `name` | string | ya | Nama baru. Spasi di awal dan akhir dibuang. |

```json
{ "name": "Christa Caitlyn" }
```

### 200 OK

```json
{
  "data": {
    "id": "b2a7c1d4-5e6f-4a8b-9c0d-1e2f3a4b5c6d",
    "firebaseUid": "Xy12AbCdEfGh34IjKlMn56OpQr",
    "name": "Christa Caitlyn",
    "email": "christa@student.ciputra.ac.id",
    "role": "MAHASISWA"
  },
  "message": "Nama berhasil diubah"
}
```

Hanya `name` yang bisa diubah. Email dan role tidak ikut berubah walaupun dikirim di body.

### Error

| Status | Kapan | `message` |
|---|---|---|
| 400 | `name` kosong, hanya spasi, atau bukan teks | `Nama wajib diisi` |
| 403 | Akun belum mendaftarkan profil | `Profil belum terdaftar. Lengkapi registrasi terlebih dahulu` |