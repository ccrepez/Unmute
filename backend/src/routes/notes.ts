import { Router } from 'express';
import { Role } from '@prisma/client';
import * as controller from '../controllers/notes.controller';
import { requireAuth, requireRole } from '../middleware/auth';

const router = Router();
router.get('/sessions/:id/notes', requireAuth, controller.get);
router.post('/sessions/:id/notes/regenerate', requireAuth, requireRole(Role.DOSEN), controller.regenerate);

export default router;
