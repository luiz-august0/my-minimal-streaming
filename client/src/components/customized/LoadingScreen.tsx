"use client";

export default function LoadingScreen() {
  return (
    <div className="fixed inset-0 w-screen h-screen flex items-center justify-center bg-background">
      <div className="relative z-10 flex flex-col items-center justify-center space-y-8 p-8">
        <div className="w-8 h-8 bg-primary rounded-full animate-pulse" />

        <p className="font-medium text-sm max-w-xs text-center text-muted-foreground">
          Carregando...
        </p>

        <div className="flex space-x-2">
          {[0, 1, 2].map((index) => (
            <div
              key={index}
              className="w-2 h-2 rounded-full bg-primary animate-pulse"
              style={{ animationDelay: `${index * 0.2}s` }}
            />
          ))}
        </div>
      </div>
    </div>
  );
}
