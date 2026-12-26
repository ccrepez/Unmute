import { Timestamp } from "firebase-admin/firestore";
import { firestore } from "./firebase";
import prisma from "./prisma";

/*
 * Student questions after a session:
 * - readSessionCaptions / readQuestionsWithAnswers read Firestore and work out the lecturer's spoken
 *   answer (captions between Jawab and Selesai menjawab).
 * - buildTranscriptWithAnswers puts each answered question right before its answer in the transcript.
 * - recapSessionQuestions copies the questions (and answers) into PostgreSQL when the session ends.
 */

export interface SessionCaption {
  seq: number;
  text: string;
  createdAt: Date | null;
}

export interface QuestionWithAnswer {
  studentId: string;
  studentName: string;
  text: string;
  isAnswered: boolean;
  createdAt: Date;
  answerStartedAt: Date | null;
  answeredAt: Date | null;
  answerText: string;
}

function toDate(value: unknown): Date | null {
  if (value instanceof Timestamp) {
    return value.toDate();
  }
  if (value instanceof Date) {
    return value;
  }
  return null;
}

export async function readSessionCaptions(sessionId: string): Promise<SessionCaption[]> {
  const snapshot = await firestore
    .collection("sessions")
    .doc(sessionId)
    .collection("captions")
    .orderBy("seq", "asc")
    .get();

  const captions: SessionCaption[] = [];
  for (const doc of snapshot.docs) {
    const data = doc.data();
    const text = typeof data.text === "string" ? data.text.trim() : "";
    if (!text) {
      continue;
    }
    captions.push({
      seq: typeof data.seq === "number" ? data.seq : 0,
      text,
      createdAt: toDate(data.createdAt),
    });
  }
  return captions;
}

/**
 * The lecturer's spoken answer: captions written between pressing Jawab (answerStartedAt)
 * and Selesai menjawab (answeredAt). Same rule as LiveQuestion.answerText in the Android app.
 */
function captionsForAnswer(
  question: Pick<QuestionWithAnswer, "answerStartedAt" | "answeredAt">,
  captions: SessionCaption[],
): SessionCaption[] {
  const start = question.answerStartedAt?.getTime();
  if (start === undefined) {
    return [];
  }
  const end = question.answeredAt?.getTime() ?? Number.POSITIVE_INFINITY;
  return captions.filter((caption) => {
    const at = caption.createdAt?.getTime();
    return at !== undefined && at >= start && at <= end;
  });
}

export async function readQuestionsWithAnswers(
  sessionId: string,
  captions?: SessionCaption[],
): Promise<QuestionWithAnswer[]> {
  const snapshot = await firestore
    .collection("sessions")
    .doc(sessionId)
    .collection("questions")
    .get();
  const sessionCaptions = captions ?? (await readSessionCaptions(sessionId));

  const questions: QuestionWithAnswer[] = [];
  for (const doc of snapshot.docs) {
    const data = doc.data();
    const text = typeof data.text === "string" ? data.text.trim() : "";
    const studentId = typeof data.studentId === "string" ? data.studentId : "";
    if (!text || !studentId) {
      continue;
    }
    const answerStartedAt = toDate(data.answerStartedAt);
    const answeredAt = toDate(data.answeredAt);
    // The lecturer's phone saves the spoken answer on Selesai menjawab; older questions fall back to the caption window.
    const savedAnswer = typeof data.answerText === "string" ? data.answerText.trim() : "";
    questions.push({
      studentId,
      studentName: typeof data.studentName === "string" ? data.studentName : "",
      text,
      isAnswered: data.isAnswered === true,
      createdAt: toDate(data.createdAt) ?? new Date(),
      answerStartedAt,
      answeredAt,
      answerText:
        savedAnswer ||
        captionsForAnswer({ answerStartedAt, answeredAt }, sessionCaptions)
          .map((caption) => caption.text)
          .join(" "),
    });
  }
  return questions.sort((a, b) => a.createdAt.getTime() - b.createdAt.getTime());
}

/**
 * Joins the captions into one transcript and puts each answered question right before the
 * lecturer's spoken answer, so the transcript reads as a question followed by its answer.
 */
export function buildTranscriptWithAnswers(
  captions: SessionCaption[],
  questions: QuestionWithAnswer[],
): string {
  const startsAt = new Map<number, QuestionWithAnswer[]>();
  const endsAt = new Set<number>();
  for (const question of questions) {
    const answer = captionsForAnswer(question, captions);
    if (answer.length === 0) {
      continue;
    }
    const first = answer[0].seq;
    startsAt.set(first, [...(startsAt.get(first) ?? []), question]);
    endsAt.add(answer[answer.length - 1].seq);
  }

  const blocks: string[] = [];
  let header = "";
  let parts: string[] = [];
  const flush = () => {
    if (parts.length > 0) {
      blocks.push(header + parts.join(" "));
    }
    header = "";
    parts = [];
  };

  for (const caption of captions) {
    const asked = startsAt.get(caption.seq);
    if (asked) {
      flush();
      header =
        asked
          .map((question) => `Pertanyaan dari ${question.studentName || "Mahasiswa"}: ${question.text}\n`)
          .join("") + "Jawaban dosen: ";
    }
    parts.push(caption.text);
    if (endsAt.has(caption.seq)) {
      flush();
    }
  }
  flush();
  return blocks.join("\n\n");
}

// --- Recap into PostgreSQL ---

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
