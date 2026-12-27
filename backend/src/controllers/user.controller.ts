import { NextFunction, Request, Response } from 'express';
import { ApiResponse, ErrorResponse } from '../models/api.response';
import { toUserProfileResponse, UserProfileResponse } from '../models/user.response';
import { userService as service } from '../services/user.service';
import {
  saveProfile as saveProfileSchema,
  updateProfile as updateProfileSchema,
  validateUcEmail,
} from '../validations/user.validation';

export async function saveProfile(req: Request, res: Response, next: NextFunction) {
  const input = saveProfileSchema.safeParse(req.body);
  if (!input.success) {
    const message = input.error.issues[0]?.message ?? 'Input tidak valid';
    return res.status(400).json({ data: null, message } satisfies ErrorResponse);
  }

  const { uid, email: tokenEmail } = req.firebase!;
  const email = (tokenEmail ?? input.data.email ?? '').trim().toLowerCase();
  if (!email) {
    return res.status(400).json({
      data: null,
      message: 'Email tidak ditemukan di akun Firebase',
    } satisfies ErrorResponse);
  }

  const emailError = validateUcEmail(email, input.data.role);
  if (emailError) {
    return res.status(400).json({ data: null, message: emailError } satisfies ErrorResponse);
  }

  try {
    const existing = await service.findByFirebaseUid(uid);
    if (existing) {
      const updated = await service.updateName(existing.id, input.data.name);
      return res.json({
        data: toUserProfileResponse(updated),
        message: 'Profil diperbarui',
      } satisfies ApiResponse<UserProfileResponse>);
    }

    const emailOwner = await service.findByEmail(email);
    if (emailOwner) {
      return res.status(409).json({
        data: null,
        message: 'Email sudah dipakai akun lain',
      } satisfies ErrorResponse);
    }

    const user = await service.create({
      firebaseUid: uid,
      email,
      name: input.data.name,
      role: input.data.role,
    });
    return res.status(201).json({
      data: toUserProfileResponse(user),
      message: 'Profil berhasil disimpan',
    } satisfies ApiResponse<UserProfileResponse>);
  } catch (error) {
    return next(error);
  }
}

export async function getProfile(req: Request, res: Response, next: NextFunction) {
  try {
    return res.json({
      data: req.user!,
      message: 'OK',
    } satisfies ApiResponse<UserProfileResponse>);
  } catch (error) {
    return next(error);
  }
}

export async function updateName(req: Request, res: Response, next: NextFunction) {
  const input = updateProfileSchema.safeParse(req.body);
  if (!input.success) {
    const message = input.error.issues[0]?.message ?? 'Nama wajib diisi';
    return res.status(400).json({ data: null, message } satisfies ErrorResponse);
  }

  try {
    const updated = await service.updateName(req.userId!, input.data.name);
    return res.json({
      data: toUserProfileResponse(updated),
      message: 'Nama berhasil diubah',
    } satisfies ApiResponse<UserProfileResponse>);
  } catch (error) {
    return next(error);
  }
}