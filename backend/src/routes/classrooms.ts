import { Router } from 'express';
import { Role } from '@prisma/client';
import * as controller from '../controllers/classroom.controller';
import { requireAuth, requireRole } from '../middleware/auth';

const router = Router();
router.get('/classrooms', requireAuth, controller.list);
router.get('/classrooms/:id', requireAuth, controller.get);
router.post('/classrooms', requireAuth, requireRole(Role.DOSEN), controller.create);
router.post('/classrooms/join', requireAuth, requireRole(Role.MAHASISWA), controller.join);
router.patch('/classrooms/:id', requireAuth, requireRole(Role.DOSEN), controller.update);
router.delete('/classrooms/:id', requireAuth, requireRole(Role.DOSEN), controller.remove);

export default router;
