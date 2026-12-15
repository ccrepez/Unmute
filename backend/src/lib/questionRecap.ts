import prisma from "./prisma";
import { readQuestionsWithAnswers } from "./questionAnswers";

export async function recapSessionQuestions(sessionId: string): Promise<number> {
  const questions = await readQuestionsWithAnswers(sessionId);

  const ids = [...new Set(questions.map((question) => question.studentId))];
  const users = ids.length
    ? await prisma.user.findMany({
        where: { OR: [{ id: { in: ids } }, { firebaseUid: { in: ids } }] },
        select: { id: true, firebaseUid: true },
      })
    : [];

  const userIdByKey = new Map<string, string>();
  for (const user of users) {
    userIdByKey.set(user.id, user.id);
    userIdByKey.set(user.firebaseUid, user.id);
  }

  const rows = questions.flatMap((question) => {
    const studentId = userIdByKey.get(question.studentId);
    if (!studentId) {
      return [];
    }
    return [
      {
        sessionId,
        studentId,
        text: question.text,
        isAnswered: question.isAnswered,
        answerText: question.answerText || null,
        createdAt: question.createdAt,
      },
    ];
  });

  await prisma.$transaction([
    prisma.sessionQuestion.deleteMany({ where: { sessionId } }),
    prisma.sessionQuestion.createMany({ data: rows }),
  ]);

  return rows.length;
}
