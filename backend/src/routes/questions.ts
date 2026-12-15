import { Router } from "express";
import { SessionStatus } from "@prisma/client";
import prisma from "../lib/prisma";
import { requireAuth } from "../middleware/auth";
import { recapSessionQuestions } from "../lib/questionRecap";

const router = Router();

router.get("/sessions/:id/questions", requireAuth, async (req, res) => {
  const sessionId = String(req.params.id);

  const session = await prisma.session.findUnique({
    where: { id: sessionId },
    include: { classroom: { select: { lecturerId: true } } },
  });
  if (!session) {
    res.status(404).json({ data: null, message: "Sesi tidak ditemukan" });
    return;
  }

  const isLecturer = session.classroom.lecturerId === req.userId;
  if (!isLecturer) {
    const enrollment = await prisma.enrollment.findUnique({
      where: {
        classroomId_userId: { classroomId: session.classroomId, userId: req.userId! },
      },
    });
    if (!enrollment) {
      res.status(403).json({ data: null, message: "Kamu bukan anggota kelas ini" });
      return;
    }
  }

  if (session.status !== SessionStatus.ENDED) {
    res.status(409).json({ data: null, message: "Sesi masih berjalan, pertanyaan belum direkap" });
    return;
  }

  const alreadyRecapped = await prisma.sessionQuestion.count({ where: { sessionId } });
  if (alreadyRecapped === 0) {
    await recapSessionQuestions(sessionId);
  }

  const questions = await prisma.sessionQuestion.findMany({
    where: { sessionId },
    orderBy: { createdAt: "asc" },
    include: { student: { select: { name: true } } },
  });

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
