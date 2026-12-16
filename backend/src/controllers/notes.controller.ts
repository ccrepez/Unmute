import { NoteStatus, SessionStatus } from '@prisma/client';
import { NextFunction, Request, Response } from 'express';
import { ApiResponse, ErrorResponse } from '../models/api.response';
import {
  RegenerateNotesResponse,
  SessionNotesResponse,
  toSessionNotesResponse,
} from '../models/notes.response';
import { notesService as service } from '../services/notes.service';
import { sessionId as sessionIdSchema } from '../validations/notes.validation';

function idFrom(req: Request): string | null {
  const parsed = sessionIdSchema.safeParse(req.params.id);
  return parsed.success ? parsed.data : null;
}

export async function get(req: Request, res: Response, next: NextFunction) {
  const id = idFrom(req);
  if (id === null) {
    return res.status(400).json({ data: null, message: 'ID sesi tidak valid' } satisfies ErrorResponse);
  }

  try {
    const session = await service.findSession(id);
    if (!session) {
      return res.status(404).json({ data: null, message: 'Sesi tidak ditemukan' } satisfies ErrorResponse);
    }

    const isLecturer = session.classroom.lecturerId === req.userId;
    if (!isLecturer) {
      const enrollment = await service.findEnrollment(session.classroomId, req.userId!);
      if (!enrollment) {
        return res.status(403).json({
          data: null,
          message: 'Kamu bukan anggota kelas ini',
        } satisfies ErrorResponse);
      }
    }

    if (session.status !== SessionStatus.ENDED) {
      return res.status(409).json({
        data: null,
        message: 'Sesi masih berjalan, catatan belum tersedia',
      } satisfies ErrorResponse);
    }

    const note = await service.getOrGenerateNote(id);
    return res.json({
      data: toSessionNotesResponse(session.title, note),
      message: 'OK',
    } satisfies ApiResponse<SessionNotesResponse>);
  } catch (error) {
    return next(error);
  }
}

export async function regenerate(req: Request, res: Response, next: NextFunction) {
  const id = idFrom(req);
  if (id === null) {
    return res.status(400).json({ data: null, message: 'ID sesi tidak valid' } satisfies ErrorResponse);
  }

  try {
    const session = await service.findSession(id);
    if (!session) {
      return res.status(404).json({ data: null, message: 'Sesi tidak ditemukan' } satisfies ErrorResponse);
    }
    if (session.classroom.lecturerId !== req.userId) {
      return res.status(403).json({ data: null, message: 'Kamu bukan dosen kelas ini' } satisfies ErrorResponse);
    }
    if (session.status !== SessionStatus.ENDED) {
      return res.status(409).json({
        data: null,
        message: 'Sesi masih berjalan, belum bisa membuat catatan',
      } satisfies ErrorResponse);
    }

    await service.regenerate(id);
    return res.json({
      data: { status: NoteStatus.PROCESSING },
      message: 'Pembuatan ulang catatan sedang diproses',
    } satisfies ApiResponse<RegenerateNotesResponse>);
  } catch (error) {
    return next(error);
  }
}
