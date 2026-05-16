# My Minimal Streaming

Pipeline local ponta a ponta de streaming de vídeo: upload → transcodificação CMAF → DASH + HLS sobre os **mesmos** segmentos → player ABR com toggle de protocolo. Toda a stack sobe com um único `docker compose up`.

---

## Sumário

- [Visão geral](#visão-geral)
- [Arquitetura](#arquitetura)
- [Como o streaming funciona](#como-o-streaming-funciona)
- [Stack técnica](#stack-técnica)
- [Modelo de dados](#modelo-de-dados)
- [Como rodar](#como-rodar)
- [Configuração](#configuração)
- [Testes](#testes)

---

## Visão geral

O projeto implementa um pipeline de streaming adaptativo (ABR) do zero, sem CDN nem serviços externos:

1. O usuário faz upload de um arquivo de vídeo pela interface web.
2. O backend registra o vídeo em `PENDING` e dispara um job de transcodificação.
3. Um worker interno transcodifica o vídeo em múltiplas qualidades (360p / 720p / 1080p) usando FFmpeg, gerando segmentos **CMAF/fMP4** e manifestos **DASH** e **HLS** que compartilham exatamente os mesmos segmentos.
4. O frontend faz polling do status (a cada ~3s) e exibe o player assim que o vídeo fica `READY`.
5. O player reproduz via `dash.js` (DASH, padrão) ou `hls.js` (HLS, toggle), com ABR nativo — cai de qualidade automaticamente quando a banda cai.

---

## Arquitetura

```
┌─────────────────────────────────────────────────────────────────────────┐
│  docker-compose.yml                                                     │
│                                                                         │
│  ┌──────────────┐     upload/query     ┌──────────────────────────────┐ │
│  │   client     │ ──────────────────► │           api                │ │
│  │  Next.js 14  │ ◄────────────────── │         Quarkus              │ │
│  │  :3000       │    JSON + media      │          :8081               │ │
│  └──────────────┘                     └─────────┬────────────────────┘ │
│                                                 │                      │
│                                    ┌────────────▼────────────┐         │
│                                    │      PostgreSQL 16       │         │
│                                    │  (metadados: vídeos,     │         │
│                                    │   jobs, renditions)      │         │
│                                    └─────────────────────────┘         │
│                                                 │                      │
│                                    ┌────────────▼────────────┐         │
│                                    │   Volume streaming_data  │         │
│                                    │  /data/streaming/        │         │
│                                    │  └── videos/{id}/        │         │
│                                    │      ├── source/         │         │
│                                    │      ├── cmaf/{rendition}│         │
│                                    │      ├── manifest.mpd    │         │
│                                    │      └── master.m3u8     │         │
│                                    └─────────────────────────┘         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Camadas do backend (Clean Architecture + DDD)

```
inbound/http/          VideoController, MediaController
       │
       ▼
core/
  domain/              VideoEntity, TranscodeJobEntity, RenditionEntity
  domain/service/      VideoStateService  (máquina de estados)
  usecase/video/       UploadVideoUC, ListVideosUC, GetVideoUC,
                       ProcessTranscodeJobUC, GetMediaResourceUC
  gateway/             StorageGTW, TranscoderGTW, MediaProbeGTW  ← portas
       ▲
       │
infra/
  service/storage/     LocalStorageService  (impl. StorageGTW)
  service/media/       FfmpegTranscoderService, FfprobeMediaProbeService
  scheduler/           TranscodeJobScheduler  (@Scheduled, poller)
  config/              StreamingConfig  (app.streaming.*)
```

A regra de dependência `inbound → core ← infra` é rígida: o `core` nunca importa `infra` nem `inbound`. FFmpeg e o filesystem ficam exclusivamente atrás de portas `*GTW` — trocar o storage local por S3 no futuro não requer alterar nenhum use case.

### Camadas do frontend (Next.js App Router)

```
app/(public)/
  page.tsx                  Listagem de vídeos
  upload/page.tsx           Formulário de upload
  videos/[id]/page.tsx      Player + status badge

core/services/video/        videoService.ts  (único ponto de fetch)
types/domains/video.ts      schemas Zod + tipos derivados
```

Nenhum `fetch` fora de `core/services`. Leitura e polling via TanStack Query; upload via `useMutation`.

---

## Como o streaming funciona

### 1. Transcodificação em bitrate ladder

O FFmpeg transcodifica o vídeo original em até três qualidades (renditions), descartando as que exigiriam upscaling:

| Label | Resolução | Bitrate de vídeo |
|-------|-----------|-----------------|
| 360p  | 640×360   | 800 kbps        |
| 720p  | 1280×720  | 2800 kbps       |
| 1080p | 1920×1080 | 5000 kbps       |

Codec de vídeo: H.264 (`libx264`). Codec de áudio: AAC. Preset rápido para menor latência de processamento.

### 2. Segmentação CMAF/fMP4 (segmentos compartilhados)

Cada rendition é segmentada em fragmentos **fMP4** (CMAF), com duração padrão de 4 s:

```
videos/{id}/cmaf/{rendition}/
    init.mp4          ← cabeçalho de inicialização (codec, dimensões)
    seg-00001.m4s
    seg-00002.m4s
    ...
```

Os mesmos segmentos `.m4s` são referenciados por **ambos** os protocolos — nenhum dado de mídia é duplicado.

### 3. Manifestos DASH e HLS

O FFmpeg emite os dois manifestos a partir dos mesmos segmentos:

**DASH** (`manifest.mpd`) — Segment Template:
```xml
<AdaptationSet>
  <Representation id="360p" bandwidth="800000" ...>
    <SegmentTemplate media="cmaf/360p/seg-$Number$.m4s"
                     initialization="cmaf/360p/init.mp4" />
  </Representation>
  <Representation id="720p" bandwidth="2800000" ...>
    ...
  </Representation>
</AdaptationSet>
```

**HLS** (`master.m3u8` + `{rendition}.m3u8`) — fMP4 HLS com `EXT-X-MAP`:
```m3u8
#EXTM3U
#EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360
360p.m3u8
#EXT-X-STREAM-INF:BANDWIDTH=2800000,RESOLUTION=1280x720
720p.m3u8
```
```m3u8
# 360p.m3u8
#EXT-X-MAP:URI="cmaf/360p/init.mp4"
#EXTINF:4.0,
cmaf/360p/seg-00001.m4s       ← mesmo arquivo do DASH
```

### 4. Player ABR com toggle de protocolo

- **DASH** (padrão): `dash.js` com ABR habilitado. Monitora a largura de banda estimada e escolhe a rendition mais adequada a cada segmento. Ao cair de banda, troca de qualidade em no máximo ~10 s (um segmento de 4 s + buffer).
- **HLS**: `hls.js` (Chrome/Firefox) ou reprodução nativa (Safari, via `<video src=.m3u8>`). ABR gerido pela biblioteca.
- **Toggle**: ao alternar DASH ↔ HLS, o player preserva o `currentTime` atual — a reprodução continua do mesmo ponto sem reprocessar nada.

### 5. Ciclo de vida de um vídeo

```
Upload
  └─► PENDING  ──(worker pega o job)──► PROCESSING
                                              │
                              OK ◄────────────┤
                              │               └─► FAILED  (errorMessage legível)
                              ▼
                           READY  (dashUrl + hlsUrl disponíveis)

Recovery de restart: PROCESSING sem finishedAt ──► PENDING (re-enfileira)
                     Após N tentativas: FAILED
```

### 6. Serviço de mídia com HTTP Range

O `MediaController` serve manifestos e segmentos lendo **via `StorageGTW`**, suportando `Range` / `206 Partial Content` para os `.m4s` e `init.mp4`. Isso permite seeking eficiente e é obrigatório para o protocolo DASH.

---

## Stack técnica

| Camada | Tecnologia |
|--------|-----------|
| Backend | Java 25, Quarkus 3.35, Hibernate ORM, Flyway |
| Banco de dados | PostgreSQL 16 |
| Transcodificação | FFmpeg (libx264 / aac / fMP4 CMAF) |
| Frontend | Next.js 14.2 (App Router), React 18, TypeScript 5 |
| Player | dash.js (DASH + ABR), hls.js (HLS) |
| UI | shadcn/ui, Tailwind v4 |
| Estado/fetch | TanStack Query v5 |
| Formulários | react-hook-form + Zod v4 |
| Orquestração | Docker Compose |

---

## Modelo de dados

```
┌─────────────────────────────────┐
│ video                           │
│─────────────────────────────────│
│ id              UUID (PK)       │
│ title           varchar         │
│ status          PENDING /       │
│                 PROCESSING /    │
│                 READY / FAILED  │
│ errorMessage    text (nullable) │
│ sourceObjectKey varchar         │
│ dashManifestKey varchar         │
│ hlsManifestKey  varchar         │
│ durationSeconds int             │
│ createdAt / updatedAt           │
└──────────────┬──────────────────┘
               │ 1
               │
       ┌───────▼──────────────────┐       ┌─────────────────────────────┐
       │ transcode_job            │       │ rendition                   │
       │──────────────────────────│       │─────────────────────────────│
       │ id          UUID (PK)    │       │ id             UUID (PK)    │
       │ videoId     UUID (FK)    │       │ videoId        UUID (FK)    │
       │ status      PENDING /    │       │ label          360p/720p/…  │
       │             PROCESSING / │       │ width / height int          │
       │             DONE / FAILED│       │ videoBitrateKbps int        │
       │ attempts    int          │       │ videoCodec     h264         │
       │ errorMessage text        │       │ audioCodec     aac          │
       │ startedAt / finishedAt   │       │ segmentBaseKey varchar      │
       └──────────────────────────┘       └─────────────────────────────┘
                    1                                   N
```

Mídia (segmentos, manifestos, arquivo original) fica no volume `streaming_data` — o banco armazena apenas chaves lógicas.

---

## Como rodar

### Pré-requisitos

- Docker + Docker Compose

### Subir toda a stack

```bash
docker compose up --build
```

| Serviço | URL |
|---------|-----|
| Frontend | http://localhost:3000 |
| API | http://localhost:8081/api/v1 |
| Sanidade | `GET /api/v1/ping` → `pong` |

Os volumes `postgres_data` e `streaming_data` são persistentes — vídeos já transcodificados sobrevivem a restarts.

### Fluxo de uso

1. Acesse **http://localhost:3000/upload** e envie um vídeo (< 500 MB por padrão).
2. Após o upload, o status aparece como `PENDING` e o worker começa a transcodificação.
3. A listagem atualiza automaticamente a cada ~3 s: `PENDING → PROCESSING → READY`.
4. Quando `READY`, clique em **Assistir** — o player inicia em DASH com ABR.
5. Use o toggle **DASH / HLS** para alternar protocolo sem recarregar.

### Desenvolvimento local (sem Docker)

**Backend**:
```bash
cd api
./mvnw quarkus:dev   # Postgres + FFmpeg devem estar no PATH
```

**Frontend**:
```bash
cd client
yarn install
yarn dev
```

---

## Configuração

Todas as variáveis de ambiente têm defaults funcionais para desenvolvimento:

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `APP_MAX_UPLOAD_SIZE` | `500M` | Limite de tamanho do upload |
| `APP_STREAMING_LADDER` | `360p:800,720p:2800,1080p:5000` | Bitrate ladder (label:kbps) |
| `APP_STREAMING_SEGMENT_DURATION` | `4` | Duração dos segmentos CMAF (segundos) |
| `APP_STREAMING_CONCURRENCY` | `2` | Jobs de transcodificação simultâneos |
| `APP_STREAMING_STORAGE_ROOT` | `/data/streaming` | Raiz do storage de mídia |
| `APP_DB_URL` | `jdbc:postgresql://db:5432/app` | URL JDBC do PostgreSQL |
| `APP_DB_USERNAME` / `_PASSWORD` | `postgres` | Credenciais do banco |
| `NEXT_PUBLIC_API` | `http://localhost:8081` | Base URL da API para o client |

Para sobrescrever, crie um arquivo `.env` na raiz ou exporte as variáveis antes do `docker compose up`.

---

## Testes

**Backend** (JUnit 5 + RestAssured + Testcontainers):
```bash
cd api
./mvnw test
# FFmpeg/ffprobe são mockados via @InjectMock — não transcodifica de verdade na suíte
```

**Frontend** (lint):
```bash
cd client && yarn lint
```
