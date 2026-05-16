import { apiClient } from "@/core/http/httpClient";
import type { UserType } from "@/types/domains/auth";

export async function getCurrentUser(accessToken?: string): Promise<UserType> {
  const { data } = await apiClient.get<UserType>("/user/current", {
    headers: accessToken ? { Authorization: `Bearer ${accessToken}` } : undefined,
  });
  return data;
}
