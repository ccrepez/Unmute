import { Prisma } from '@prisma/client';
import { ErrorRequestHandler } from 'express';
import { ErrorResponse } from '../models/api.response';

export const errorHandler: ErrorRequestHandler = function errorHandler(error, _req, res, _next) {
  if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2025') {
    res.status(404).json({ data: null, message: 'Data tidak ditemukan' } satisfies ErrorResponse);
    return;
  }
  if (error instanceof SyntaxError && 'body' in error) {
    res.status(400).json({ data: null, message: 'Format JSON tidak valid' } satisfies ErrorResponse);
    return;
  }
  if (error?.type === 'entity.too.large') {
    res.status(413).json({ data: null, message: 'Ukuran request terlalu besar' } satisfies ErrorResponse);
    return;
  }
  console.error(error);
  res.status(500).json({ data: null, message: 'Terjadi kesalahan di server' } satisfies ErrorResponse);
};
