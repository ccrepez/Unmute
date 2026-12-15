export interface PromptQuestion {
  text: string;
  isAnswered: boolean;
}

export interface LectureNotesSummary {
  summary: string;
  keyPoints: string[];
  terms: Array<{
    term: string;
    definition: string;
  }>;
  tasksAndAnnouncements: string[];
}

export function buildLectureNotesPrompt(
  sessionTitle: string,
  transcript: string,
  questions: PromptQuestion[],
): string {
  const questionsBlock =
    questions.length === 0
      ? "- Tidak ada pertanyaan mahasiswa pada sesi ini."
      : questions
          .map(
            (q, i) =>
              `${i + 1}. [${q.isAnswered ? "Sudah dijawab" : "Belum dijawab"}] ${q.text}`,
          )
          .join("\n");

  return [
    "Kamu adalah asisten akademik berbahasa Indonesia yang membantu mahasiswa (termasuk mahasiswa tuli/sulit mendengar) membuat catatan kuliah yang rapi, akurat, dan mudah dipelajari.",
    "",
    "Tugasmu:",
    "1. Baca transkrip mentah perkuliahan dan daftar pertanyaan mahasiswa di bawah ini.",
    "2. Rapikan tanda baca dan ejaan pada transkrip (jangan mengarang fakta baru yang tidak diucapkan dosen).",
    '   Pertahankan baris yang diawali "Pertanyaan dari" dan "Jawaban dosen:" beserta paragrafnya, karena itu menandai tanya-jawab di kelas.',
    "3. Buat ringkasan terstruktur dalam format JSON VALID (tanpa markdown, tanpa ```json, tanpa teks tambahan di luar JSON).",
    "",
    "Struktur JSON yang WAJIB dikembalikan:",
    "{",
    '  "cleanedTranscript": "string — transkrip lengkap yang tanda baca dan huruf kapitalnya sudah dirapikan",',
    '  "summary": "string — ringkasan singkat isi kuliah dalam 1 paragraf (3-5 kalimat)",',
    '  "keyPoints": ["string — daftar poin-poin penting dari materi kuliah"],',
    '  "terms": [{ "term": "string — istilah penting", "definition": "string — penjelasan singkat berdasarkan kuliah" }],',
    '  "tasksAndAnnouncements": ["string — tugas, deadline, kuis, atau pengumuman yang disebut dosen; isi array kosong [] jika tidak ada"]',
    "}",
    "",
    `Judul Sesi: ${sessionTitle}`,
    "",
    "Transkrip Mentah:",
    transcript,
    "",
    "Pertanyaan Mahasiswa Selama Kuliah:",
    questionsBlock,
  ].join("\n");
}
