import { Router } from 'express';
import { Role } from '@prisma/client';
import * as controller from '../controllers/session.controller';
import { requireAuth, requireRole } from '../middleware/auth';

const router = Router();
router.post('/sessions', requireAuth, requireRole(Role.DOSEN), controller.start);
router.post('/sessions/:id/end', requireAuth, requireRole(Role.DOSEN), controller.end);

export default router;
