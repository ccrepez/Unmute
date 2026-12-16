import cors from 'cors';
import express, { Request, Response } from 'express';
import { errorHandler } from './middleware/error-handler';
import { ApiResponse, ErrorResponse } from './models/api.response';
import classroomsRouter from './routes/classrooms';
import notesRouter from './routes/notes';
import questionsRouter from './routes/questions';
import sessionsRouter from './routes/sessions';
import usersRouter from './routes/users';

const app = express();

app.use(cors());
app.use(express.json());

app.get('/api/health', function health(_req: Request, res: Response) {
  res.json({ data: { status: 'ok' }, message: 'Server Unmute berjalan' } satisfies ApiResponse<{ status: string }>);
});

app.use('/api', usersRouter);
app.use('/api', classroomsRouter);
app.use('/api', sessionsRouter);
app.use('/api', questionsRouter);
app.use('/api', notesRouter);

app.use(function notFound(_req: Request, res: Response) {
  res.status(404).json({ data: null, message: 'Endpoint tidak ditemukan' } satisfies ErrorResponse);
});

app.use(errorHandler);

export default app;
