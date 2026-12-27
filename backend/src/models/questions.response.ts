import { SessionQuestion } from '@prisma/client';

// Bentuk satu pertanyaan yang dikirim ke aplikasi.
export interface SessionQuestionResponse {
  id: string;
  studentName: string;
  text: string;
  isAnswered: boolean;
  answerText: string | null;
  createdAt: Date;
}

// Mengubah data dari database menjadi bentuk di atas. answerText null kalau tidak ada jawaban.
export function toSessionQuestionResponse(
  question: SessionQuestion & { student: { name: string } },
): SessionQuestionResponse {
  return {
    id: question.id,
    studentName: question.student.name,
    text: question.text,
    isAnswered: question.isAnswered,
    answerText: question.answerText,
    createdAt: question.createdAt,
  };
}
