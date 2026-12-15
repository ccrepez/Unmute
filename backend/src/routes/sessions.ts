import { Router } from "express";
import { FieldValue } from "firebase-admin/firestore";
import { Role, SessionStatus } from "@prisma/client";
import prisma from "../lib/prisma";
import { firestore } from "../lib/firebase";
import { requireAuth, requireRole } from "../middleware/auth";
import { recapSessionQuestions } from "../lib/questionRecap";
import { triggerSessionNotesGeneration } from "../lib/noteGenerator";

const router = Router();

function readText(value: unknown): string {
  if (typeof value !== "string") {
    return "";
  }
  return value.trim();
}

async function prepareRecap(sessionId: string) {
  try {
    await recapSessionQuestions(sessionId);
  } catch (err) {
    console.error(`Gagal merekap pertanyaan sesi ${sessionId}:`, err);
  }
  try {
    await triggerSessionNotesGeneration(sessionId);
  } catch (err) {
    console.error(`Gagal memulai pembuatan catatan sesi ${sessionId}:`, err);
  }
}

router.post("/sessions", requireAuth, requireRole(Role.DOSEN), async (req, res) => {
  const body = req.body || {};
  const classroomId = readText(body.classroomId);
  const title = readText(body.title);

  if (!classroomId || !title) {
    res.status(400).json({ data: null, message: "Kelas dan judul sesi wajib diisi" });
    return;
  }

  const classroom = await prisma.classroom.findUnique({ where: { id: classroomId } });
  if (!classroom) {
    res.status(404).json({ data: null, message: "Kelas tidak ditemukan" });
    return;
  }
  if (classroom.lecturerId !== req.userId) {
    res.status(403).json({ data: null, message: "Kamu bukan dosen kelas ini" });
    return;
  }

  const liveSession = await prisma.session.findFirst({
    where: { status: SessionStatus.LIVE, classroom: { lecturerId: req.userId } },
    include: { classroom: true },
  });
  if (liveSession && liveSession.classroomId !== classroomId) {
    res.status(409).json({
      data: null,
      message: `Kamu masih punya sesi yang berjalan di kelas ${liveSession.classroom.name}. Akhiri sesi itu dulu sebelum memulai sesi baru.`,
    });
    return;
  }
  if (liveSession) {
    res.json({
      data: { id: liveSession.id, title: liveSession.title, status: liveSession.status },
      message: "Melanjutkan sesi yang masih berjalan",
    });
    return;
  }

  const session = await prisma.session.create({
    data: { classroomId, title },
  });

  try {
    await firestore.collection("sessions").doc(session.id).set({
      classroomId,
      title,
      status: "LIVE",
      liveText: "",
      startedAt: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    await prisma.session.delete({ where: { id: session.id } });
    throw err;
  }

  res.status(201).json({
    data: { id: session.id, title: session.title, status: session.status },
    message: "Sesi dimulai",
  });
});

router.post("/sessions/:id/end", requireAuth, requireRole(Role.DOSEN), async (req, res) => {
  const sessionId = String(req.params.id);

  const session = await prisma.session.findUnique({
    where: { id: sessionId },
    include: { classroom: true },
  });
  if (!session) {
    res.status(404).json({ data: null, message: "Sesi tidak ditemukan" });
    return;
  }
  if (session.classroom.lecturerId !== req.userId) {
    res.status(403).json({ data: null, message: "Kamu bukan dosen kelas ini" });
    return;
  }
  if (session.status === SessionStatus.ENDED) {
    res.status(409).json({ data: null, message: "Sesi sudah diakhiri" });
    return;
  }

  await firestore.collection("sessions").doc(session.id).set(
    {
      status: "ENDED",
      liveText: "",
      endedAt: FieldValue.serverTimestamp(),
    },
    { merge: true },
  );

  const ended = await prisma.session.update({
    where: { id: session.id },
    data: { status: SessionStatus.ENDED, endedAt: new Date() },
  });

  await prepareRecap(ended.id);

  res.json({
    data: { id: ended.id, status: ended.status, endedAt: ended.endedAt },
    message: "Sesi diakhiri",
  });
});

export default router;
