import { Role } from '@prisma/client';
import { z } from 'zod';

const STUDENT_EMAIL_DOMAIN = '@student.ciputra.ac.id';
const LECTURER_EMAIL_DOMAIN = '@ciputra.ac.id';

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

export function validateUcEmail(email: string, role: Role): string | null {
  const normalized = email.trim().toLowerCase();

  if (role === Role.MAHASISWA && !normalized.endsWith(STUDENT_EMAIL_DOMAIN)) {
    return 'Email mahasiswa harus menggunakan @student.ciputra.ac.id';
  }
  if (role === Role.DOSEN && !normalized.endsWith(LECTURER_EMAIL_DOMAIN)) {
    return 'Email dosen harus menggunakan @ciputra.ac.id';
  }
  return null;
}