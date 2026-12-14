import crypto from "crypto";
import { Router } from "express";
import { Prisma, Role, SessionStatus } from "@prisma/client";
import prisma from "../lib/prisma";
import { requireAuth, requireRole } from "../middleware/auth";

const router = Router();

const JOIN_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ";
const JOIN_CODE_LENGTH = 6;
const MAX_CODE_ATTEMPTS = 5;

function generateJoinCode(): string {
  let code = "";
  for (let i = 0; i < JOIN_CODE_LENGTH; i++) {
    code += JOIN_CODE_ALPHABET[crypto.randomInt(JOIN_CODE_ALPHABET.length)];
  }
  return code;
}

function isUniqueConstraintError(err: unknown): boolean {
  return err instanceof Prisma.PrismaClientKnownRequestError && err.code === "P2002";
}

router.get("/classrooms", requireAuth, async (req, res) => {
  const where: Prisma.ClassroomWhereInput =
    req.role === Role.DOSEN
      ? { lecturerId: req.userId! }
      : { enrollments: { some: { userId: req.userId! } } };

  const classrooms = await prisma.classroom.findMany({
    where,
    orderBy: { name: "asc" },
    include: {
      lecturer: { select: { name: true } },
      enrollments: {
        where: { userId: req.userId! },
        take: 1,
        select: { joinedAt: true },
      },
      sessions: {
        orderBy: { startedAt: "desc" },
        select: { id: true, status: true, startedAt: true },
      },
    },
  });

  const data = classrooms
    .map((classroom) => {
      const liveSession = classroom.sessions.find((s) => s.status === SessionStatus.LIVE);
      const latestSessionAt = classroom.sessions[0]?.startedAt ?? null;
      const joinedAt = classroom.enrollments[0]?.joinedAt ?? null;
      const latestActivityAt =
        latestSessionAt && joinedAt
          ? latestSessionAt > joinedAt
            ? latestSessionAt
            : joinedAt
          : (latestSessionAt ?? joinedAt);

      return {
        id: classroom.id,
        name: classroom.name,
        courseCode: classroom.courseCode,
        lecturerName: classroom.lecturer.name,
        liveSessionId: liveSession?.id ?? null,
        latestActivityAt: latestActivityAt ? latestActivityAt.toISOString() : null,
      };
    })
    .sort((a, b) => Number(b.liveSessionId !== null) - Number(a.liveSessionId !== null));

  res.json({ data, message: "OK" });
});

router.get("/classrooms/:id", requireAuth, async (req, res) => {
  const classroomId = String(req.params.id);

  const classroom = await prisma.classroom.findUnique({
    where: { id: classroomId },
    include: {
      lecturer: { select: { name: true } },
      _count: { select: { enrollments: true } },
      sessions: {
        orderBy: { startedAt: "desc" },
        select: { id: true, title: true, status: true, startedAt: true, endedAt: true },
      },
    },
  });

  if (!classroom) {
    res.status(404).json({ data: null, message: "Kelas tidak ditemukan" });
    return;
  }

  const isLecturer = classroom.lecturerId === req.userId;
  if (!isLecturer) {
    const enrollment = await prisma.enrollment.findUnique({
      where: {
        classroomId_userId: { classroomId: classroom.id, userId: req.userId! },
      },
    });
    if (!enrollment) {
      res.status(403).json({ data: null, message: "Kamu bukan anggota kelas ini" });
      return;
    }
  }

  const liveSession = classroom.sessions.find((session) => session.status === SessionStatus.LIVE);
  const endedSessions = classroom.sessions.filter((session) => session.status === SessionStatus.ENDED);

  res.json({
    data: {
      id: classroom.id,
      name: classroom.name,
      courseCode: classroom.courseCode,
      joinCode: classroom.joinCode,
      lecturerName: classroom.lecturer.name,
      memberCount: classroom._count.enrollments,
      liveSessionId: liveSession?.id ?? null,
      sessions: endedSessions,
    },
    message: "OK",
  });
});

