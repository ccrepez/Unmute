import { Router } from "express";
import { NoteStatus, Role, SessionStatus } from "@prisma/client";
import prisma from "../lib/prisma";
import { requireAuth, requireRole } from "../middleware/auth";
import { triggerSessionNotesGeneration } from "../lib/noteGenerator";

const router = Router();

router.get("/sessions/:id/notes", requireAuth, async (req, res) => {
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
    res.status(409).json({ data: null, message: "Sesi masih berjalan, catatan belum tersedia" });
    return;
  }

  let note = await prisma.sessionNote.findUnique({
    where: { sessionId },
  });

  if (!note) {
    await triggerSessionNotesGeneration(sessionId);
    note = await prisma.sessionNote.findUnique({
      where: { sessionId },
    });
  }

  res.json({
    data: {
      title: session.title,
      status: note?.status ?? NoteStatus.PROCESSING,
      transcript: note?.transcript ?? "",
      summary: note?.summary ?? null,
    },
    message: "OK",
  });
});

router.post(
  "/sessions/:id/notes/regenerate",
  requireAuth,
  requireRole(Role.DOSEN),
  async (req, res) => {
    const sessionId = String(req.params.id);

    const session = await prisma.session.findUnique({
      where: { id: sessionId },
      include: { classroom: { select: { lecturerId: true } } },
    });
    if (!session) {
      res.status(404).json({ data: null, message: "Sesi tidak ditemukan" });
      return;
    }
    if (session.classroom.lecturerId !== req.userId) {
      res.status(403).json({ data: null, message: "Kamu bukan dosen kelas ini" });
      return;
    }
    if (session.status !== SessionStatus.ENDED) {
      res.status(409).json({ data: null, message: "Sesi masih berjalan, belum bisa membuat catatan" });
      return;
    }

    await triggerSessionNotesGeneration(sessionId);

    res.json({
      data: { status: NoteStatus.PROCESSING },
      message: "Pembuatan ulang catatan sedang diproses",
    });
  },
);

export default router;
