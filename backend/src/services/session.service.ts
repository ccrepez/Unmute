import { SessionStatus } from '@prisma/client';
import { FieldValue } from 'firebase-admin/firestore';
import { firestore } from '../lib/firebase';
import { triggerSessionNotesGeneration } from '../lib/noteGenerator';
import prisma from '../lib/prisma';
import { recapSessionQuestions } from '../lib/questionRecap';

export const sessionService = {
  findClassroom(classroomId: string) {
    return prisma.classroom.findUnique({ where: { id: classroomId } });
  },
  findLiveSession(lecturerId: string) {
    return prisma.session.findFirst({
      where: { status: SessionStatus.LIVE, classroom: { lecturerId } },
      include: { classroom: true },
    });
  },
  findSession(sessionId: string) {
    return prisma.session.findUnique({
      where: { id: sessionId },
      include: { classroom: true },
    });
  },
  async createSession(classroomId: string, title: string) {
    const session = await prisma.session.create({ data: { classroomId, title } });
    try {
      await firestore.collection('sessions').doc(session.id).set({
        classroomId,
        title,
        status: 'LIVE',
        liveText: '',
        startedAt: FieldValue.serverTimestamp(),
      });
    } catch (error) {
      await prisma.session.delete({ where: { id: session.id } });
      throw error;
    }
    return session;
  },
  async endSession(sessionId: string) {
    await firestore.collection('sessions').doc(sessionId).set(
      {
        status: 'ENDED',
        liveText: '',
        endedAt: FieldValue.serverTimestamp(),
      },
      { merge: true },
    );
    return prisma.session.update({
      where: { id: sessionId },
      data: { status: SessionStatus.ENDED, endedAt: new Date() },
    });
  },
  async prepareRecap(sessionId: string) {
    try {
      await recapSessionQuestions(sessionId);
    } catch (error) {
      console.error(`Gagal merekap pertanyaan sesi ${sessionId}:`, error);
    }
    try {
      await triggerSessionNotesGeneration(sessionId);
    } catch (error) {
      console.error(`Gagal memulai pembuatan catatan sesi ${sessionId}:`, error);
    }
  },
};
