import { Role } from '@prisma/client';
import { z } from 'zod';

export const saveProfile = z.object({
  name: z.string({ message: 'Nama wajib diisi' }).trim().min(1, 'Nama wajib diisi'),
  role: z.enum([Role.DOSEN, Role.MAHASISWA], {
    message: 'Role harus DOSEN atau MAHASISWA',
  }),
  email: z.string().trim().email('Format email tidak valid').optional(),
});

export const updateProfile = z.object({
  name: z.string({ message: 'Nama wajib diisi' }).trim().min(1, 'Nama wajib diisi'),
});
