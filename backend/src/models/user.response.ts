import { Role, User } from '@prisma/client';

export interface UserProfileResponse {
  id: string;
  firebaseUid: string;
  name: string;
  email: string;
  role: Role;
}

export function toUserProfileResponse(user: User): UserProfileResponse {
  return {
    id: user.id,
    firebaseUid: user.firebaseUid,
    name: user.name,
    email: user.email,
    role: user.role,
  };
}
