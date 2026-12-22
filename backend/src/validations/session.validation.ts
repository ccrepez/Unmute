import { z } from 'zod';

const requiredMessage = 'Kelas dan judul sesi wajib diisi';

export const startSession = z.object(
  {
    classroomId: z.string({ message: requiredMessage }).trim().min(1, requiredMessage),
    title: z.string({ message: requiredMessage }).trim().min(1, requiredMessage),
  },
  { message: requiredMessage },
);
