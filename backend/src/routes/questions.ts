import { Router } from "express";
import { SessionStatus } from "@prisma/client";
import prisma from "../lib/prisma";
import { requireAuth } from "../middleware/auth";
import { recapSessionQuestions } from "../lib/questionRecap";

/*
 * API daftar pertanyaan satu sesi, dipakai tab Pertanyaan di Catatan Kuliah.
 *
 * Alurnya:
 * 1. Cek sesinya ada.
 * 2. Cek yang meminta adalah dosen atau mahasiswa kelas itu.
 * 3. Cek sesinya sudah berakhir.
 * 4. Kalau belum direkap, rekap dulu.
 * 5. Kirim daftar pertanyaan dan jawabannya.
 */

const router = Router();

// GET /api/sessions/:id/questions. requireAuth memastikan pengguna sudah login.
router.get("/sessions/:id/questions", requireAuth, async (req, res) => {
  const sessionId = String(req.params.id);

  // 1. Cari sesi di PostgreSQL, sekalian ambil id dosen kelasnya.
  const session = await prisma.session.findUnique({
    where: { id: sessionId },
    include: { classroom: { select: { lecturerId: true } } },
  });
  if (!session) {
    // 404 = tidak ditemukan
    res.status(404).json({ data: null, message: "Sesi tidak ditemukan" });
    return;
  }

  // 2. Dosen kelas ini boleh langsung. Selain dosen, harus terdaftar di kelasnya.
  const isLecturer = session.classroom.lecturerId === req.userId;
  if (!isLecturer) {
    const enrollment = await prisma.enrollment.findUnique({
      where: {
        classroomId_userId: { classroomId: session.classroomId, userId: req.userId! },
      },
    });
    if (!enrollment) {
      // 403 = tidak punya akses
      res.status(403).json({ data: null, message: "Kamu bukan anggota kelas ini" });
      return;
    }
  }

  // 3. Pertanyaan baru bisa dilihat setelah sesi berakhir.
  if (session.status !== SessionStatus.ENDED) {
    // 409 = belum bisa diproses sekarang
    res.status(409).json({ data: null, message: "Sesi masih berjalan, pertanyaan belum direkap" });
    return;
  }

  // 4. Cadangan: kalau rekap saat sesi berakhir gagal, direkap ulang di sini.
  const alreadyRecapped = await prisma.sessionQuestion.count({ where: { sessionId } });
  if (alreadyRecapped === 0) {
    await recapSessionQuestions(sessionId);
  }

  // 5. Ambil pertanyaan urut dari yang paling awal, beserta nama mahasiswanya.
  const questions = await prisma.sessionQuestion.findMany({
    where: { sessionId },
    orderBy: { createdAt: "asc" },
    include: { student: { select: { name: true } } },
  });

  // Kirim hanya data yang dibutuhkan aplikasi. answerText bernilai null kalau tidak ada jawaban.
  res.json({
    data: questions.map((question) => ({
      id: question.id,
      studentName: question.student.name,
      text: question.text,
      isAnswered: question.isAnswered,
      answerText: question.answerText,
      createdAt: question.createdAt,
    })),
    message: "OK",
  });
});

export default router;
