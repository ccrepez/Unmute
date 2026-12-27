import { z } from 'zod';

// ID sesi harus berbentuk UUID.
export const sessionId = z.uuid('ID sesi tidak valid');
