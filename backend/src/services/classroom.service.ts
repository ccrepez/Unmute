import { randomInt } from 'node:crypto';
import { Prisma, Role, SessionStatus } from '@prisma/client';
import type { z } from 'zod';
import prisma from '../lib/prisma';
import type { classroomInput } from '../validations/classroom.validation';

const JOIN_CODE_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ';
const JOIN_CODE_LENGTH = 6;
const MAX_CODE_ATTEMPTS = 5;

function generateJoinCode(): string {
  let code = '';
  for (let i = 0; i < JOIN_CODE_LENGTH; i++) {
    code += JOIN_CODE_ALPHABET[randomInt(JOIN_CODE_ALPHABET.length)];
  }
  return code;
}

function isUniqueConstraintError(error: unknown): boolean {
  return error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2002';
}

export const classroomService = {
  list(userId: string, role: Role) {
    const where: Prisma.ClassroomWhereInput =
      role === Role.DOSEN
        ? { lecturerId: userId }
        : { enrollments: { some: { userId } } };

    return prisma.classroom.findMany({
      where,
      orderBy: { name: 'asc' },
      include: {
        lecturer: { select: { name: true } },
        _count: { select: { enrollments: true } },
        enrollments: {
          where: { userId },
          take: 1,
          select: { joinedAt: true },
        },
        sessions: {
          orderBy: { startedAt: 'desc' },
          select: { id: true, status: true, startedAt: true },
        },
      },
    });
  },
  getDetail(id: string) {
    return prisma.classroom.findUnique({
      where: { id },
      include: {
        lecturer: { select: { name: true } },
        _count: { select: { enrollments: true } },
        sessions: {
          orderBy: { startedAt: 'desc' },
          select: { id: true, title: true, status: true, startedAt: true, endedAt: true },
        },
      },
    });
  },
  findById(id: string) {
    return prisma.classroom.findUnique({ where: { id } });
  },
  findByIdWithLiveSession(id: string) {
    return prisma.classroom.findUnique({
      where: { id },
      include: {
        sessions: {
          where: { status: SessionStatus.LIVE },
          take: 1,
          select: { id: true },
        },
      },
    });
  },
  findByJoinCode(joinCode: string) {
    return prisma.classroom.findUnique({ where: { joinCode } });
  },
  findEnrollment(classroomId: string, userId: string) {
    return prisma.enrollment.findUnique({
      where: { classroomId_userId: { classroomId, userId } },
    });
  },
  async create(lecturerId: string, data: z.infer<typeof classroomInput>) {
    for (let attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
      try {
        return await prisma.classroom.create({
          data: {
            name: data.name,
            courseCode: data.courseCode,
            joinCode: generateJoinCode(),
            lecturerId,
          },
        });
      } catch (error) {
        if (isUniqueConstraintError(error) && attempt < MAX_CODE_ATTEMPTS - 1) {
          continue;
        }
        throw error;
      }
    }
    throw new Error('Gagal membuat kode gabung unik untuk kelas');
  },
  join(classroomId: string, userId: string) {
    return prisma.enrollment.create({
      data: { classroomId, userId },
    });
  },
  update(id: string, data: z.infer<typeof classroomInput>) {
    return prisma.classroom.update({
      where: { id },
      data: { name: data.name, courseCode: data.courseCode },
    });
  },
  remove(id: string) {
    return prisma.classroom.delete({ where: { id } });
  },
};
