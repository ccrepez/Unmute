import { SessionStatus } from '@prisma/client';
import { NextFunction, Request, Response } from 'express';
import { toEndSessionResponse, toSessionResponse } from '../models/session.response';
import { sessionService as service } from '../services/session.service';
import { startSession } from '../validations/session.validation';

export async function start(req: Request, res: Response, next: NextFunction) {
  const input = startSession.safeParse(req.body);
  if (!input.success) {
    return res.status(400).json({ data: null, message: input.error.issues[0].message });
  }
  const { classroomId, title } = input.data;

  try {
    const classroom = await service.findClassroom(classroomId);
    if (!classroom) {
      return res.status(404).json({ data: null, message: 'Kelas tidak ditemukan' });
    }
    if (classroom.lecturerId !== req.userId) {
      return res.status(403).json({ data: null, message: 'Kamu bukan dosen kelas ini' });
    }

    const liveSession = await service.findLiveSession(classroom.lecturerId);
    if (liveSession && liveSession.classroomId !== classroomId) {
      return res.status(409).json({
        data: null,
        message: `Kamu masih punya sesi yang berjalan di kelas ${liveSession.classroom.name}. Akhiri sesi itu dulu sebelum memulai sesi baru.`,
      });
    }
    if (liveSession) {
      return res.json({
        data: toSessionResponse(liveSession),
        message: 'Melanjutkan sesi yang masih berjalan',
      });
    }

    const session = await service.createSession(classroomId, title);
    return res.status(201).json({ data: toSessionResponse(session), message: 'Sesi dimulai' });
  } catch (error) {
    return next(error);
  }
}

export async function end(req: Request, res: Response, next: NextFunction) {
  const sessionId = String(req.params.id);

  try {
    const session = await service.findSession(sessionId);
    if (!session) {
      return res.status(404).json({ data: null, message: 'Sesi tidak ditemukan' });
    }
    if (session.classroom.lecturerId !== req.userId) {
      return res.status(403).json({ data: null, message: 'Kamu bukan dosen kelas ini' });
    }
    if (session.status === SessionStatus.ENDED) {
      return res.status(409).json({ data: null, message: 'Sesi sudah diakhiri' });
    }

    const ended = await service.endSession(sessionId);
    await service.prepareRecap(sessionId);
    return res.json({ data: toEndSessionResponse(ended), message: 'Sesi diakhiri' });
  } catch (error) {
    return next(error);
  }
}
