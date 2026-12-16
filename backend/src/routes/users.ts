import { Router } from 'express';
import * as controller from '../controllers/user.controller';
import { requireAuth, verifyFirebaseToken } from '../middleware/auth';

const router = Router();
router.post('/users/me', verifyFirebaseToken, controller.saveProfile);
router.get('/users/me', requireAuth, controller.getProfile);
router.patch('/users/me', requireAuth, controller.updateName);

export default router;