router.post("/classrooms", requireAuth, requireRole(Role.DOSEN), async (req, res) => {
  const name = typeof req.body?.name === "string" ? req.body.name.trim() : "";
  const courseCode = typeof req.body?.courseCode === "string" ? req.body.courseCode.trim() : "";

  if (!name || !courseCode) {
    res.status(400).json({ data: null, message: "Nama kelas dan kode mata kuliah wajib diisi" });
    return;
  }

  for (let attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
    try {
      const classroom = await prisma.classroom.create({
        data: {
          name,
          courseCode,
          joinCode: generateJoinCode(),
          lecturerId: req.userId!,
        },
      });
      res.status(201).json({
        data: { id: classroom.id, joinCode: classroom.joinCode },
        message: "Kelas berhasil dibuat",
      });
      return;
    } catch (err) {
      if (isUniqueConstraintError(err) && attempt < MAX_CODE_ATTEMPTS - 1) {
        continue;
      }
      throw err;
    }
  }
});

router.post("/classrooms/join", requireAuth, requireRole(Role.MAHASISWA), async (req, res) => {
  const rawCode = typeof req.body?.joinCode === "string" ? req.body.joinCode : "";
  const joinCode = rawCode.trim().toUpperCase();

  if (!joinCode) {
    res.status(400).json({ data: null, message: "Kode kelas wajib diisi" });
    return;
  }

  const classroom = await prisma.classroom.findUnique({ where: { joinCode } });
  if (!classroom) {
    res.status(404).json({ data: null, message: "Kode kelas tidak ditemukan" });
    return;
  }

  const existing = await prisma.enrollment.findUnique({
    where: {
      classroomId_userId: { classroomId: classroom.id, userId: req.userId! },
    },
  });
  if (existing) {
    res.status(409).json({ data: null, message: "Kamu sudah tergabung di kelas ini" });
    return;
  }

  await prisma.enrollment.create({
    data: { classroomId: classroom.id, userId: req.userId! },
  });

  res.status(201).json({
    data: { classroomId: classroom.id },
    message: "Berhasil bergabung ke kelas",
  });
});

router.patch("/classrooms/:id", requireAuth, requireRole(Role.DOSEN), async (req, res) => {
  const classroomId = String(req.params.id);
  const name = typeof req.body?.name === "string" ? req.body.name.trim() : "";
  const courseCode = typeof req.body?.courseCode === "string" ? req.body.courseCode.trim() : "";

  if (!name || !courseCode) {
    res.status(400).json({ data: null, message: "Nama kelas dan kode mata kuliah wajib diisi" });
    return;
  }

  const classroom = await prisma.classroom.findUnique({ where: { id: classroomId } });
  if (!classroom) {
    res.status(404).json({ data: null, message: "Kelas tidak ditemukan" });
    return;
  }
  if (classroom.lecturerId !== req.userId) {
    res.status(403).json({ data: null, message: "Kamu tidak punya akses mengubah kelas ini" });
    return;
  }

  const updated = await prisma.classroom.update({
    where: { id: classroomId },
    data: { name, courseCode },
  });

  res.json({
    data: { id: updated.id, name: updated.name, courseCode: updated.courseCode },
    message: "Kelas berhasil diperbarui",
  });
});

router.delete("/classrooms/:id", requireAuth, requireRole(Role.DOSEN), async (req, res) => {
  const classroomId = String(req.params.id);

  const classroom = await prisma.classroom.findUnique({
    where: { id: classroomId },
    include: {
      sessions: {
        where: { status: SessionStatus.LIVE },
        take: 1,
        select: { id: true },
      },
    },
  });

  if (!classroom) {
    res.status(404).json({ data: null, message: "Kelas tidak ditemukan" });
    return;
  }
  if (classroom.lecturerId !== req.userId) {
    res.status(403).json({ data: null, message: "Kamu tidak punya akses menghapus kelas ini" });
    return;
  }
  if (classroom.sessions.length > 0) {
    res.status(409).json({
      data: null,
      message: "Kelas yang sedang LIVE tidak boleh dihapus. Akhiri sesi terlebih dahulu.",
    });
    return;
  }

  await prisma.classroom.delete({ where: { id: classroomId } });

  res.json({
    data: { id: classroomId },
    message: "Kelas berhasil dihapus",
  });
});

export default router;