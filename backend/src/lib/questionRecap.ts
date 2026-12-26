import { Timestamp } from "firebase-admin/firestore";
import { firestore } from "./firebase";
import prisma from "./prisma";

/*
 * File ini mengurus pertanyaan mahasiswa setelah sesi berakhir.
 *
 * Alurnya:
 * 1. Baca caption dan pertanyaan dari Firestore (data saat sesi live).
 * 2. Cari jawaban lisan dosen, yaitu caption di antara tombol Jawab dan Selesai menjawab.
 * 3. Simpan pertanyaan dan jawabannya ke PostgreSQL (data permanen).
 *
 * buildTranscriptWithAnswers dipakai pembuat catatan kuliah, supaya di transkrip
 * setiap pertanyaan muncul tepat sebelum jawabannya.
 */

// Satu kalimat dosen yang sudah selesai diucapkan.
export interface SessionCaption {
  seq: number; // nomor urut kalimat
  text: string;
  createdAt: Date | null;
}

// Satu pertanyaan mahasiswa beserta jawaban dosen.
export interface QuestionWithAnswer {
  studentId: string;
  studentName: string;
  text: string;
  isAnswered: boolean;
  createdAt: Date;
  answerStartedAt: Date | null; // saat dosen menekan Jawab
  answeredAt: Date | null; // saat dosen menekan Selesai menjawab
  answerText: string;
}

// --- Pembantu ---

// Data Firestore tidak punya tipe pasti, jadi dicek dulu: kalau bukan teks, pakai teks kosong.
function toText(value: unknown): string {
  return typeof value === "string" ? value : "";
}

// Mengubah waktu Firestore (Timestamp) menjadi Date. Kalau tidak ada waktunya, hasilnya null.
function toDate(value: unknown): Date | null {
  if (value instanceof Timestamp) {
    return value.toDate();
  }
  return value instanceof Date ? value : null;
}

// Alamat data satu sesi di Firestore: sessions/{sessionId}
function sessionDoc(sessionId: string) {
  return firestore.collection("sessions").doc(sessionId);
}

// --- Membaca dari Firestore ---

// Membaca semua caption satu sesi, urut dari kalimat pertama.
export async function readSessionCaptions(sessionId: string): Promise<SessionCaption[]> {
  const snapshot = await sessionDoc(sessionId).collection("captions").orderBy("seq", "asc").get();

  const captions: SessionCaption[] = [];
  for (const doc of snapshot.docs) {
    const data = doc.data();
    const text = toText(data.text).trim();
    // Caption kosong dilewati.
    if (text) {
      captions.push({
        seq: typeof data.seq === "number" ? data.seq : 0,
        text,
        createdAt: toDate(data.createdAt),
      });
    }
  }
  return captions;
}

// Mencari jawaban lisan dosen: caption yang waktunya di antara Jawab dan Selesai menjawab.
// Aturannya sama dengan LiveQuestion.answerText di aplikasi Android.
function captionsForAnswer(
  start: Date | null,
  end: Date | null,
  captions: SessionCaption[],
): SessionCaption[] {
  // Dosen tidak pernah menekan Jawab, jadi tidak ada jawaban lisan.
  if (!start) {
    return [];
  }
  // Kalau end kosong (belum menekan Selesai), semua caption setelah start ikut diambil.
  return captions.filter(
    ({ createdAt }) => createdAt && createdAt >= start && (!end || createdAt <= end),
  );
}

// Membaca semua pertanyaan satu sesi beserta jawabannya, urut dari yang paling awal.
// captions boleh dikirim dari luar supaya tidak dibaca dua kali dari Firestore.
export async function readQuestionsWithAnswers(
  sessionId: string,
  captions?: SessionCaption[],
): Promise<QuestionWithAnswer[]> {
  const snapshot = await sessionDoc(sessionId).collection("questions").get();
  const sessionCaptions = captions ?? (await readSessionCaptions(sessionId));

  const questions: QuestionWithAnswer[] = [];
  for (const doc of snapshot.docs) {
    const data = doc.data();
    const text = toText(data.text).trim();
    const studentId = toText(data.studentId);
    // Pertanyaan tanpa isi atau tanpa pengirim dilewati.
    if (!text || !studentId) {
      continue;
    }

    const answerStartedAt = toDate(data.answerStartedAt);
    const answeredAt = toDate(data.answeredAt);
    // Pilihan 1: jawaban yang sudah disimpan HP dosen saat menekan Selesai menjawab.
    const savedAnswer = toText(data.answerText).trim();
    // Pilihan 2 (cadangan): susun jawaban dari caption.
    const spokenAnswer = captionsForAnswer(answerStartedAt, answeredAt, sessionCaptions)
      .map((caption) => caption.text)
      .join(" ");

    questions.push({
      studentId,
      studentName: toText(data.studentName),
      text,
      isAnswered: data.isAnswered === true,
      createdAt: toDate(data.createdAt) ?? new Date(),
      answerStartedAt,
      answeredAt,
      answerText: savedAnswer || spokenAnswer,
    });
  }
  return questions.sort((a, b) => a.createdAt.getTime() - b.createdAt.getTime());
}

