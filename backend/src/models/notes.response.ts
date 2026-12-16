import { NoteStatus, Prisma, SessionNote } from '@prisma/client';

export interface SessionNotesResponse {
  title: string;
  status: NoteStatus;
  transcript: string;
  summary: Prisma.JsonValue | null;
}

export interface RegenerateNotesResponse {
  status: NoteStatus;
}

export function toSessionNotesResponse(
  title: string,
  note: SessionNote | null,
): SessionNotesResponse {
  return {
    title,
    status: note?.status ?? NoteStatus.PROCESSING,
    transcript: note?.transcript ?? '',
    summary: note?.summary ?? null,
  };
}
