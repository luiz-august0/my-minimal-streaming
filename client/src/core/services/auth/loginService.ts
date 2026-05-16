import { apiClient } from "@/core/http/httpClient";
import type { AuthenticatedType, LoginType } from "@/types/domains/auth";

export async function login(payload: LoginType): Promise<AuthenticatedType> {
  const { data } = await apiClient.post<AuthenticatedType>("/auth/login", payload);
  return data;
}
