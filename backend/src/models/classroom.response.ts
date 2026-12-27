import { SessionStatus } from '@prisma/client';

export interface ClassroomSummaryResponse {
  id: string;
  name: string;
  courseCode: string;
  lecturerName: string;
  liveSessionId: string | null;
  latestActivityAt: string | null;
  memberCount: number;
}

export interface ClassroomSessionResponse {
  id: string;
  title: string;
  status: SessionStatus;
  startedAt: Date;
  endedAt: Date | null;
}

export interface ClassroomDetailResponse {
  id: string;
  name: string;
  courseCode: string;
  joinCode: string;
  lecturerName: string;
  memberCount: number;
  liveSessionId: string | null;
  sessions: ClassroomSessionResponse[];
}

export interface CreateClassroomResponse {
  id: string;
  joinCode: string;
}

export interface JoinClassroomResponse {
  classroomId: string;
}

export interface UpdateClassroomResponse {
  id: string;
  name: string;
  courseCode: string;
}

export interface DeleteClassroomResponse {
  id: string;
}

export interface ClassroomSummaryRecord {
  id: string;
  name: string;
  courseCode: string;
  lecturer: { name: string };
  _count: { enrollments: number };
  enrollments: { joinedAt: Date }[];
  sessions: { id: string; status: SessionStatus; startedAt: Date }[];
}

export interface ClassroomDetailRecord {
  id: string;
  name: string;
  courseCode: string;
  joinCode: string;
  lecturerId: string;
  lecturer: { name: string };
  _count: { enrollments: number };
  sessions: ClassroomSessionResponse[];
}

export function toClassroomSummaryResponse(classroom: ClassroomSummaryRecord): ClassroomSummaryResponse {
  const liveSession = classroom.sessions.find((session) => session.status === SessionStatus.LIVE);
  const latestSessionAt = classroom.sessions[0]?.startedAt ?? null;
  const joinedAt = classroom.enrollments[0]?.joinedAt ?? null;
  const latestActivityAt =
    latestSessionAt && joinedAt
      ? latestSessionAt > joinedAt
        ? latestSessionAt
        : joinedAt
      : (latestSessionAt ?? joinedAt);

  return {
    id: classroom.id,
    name: classroom.name,
    courseCode: classroom.courseCode,
    lecturerName: classroom.lecturer.name,
    liveSessionId: liveSession?.id ?? null,
    latestActivityAt: latestActivityAt ? latestActivityAt.toISOString() : null,
    memberCount: classroom._count.enrollments,
  };
}

export function toClassroomDetailResponse(classroom: ClassroomDetailRecord): ClassroomDetailResponse {
  const liveSession = classroom.sessions.find((session) => session.status === SessionStatus.LIVE);
  const endedSessions = classroom.sessions.filter((session) => session.status === SessionStatus.ENDED);

  return {
    id: classroom.id,
    name: classroom.name,
    courseCode: classroom.courseCode,
    joinCode: classroom.joinCode,
    lecturerName: classroom.lecturer.name,
    memberCount: classroom._count.enrollments,
    liveSessionId: liveSession?.id ?? null,
    sessions: endedSessions,
  };
}
