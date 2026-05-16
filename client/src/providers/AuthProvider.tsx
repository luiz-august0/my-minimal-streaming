"use client";

import { getCurrentUser } from "@/core/services/auth/getCurrentUserService";
import { signOut, useSession } from "next-auth/react";
import { useRouter } from "next/navigation";
import { createContext, useContext, useEffect, useRef, useState } from "react";
import { toast } from "sonner";

type AuthContextValue = {
  loadingSession: boolean;
};

export const AuthContext = createContext<Partial<AuthContextValue>>({});

export const AuthProvider = ({ children }: { children: React.ReactNode }) => {
  const router = useRouter();
  const { status, data: session, update } = useSession();
  const [loadingSession, setLoadingSession] = useState<boolean>(true);
  const hasInitialized = useRef<boolean>(false);

  useEffect(() => {
    if (hasInitialized.current) return;

    const initializeAuth = async () => {
      if (status === "loading") return;

      if (status === "unauthenticated") {
        router.replace("/login");
        return;
      }

      try {
        const userData = await getCurrentUser();
        if (userData) {
          await update({
            ...session,
            user: { ...session?.user, ...userData },
          });
        }
        setLoadingSession(false);
        hasInitialized.current = true;
      } catch {
        toast.warning("Sessão expirada, realize o login novamente");
        await signOut({ redirect: false });
        router.replace("/login");
      }
    };

    initializeAuth();
  }, [status]);

  return (
    <AuthContext.Provider value={{ loadingSession }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth deve ser usado dentro de um AuthProvider");
  }
  return context;
};
