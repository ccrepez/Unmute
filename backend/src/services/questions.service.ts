import prisma from '../lib/prisma';
import { recapSessionQuestions } from '../lib/questionRecap';

export const questionsService = {
  // Mencari sesi, sekalian mengambil id dosen dan daftar mahasiswa kelasnya.
  findSession(sessionId: string) {
    return prisma.session.findUnique({
      where: { id: sessionId },
      include: {
        classroom: { select: { lecturerId: true, enrollments: { select: { userId: true } } } },
      },
    });
  },
  // Mengambil pertanyaan urut dari yang paling awal. Kalau belum direkap, direkap dulu.
  async getOrRecapQuestions(sessionId: string) {
    const alreadyRecapped = await prisma.sessionQuestion.count({ where: { sessionId } });
    if (alreadyRecapped === 0) {
      await recapSessionQuestions(sessionId);
    }
    return prisma.sessionQuestion.findMany({
      where: { sessionId },
      orderBy: { createdAt: 'asc' },
      include: { student: { select: { name: true } } },
    });
  },
};
