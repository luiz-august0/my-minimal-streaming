import type { UserType } from "@/types/domains/auth";
import "next-auth";

declare module "next-auth" {
  interface Session {
    user: UserType & { accessToken?: string };
  }
}
