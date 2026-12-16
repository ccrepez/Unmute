import { NextFunction, Request, Response } from 'express';
import { ApiResponse, ErrorResponse } from '../models/api.response';
import {
  ClassroomDetailResponse,
  ClassroomSummaryResponse,
  CreateClassroomResponse,
  DeleteClassroomResponse,
  JoinClassroomResponse,
  toClassroomDetailResponse,
  toClassroomSummaryResponse,
  UpdateClassroomResponse,
} from '../models/classroom.response';
import { classroomService as service } from '../services/classroom.service';
import { classroomId, classroomInput, joinClassroom } from '../validations/classroom.validation';

function idFrom(req: Request): string | null {
  const parsed = classroomId.safeParse(req.params.id);
  return parsed.success ? parsed.data : null;
}

export async function list(req: Request, res: Response, next: NextFunction) {
  try {
    const classrooms = await service.list(req.userId!, req.role!);
    const data = classrooms
      .map(toClassroomSummaryResponse)
      .sort((a, b) => Number(b.liveSessionId !== null) - Number(a.liveSessionId !== null));
    return res.json({
      data,
      message: 'OK',
    } satisfies ApiResponse<ClassroomSummaryResponse[]>);
  } catch (error) {
    return next(error);
  }
}

export async function get(req: Request, res: Response, next: NextFunction) {
  const id = idFrom(req);
  if (id === null) {
    return res.status(400).json({ data: null, message: 'ID kelas tidak valid' } satisfies ErrorResponse);
  }

  try {
    const classroom = await service.getDetail(id);
    if (!classroom) {
      return res.status(404).json({ data: null, message: 'Kelas tidak ditemukan' } satisfies ErrorResponse);
    }

    const isLecturer = classroom.lecturerId === req.userId;
    if (!isLecturer) {
      const enrollment = await service.findEnrollment(classroom.id, req.userId!);
      if (!enrollment) {
        return res.status(403).json({
          data: null,
          message: 'Kamu bukan anggota kelas ini',
        } satisfies ErrorResponse);
      }
    }

    return res.json({
      data: toClassroomDetailResponse(classroom),
      message: 'OK',
    } satisfies ApiResponse<ClassroomDetailResponse>);
  } catch (error) {
    return next(error);
  }
}

export async function create(req: Request, res: Response, next: NextFunction) {
  const input = classroomInput.safeParse(req.body);
  if (!input.success) {
    const message = input.error.issues[0]?.message ?? 'Nama kelas dan kode mata kuliah wajib diisi';
    return res.status(400).json({ data: null, message } satisfies ErrorResponse);
  }

  try {
    const classroom = await service.create(req.userId!, input.data);
    return res.status(201).json({
      data: { id: classroom.id, joinCode: classroom.joinCode },
      message: 'Kelas berhasil dibuat',
    } satisfies ApiResponse<CreateClassroomResponse>);
  } catch (error) {
    return next(error);
  }
}

export async function join(req: Request, res: Response, next: NextFunction) {
  const input = joinClassroom.safeParse(req.body);
  if (!input.success) {
    const message = input.error.issues[0]?.message ?? 'Kode kelas wajib diisi';
    return res.status(400).json({ data: null, message } satisfies ErrorResponse);
  }

  try {
    const classroom = await service.findByJoinCode(input.data.joinCode);
    if (!classroom) {
      return res.status(404).json({ data: null, message: 'Kode kelas tidak ditemukan' } satisfies ErrorResponse);
    }

    const existing = await service.findEnrollment(classroom.id, req.userId!);
    if (existing) {
      return res.status(409).json({
        data: null,
        message: 'Kamu sudah tergabung di kelas ini',
      } satisfies ErrorResponse);
    }

    await service.join(classroom.id, req.userId!);
    return res.status(201).json({
      data: { classroomId: classroom.id },
      message: 'Berhasil bergabung ke kelas',
    } satisfies ApiResponse<JoinClassroomResponse>);
  } catch (error) {
    return next(error);
  }
}

export async function update(req: Request, res: Response, next: NextFunction) {
  const id = idFrom(req);
  if (id === null) {
    return res.status(400).json({ data: null, message: 'ID kelas tidak valid' } satisfies ErrorResponse);
  }

  const input = classroomInput.safeParse(req.body);
  if (!input.success) {
    const message = input.error.issues[0]?.message ?? 'Nama kelas dan kode mata kuliah wajib diisi';
    return res.status(400).json({ data: null, message } satisfies ErrorResponse);
  }

  try {
    const classroom = await service.findById(id);
    if (!classroom) {
      return res.status(404).json({ data: null, message: 'Kelas tidak ditemukan' } satisfies ErrorResponse);
    }
    if (classroom.lecturerId !== req.userId) {
      return res.status(403).json({
        data: null,
        message: 'Kamu tidak punya akses mengubah kelas ini',
      } satisfies ErrorResponse);
    }

    const updated = await service.update(id, input.data);
    return res.json({
      data: { id: updated.id, name: updated.name, courseCode: updated.courseCode },
      message: 'Kelas berhasil diperbarui',
    } satisfies ApiResponse<UpdateClassroomResponse>);
  } catch (error) {
    return next(error);
  }
}

export async function remove(req: Request, res: Response, next: NextFunction) {
  const id = idFrom(req);
  if (id === null) {
    return res.status(400).json({ data: null, message: 'ID kelas tidak valid' } satisfies ErrorResponse);
  }

  try {
    const classroom = await service.findByIdWithLiveSession(id);
    if (!classroom) {
      return res.status(404).json({ data: null, message: 'Kelas tidak ditemukan' } satisfies ErrorResponse);
    }
    if (classroom.lecturerId !== req.userId) {
      return res.status(403).json({
        data: null,
        message: 'Kamu tidak punya akses menghapus kelas ini',
      } satisfies ErrorResponse);
    }
    if (classroom.sessions.length > 0) {
      return res.status(409).json({
        data: null,
        message: 'Kelas yang sedang LIVE tidak boleh dihapus. Akhiri sesi terlebih dahulu.',
      } satisfies ErrorResponse);
    }

    await service.remove(id);
    return res.json({
      data: { id },
      message: 'Kelas berhasil dihapus',
    } satisfies ApiResponse<DeleteClassroomResponse>);
  } catch (error) {
    return next(error);
  }
}
