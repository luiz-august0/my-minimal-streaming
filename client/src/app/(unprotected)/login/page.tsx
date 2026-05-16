"use client";

import { Suspense } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { toast } from "sonner";
import { useRouter } from "next/navigation";
import { signIn } from "next-auth/react";
import { useMutation } from "@tanstack/react-query";

import { Button } from "@/components/ui/button";
import Input from "@/components/customized/Input";
import PasswordInput from "@/components/customized/PasswordInput";

import { LoginType, loginSchema } from "@/types/domains/auth";

function LoginForm() {
  const router = useRouter();

  const {
    register,
    handleSubmit,
    formState: { errors },
    watch,
  } = useForm<LoginType>({
    resolver: zodResolver(loginSchema),
    defaultValues: { username: "", password: "" },
  });

  const loginMutation = useMutation({
    mutationFn: async (data: LoginType) => {
      const result = await signIn("credentials", {
        username: data.username,
        password: data.password,
        redirect: false,
      });
      if (result?.error) {
        const errorData = JSON.parse(result.error);
        throw new Error(errorData?.message || "Erro ao fazer login");
      }
      if (!result?.ok) {
        throw new Error("Erro ao fazer login");
      }
      return result;
    },
    onSuccess: () => {
      toast.success("Login realizado com sucesso!");
      router.push("/");
    },
    onError: (error: Error) => {
      toast.error(error.message || "Erro inesperado ao fazer login");
    },
  });

  return (
    <div className="min-h-screen flex items-center justify-center p-4">
      <div className="bg-card border rounded-lg shadow-sm max-w-md w-full p-6">
        <h1 className="text-2xl font-bold text-center mb-8">Login</h1>

        <form
          onSubmit={handleSubmit((data) => loginMutation.mutate(data))}
          className="space-y-6"
        >
          <Input
            id="username"
            label="Usuário"
            placeholder="seu usuário"
            error={!!errors.username}
            errorMessage={errors.username?.message}
            value={watch("username") || ""}
            {...register("username")}
          />

          <PasswordInput
            id="password"
            error={!!errors.password}
            errorMessage={errors.password?.message}
            value={watch("password") || ""}
            {...register("password")}
          />

          <Button
            type="submit"
            disabled={loginMutation.isPending}
            className="w-full"
          >
            {loginMutation.isPending ? "Acessando..." : "Acessar"}
          </Button>
        </form>
      </div>
    </div>
  );
}

export default function LoginPage() {
  return (
    <Suspense fallback={<div className="min-h-screen flex items-center justify-center">Carregando...</div>}>
      <LoginForm />
    </Suspense>
  );
}
