import { z } from 'zod';

export const classroomInput = z.object({
  name: z
    .string({ message: 'Nama kelas dan kode mata kuliah wajib diisi' })
    .trim()
    .min(1, 'Nama kelas dan kode mata kuliah wajib diisi'),
  courseCode: z
    .string({ message: 'Nama kelas dan kode mata kuliah wajib diisi' })
    .trim()
    .min(1, 'Nama kelas dan kode mata kuliah wajib diisi'),
});

export const joinClassroom = z.object({
  joinCode: z
    .string({ message: 'Kode kelas wajib diisi' })
    .trim()
    .min(1, 'Kode kelas wajib diisi')
    .transform((value) => value.toUpperCase()),
});

export const classroomId = z.uuid('ID kelas tidak valid');
