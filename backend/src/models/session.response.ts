import { Session, SessionStatus } from '@prisma/client';

export interface SessionResponse {
  id: string;
  title: string;
  status: SessionStatus;
}

export interface EndSessionResponse {
  id: string;
  status: SessionStatus;
  endedAt: Date | null;
}

export function toSessionResponse(session: Session): SessionResponse {
  return {
    id: session.id,
    title: session.title,
    status: session.status,
  };
}

export function toEndSessionResponse(session: Session): EndSessionResponse {
  return {
    id: session.id,
    status: session.status,
    endedAt: session.endedAt,
  };
}