// --- Menyusun transkrip ---

// Menggabungkan semua caption menjadi satu transkrip, dan menaruh pertanyaan
// tepat sebelum jawabannya. Contoh hasil:
//
//   Materi hari ini adalah fungsi.
//
//   Pertanyaan dari Sinta: Apa itu rekursi?
//   Jawaban dosen: Rekursi adalah fungsi yang memanggil dirinya sendiri.
export function buildTranscriptWithAnswers(
  captions: SessionCaption[],
  questions: QuestionWithAnswer[],
): string {
  // Untuk tiap pertanyaan, catat nomor caption pertama dan terakhir dari jawabannya.
  const answers: { question: QuestionWithAnswer; firstSeq: number; lastSeq: number }[] = [];
  for (const question of questions) {
    const spoken = captionsForAnswer(question.answerStartedAt, question.answeredAt, captions);
    if (spoken.length > 0) {
      answers.push({ question, firstSeq: spoken[0].seq, lastSeq: spoken[spoken.length - 1].seq });
    }
  }

  const paragraphs: string[] = []; // paragraf yang sudah jadi
  let header = ""; // tulisan "Pertanyaan dari ... Jawaban dosen:"
  let sentences: string[] = []; // kalimat untuk paragraf yang sedang disusun

  // Menutup paragraf sekarang, lalu mulai paragraf baru yang kosong.
  const closeParagraph = () => {
    if (sentences.length > 0) {
      paragraphs.push(header + sentences.join(" "));
    }
    header = "";
    sentences = [];
  };

  for (const caption of captions) {
    // Jawaban dimulai di caption ini: buat paragraf baru yang diawali pertanyaannya.
    const starting = answers.filter((answer) => answer.firstSeq === caption.seq);
    if (starting.length > 0) {
      closeParagraph();
      for (const { question } of starting) {
        header += `Pertanyaan dari ${question.studentName || "Mahasiswa"}: ${question.text}\n`;
      }
      header += "Jawaban dosen: ";
    }

    sentences.push(caption.text);

    // Jawaban berakhir di caption ini: tutup paragrafnya.
    if (answers.some((answer) => answer.lastSeq === caption.seq)) {
      closeParagraph();
    }
  }
  closeParagraph();
  return paragraphs.join("\n\n");
}

// --- Menyimpan ke PostgreSQL ---

// Menyalin pertanyaan dari Firestore ke tabel session_questions.
// Dipanggil saat dosen mengakhiri sesi. Hasilnya jumlah pertanyaan yang tersalin.
export async function recapSessionQuestions(sessionId: string): Promise<number> {
  const questions = await readQuestionsWithAnswers(sessionId);

  // studentId dari aplikasi bisa berupa id PostgreSQL atau uid Firebase, jadi dicari dengan keduanya.
  const ids = questions.map((question) => question.studentId);
  const users = await prisma.user.findMany({
    where: { OR: [{ id: { in: ids } }, { firebaseUid: { in: ids } }] },
    select: { id: true, firebaseUid: true },
  });

  const rows = [];
  for (const question of questions) {
    const student = users.find(
      (user) => user.id === question.studentId || user.firebaseUid === question.studentId,
    );
    // Pengirim yang tidak terdaftar di PostgreSQL dilewati.
    if (student) {
      rows.push({
        sessionId,
        studentId: student.id,
        text: question.text,
        isAnswered: question.isAnswered,
        answerText: question.answerText || null, // null = tidak ada jawaban yang tercatat
        createdAt: question.createdAt,
      });
    }
  }

  // Hapus rekap lama lalu isi yang baru, supaya tidak dobel kalau dijalankan dua kali.
  // $transaction: keduanya berhasil, atau keduanya dibatalkan.
  await prisma.$transaction([
    prisma.sessionQuestion.deleteMany({ where: { sessionId } }),
    prisma.sessionQuestion.createMany({ data: rows }),
  ]);

  return rows.length;
}
