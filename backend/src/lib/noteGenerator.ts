import { NoteStatus, Prisma } from "@prisma/client";
import prisma from "./prisma";
import { firestore } from "./firebase";
import {
  buildLectureNotesPrompt,
  LectureNotesSummary,
  PromptQuestion,
} from "./notesPrompt";
import {
  buildTranscriptWithAnswers,
  readQuestionsWithAnswers,
  readSessionCaptions,
} from "./questionAnswers";

const DEFAULT_GEMINI_MODEL = "gemini-2.5-flash";

interface GeminiParsedResponse extends LectureNotesSummary {
  cleanedTranscript?: string;
}

const activeGenerations = new Set<string>();

async function readFirestoreTranscript(sessionId: string): Promise<string> {
  // Questions the lecturer answered with the Jawab button appear right before their answer.
  const captions = await readSessionCaptions(sessionId);
  const questions = await readQuestionsWithAnswers(sessionId, captions);
  return buildTranscriptWithAnswers(captions, questions);
}

async function readSessionQuestions(sessionId: string): Promise<PromptQuestion[]> {
  const dbQuestions = await prisma.sessionQuestion.findMany({
    where: { sessionId },
    orderBy: { createdAt: "asc" },
    select: { text: true, isAnswered: true },
  });

  if (dbQuestions.length > 0) {
    return dbQuestions;
  }

  const snapshot = await firestore
    .collection("sessions")
    .doc(sessionId)
    .collection("questions")
    .get();

  const questions: PromptQuestion[] = [];
  for (const doc of snapshot.docs) {
    const data = doc.data();
    const text = typeof data.text === "string" ? data.text.trim() : "";
    if (!text) {
      continue;
    }
    questions.push({
      text,
      isAnswered: data.isAnswered === true,
    });
  }
  return questions;
}

function toStringArray(value: unknown): string[] {
  if (!Array.isArray(value)) {
    return [];
  }
  return value
    .filter((item): item is string => typeof item === "string")
    .map((item) => item.trim())
    .filter((item) => item.length > 0);
}

function toTermsArray(value: unknown): Array<{ term: string; definition: string }> {
  if (!Array.isArray(value)) {
    return [];
  }
  const terms: Array<{ term: string; definition: string }> = [];
  for (const item of value) {
    if (!item || typeof item !== "object") {
      continue;
    }
    const record = item as Record<string, unknown>;
    const term = typeof record.term === "string" ? record.term.trim() : "";
    const definition = typeof record.definition === "string" ? record.definition.trim() : "";
    if (term && definition) {
      terms.push({ term, definition });
    }
  }
  return terms;
}

function parseGeminiJson(rawText: string): GeminiParsedResponse {
  const cleaned = rawText
    .trim()
    .replace(/^```json\s*/i, "")
    .replace(/^```\s*/i, "")
    .replace(/\s*```$/i, "")
    .trim();

  const parsed = JSON.parse(cleaned) as Record<string, unknown>;
  const summary = typeof parsed.summary === "string" ? parsed.summary.trim() : "";
  if (!summary) {
    throw new Error("Respons Gemini tidak memiliki field summary");
  }

  return {
    cleanedTranscript:
      typeof parsed.cleanedTranscript === "string" ? parsed.cleanedTranscript.trim() : undefined,
    summary,
    keyPoints: toStringArray(parsed.keyPoints),
    terms: toTermsArray(parsed.terms),
    tasksAndAnnouncements: toStringArray(parsed.tasksAndAnnouncements),
  };
}

async function callGeminiApi(prompt: string): Promise<GeminiParsedResponse> {
  const apiKey = process.env.GEMINI_API_KEY?.trim();
  if (!apiKey) {
    throw new Error("GEMINI_API_KEY belum diisi di file .env");
  }

  const model = process.env.GEMINI_MODEL?.trim() || DEFAULT_GEMINI_MODEL;
  const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;

  const response = await fetch(url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": apiKey,
    },
    body: JSON.stringify({
      contents: [{ parts: [{ text: prompt }] }],
      generationConfig: {
        responseMimeType: "application/json",
        temperature: 0.3,
      },
    }),
  });

  if (!response.ok) {
    const errorText = await response.text();
    throw new Error(`Gemini API error (${response.status}): ${errorText}`);
  }

  const body = (await response.json()) as {
    candidates?: Array<{
      content?: {
        parts?: Array<{ text?: string }>;
      };
    }>;
  };

  const rawText = body.candidates?.[0]?.content?.parts?.[0]?.text;
  if (!rawText) {
    throw new Error("Gemini API mengembalikan respons kosong");
  }

  return parseGeminiJson(rawText);
}

export async function generateSessionNotes(sessionId: string): Promise<void> {
  if (activeGenerations.has(sessionId)) {
    return;
  }
  activeGenerations.add(sessionId);

  try {
    const session = await prisma.session.findUnique({
      where: { id: sessionId },
      select: { id: true, title: true },
    });
    if (!session) {
      return;
    }

    const existing = await prisma.sessionNote.findUnique({
      where: { sessionId },
      select: { transcript: true },
    });

    const firestoreTranscript = await readFirestoreTranscript(sessionId);
    const rawTranscript = firestoreTranscript || existing?.transcript || "";

    await prisma.sessionNote.upsert({
      where: { sessionId },
      create: {
        sessionId,
        transcript: rawTranscript,
        status: NoteStatus.PROCESSING,
      },
      update: {
        transcript: rawTranscript,
        status: NoteStatus.PROCESSING,
        summary: Prisma.DbNull,
      },
    });

    if (!rawTranscript.trim()) {
      const emptySummary: LectureNotesSummary = {
        summary: "Belum ada transkrip yang terekam pada sesi ini.",
        keyPoints: [],
        terms: [],
        tasksAndAnnouncements: [],
      };
      await prisma.sessionNote.update({
        where: { sessionId },
        data: {
          status: NoteStatus.READY,
          summary: emptySummary as unknown as Prisma.InputJsonValue,
        },
      });
      return;
    }

    const questions = await readSessionQuestions(sessionId);
    const prompt = buildLectureNotesPrompt(session.title, rawTranscript, questions);
    const aiResult = await callGeminiApi(prompt);

    const summaryPayload: LectureNotesSummary = {
      summary: aiResult.summary,
      keyPoints: aiResult.keyPoints,
      terms: aiResult.terms,
      tasksAndAnnouncements: aiResult.tasksAndAnnouncements,
    };

    await prisma.sessionNote.update({
      where: { sessionId },
      data: {
        transcript: aiResult.cleanedTranscript || rawTranscript,
        summary: summaryPayload as unknown as Prisma.InputJsonValue,
        status: NoteStatus.READY,
      },
    });
  } catch (err) {
    console.error(`[noteGenerator] Gagal membuat catatan sesi ${sessionId}:`, err);
    await prisma.sessionNote
      .update({
        where: { sessionId },
        data: { status: NoteStatus.FAILED },
      })
      .catch(() => {});
  } finally {
    activeGenerations.delete(sessionId);
  }
}

export async function triggerSessionNotesGeneration(sessionId: string): Promise<void> {
  const existing = await prisma.sessionNote.findUnique({
    where: { sessionId },
    select: { transcript: true },
  });

  await prisma.sessionNote.upsert({
    where: { sessionId },
    create: {
      sessionId,
      transcript: existing?.transcript ?? "",
      status: NoteStatus.PROCESSING,
    },
    update: {
      status: NoteStatus.PROCESSING,
      summary: Prisma.DbNull,
    },
  });

  void generateSessionNotes(sessionId);
}
