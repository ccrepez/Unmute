import { Timestamp } from "firebase-admin/firestore";
import prisma from "./prisma";
import { firestore } from "./firebase";

interface FirestoreQuestion {
  studentId: string;
  text: string;
  isAnswered: boolean;
  createdAt: Date;
}

function toDate(value: unknown): Date {
  if (value instanceof Timestamp) {
    return value.toDate();
  }
  if (value instanceof Date) {
    return value;
  }
  return new Date();
}

async function readFirestoreQuestions(sessionId: string): Promise<FirestoreQuestion[]> {
  const snapshot = await firestore
    .collection("sessions")
    .doc(sessionId)
    .collection("questions")
    .get();

  const questions: FirestoreQuestion[] = [];
  for (const doc of snapshot.docs) {
    const data = doc.data();
    const text = typeof data.text === "string" ? data.text.trim() : "";
    const studentId = typeof data.studentId === "string" ? data.studentId : "";
    if (!text || !studentId) {
      continue;
    }
    questions.push({
      studentId,
      text,
      isAnswered: data.isAnswered === true,
      createdAt: toDate(data.createdAt),
    });
  }
  return questions.sort((a, b) => a.createdAt.getTime() - b.createdAt.getTime());
}

export async function recapSessionQuestions(sessionId: string): Promise<number> {
  const questions = await readFirestoreQuestions(sessionId);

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
