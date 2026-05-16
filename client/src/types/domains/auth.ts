import { z } from "zod";

export const loginSchema = z.object({
  username: z.string().min(1, "Usuário é obrigatório"),
  password: z.string().min(1, "Senha é obrigatória"),
});

export type LoginType = z.infer<typeof loginSchema>;

export const authenticatedSchema = z.object({
  accessToken: z.string(),
});

export type AuthenticatedType = z.infer<typeof authenticatedSchema>;

export const userSchema = z.object({
  id: z.string(),
  name: z.string(),
  email: z.string().email(),
});

export type UserType = z.infer<typeof userSchema>;
