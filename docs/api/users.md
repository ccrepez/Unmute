# API Pengguna

- Base URL: `http://localhost:3000/api`
- Semua respons memakai bentuk `{ "data": ..., "message": "..." }`. Kalau gagal, `data` berisi `null`.

---

## PATCH /users/me

Mengganti nama pengguna yang sedang login. Dipakai di layar Profil (tombol **Edit Nama**). Bisa dipakai dosen maupun mahasiswa.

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
| 401 | Token tidak dikirim | `Token tidak ada. Silakan login terlebih dahulu` |
| 401 | Token salah atau kedaluwarsa | `Token tidak valid atau sudah kedaluwarsa` |
| 403 | Akun belum mendaftarkan profil | `Profil belum terdaftar. Lengkapi registrasi terlebih dahulu` |
| 500 | Kesalahan di server | `Terjadi kesalahan di server` |
