import { SessionStatus } from '@prisma/client';
import { NextFunction, Request, Response } from 'express';
import { ApiResponse, ErrorResponse } from '../models/api.response';
import { SessionQuestionResponse, toSessionQuestionResponse } from '../models/questions.response';
import { questionsService as service } from '../services/questions.service';
import { sessionId as sessionIdSchema } from '../validations/questions.validation';

// Mengirim daftar pertanyaan satu sesi, dipakai tab Pertanyaan di Catatan Kuliah.
export async function list(req: Request, res: Response, next: NextFunction) {
  // 1. Cek format ID sesi. 400 = permintaan salah.
  const input = sessionIdSchema.safeParse(req.params.id);
  if (!input.success) {
    return res.status(400).json({ data: null, message: 'ID sesi tidak valid' } satisfies ErrorResponse);
  }
  const sessionId = input.data;

  try {
    // 2. Cek sesinya ada. 404 = tidak ditemukan.
    const session = await service.findSession(sessionId);
    if (!session) {
      return res.status(404).json({ data: null, message: 'Sesi tidak ditemukan' } satisfies ErrorResponse);
    }

    // 3. Hanya dosen kelas ini dan mahasiswa yang terdaftar. 403 = tidak punya akses.
    const { lecturerId, enrollments } = session.classroom;
    const isLecturer = lecturerId === req.userId;
    const isStudent = enrollments.some((enrollment) => enrollment.userId === req.userId);
    if (!isLecturer && !isStudent) {
      return res.status(403).json({ data: null, message: 'Kamu bukan anggota kelas ini' } satisfies ErrorResponse);
    }

    // 4. Pertanyaan baru bisa dilihat setelah sesi berakhir. 409 = belum bisa diproses sekarang.
    if (session.status !== SessionStatus.ENDED) {
      return res.status(409).json({
        data: null,
        message: 'Sesi masih berjalan, pertanyaan belum direkap',
      } satisfies ErrorResponse);
    }

    // 5. Ambil pertanyaan lewat service, lalu kirim ke aplikasi.
    const questions = await service.getOrRecapQuestions(sessionId);
    return res.json({
      data: questions.map(toSessionQuestionResponse),
      message: 'OK',
    } satisfies ApiResponse<SessionQuestionResponse[]>);
  } catch (error) {
    return next(error);
  }
}
