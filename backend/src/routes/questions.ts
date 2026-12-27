import { Router } from 'express';
import * as controller from '../controllers/questions.controller';
import { requireAuth } from '../middleware/auth';

const router = Router();
// requireAuth memastikan pengguna sudah login sebelum masuk ke controller.
router.get('/sessions/:id/questions', requireAuth, controller.list);

export default router;
