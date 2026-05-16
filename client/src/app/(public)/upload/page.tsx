import { UploadForm } from "./_components/organisms/UploadForm";

export default function UploadPage() {
  return (
    <main className="container mx-auto px-4 py-8">
      <h1 className="text-2xl font-bold mb-6">Enviar vídeo</h1>
      <UploadForm />
    </main>
  );
}
