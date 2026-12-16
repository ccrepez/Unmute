import { Role } from '@prisma/client';
import prisma from '../lib/prisma';

export const userService = {
  findByFirebaseUid(firebaseUid: string) {
    return prisma.user.findUnique({ where: { firebaseUid } });
  },
  findByEmail(email: string) {
    return prisma.user.findUnique({ where: { email } });
  },
  create(data: { firebaseUid: string; email: string; name: string; role: Role }) {
    return prisma.user.create({ data });
  },
  updateName(id: string, name: string) {
    return prisma.user.update({ where: { id }, data: { name } });
  },
};
