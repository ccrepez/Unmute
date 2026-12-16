import prisma from '../lib/prisma';
import { triggerSessionNotesGeneration } from '../lib/noteGenerator';

export const notesService = {
  findSession(sessionId: string) {
    return prisma.session.findUnique({
      where: { id: sessionId },
      include: { classroom: { select: { lecturerId: true } } },
    });
  },
  findEnrollment(classroomId: string, userId: string) {
    return prisma.enrollment.findUnique({
      where: { classroomId_userId: { classroomId, userId } },
    });
  },
  async getOrGenerateNote(sessionId: string) {
    let note = await prisma.sessionNote.findUnique({ where: { sessionId } });
    if (!note) {
      await triggerSessionNotesGeneration(sessionId);
      note = await prisma.sessionNote.findUnique({ where: { sessionId } });
    }
    return note;
  },
  regenerate(sessionId: string) {
    return triggerSessionNotesGeneration(sessionId);
  },
};
