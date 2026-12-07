// Vídeos dos treinos gravados pela câmera. Ficam só neste aparelho (IndexedDB),
// não vão para a internet: o atleta assiste, compartilha ou baixa quando quiser.

const BANCO = "basqueteac_videos";
// 'meta': dados para a lista (leves); 'arquivos': o vídeo em si, lido só ao abrir
const META = "meta";
const ARQUIVOS = "arquivos";

// Formatos em ordem de preferência: MP4 abre no WhatsApp e na galeria; WebM é o reserva.
const FORMATOS = [
  "video/mp4;codecs=avc1",
  "video/mp4",
  "video/webm;codecs=vp9",
  "video/webm;codecs=vp8",
  "video/webm",
];

export function formatoDeGravacao() {
  if (typeof window === "undefined" || !window.MediaRecorder) return null;
  return FORMATOS.find((f) => MediaRecorder.isTypeSupported(f)) || null;
}

export const podeGravar = () => formatoDeGravacao() != null;

/**
 * Começa a gravar o vídeo da câmera (sem som). Devolve { parar() → Promise<Blob|null> }
 * ou null quando o navegador não grava.
 */
export function iniciarGravacao(stream) {
  const mimeType = formatoDeGravacao();
  if (!mimeType || !stream) return null;
  let rec;
  try {
    rec = new MediaRecorder(new MediaStream(stream.getVideoTracks()), {
      mimeType,
      videoBitsPerSecond: 2_000_000,
    });
  } catch (err) {
    console.warn("[gravação]", err);
    return null;
  }
  const pedacos = [];
  rec.ondataavailable = (e) => e.data?.size && pedacos.push(e.data);
  const fim = new Promise((resolve) => {
    rec.onstop = () =>
      resolve(
        pedacos.length
          ? new Blob(pedacos, { type: mimeType.split(";")[0] })
          : null,
      );
    rec.onerror = () => resolve(null);
  });
  rec.start(1000);
  return {
    parar() {
      if (rec.state !== "inactive") rec.stop();
      return fim;
    },
  };
}

export const extensao = (blob) =>
  blob?.type?.includes("mp4") ? "mp4" : "webm";

function abrir() {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(BANCO, 1);
    req.onupgradeneeded = () => {
      req.result
        .createObjectStore(META, { keyPath: "id" })
        .createIndex("uid", "uid");
      req.result.createObjectStore(ARQUIVOS, { keyPath: "id" });
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function transacao(lojas, modo, fn) {
  const db = await abrir();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(lojas, modo);
    const r = fn(tx);
    tx.oncomplete = () => resolve(r?.result);
    tx.onerror = () => reject(tx.error);
    tx.onabort = () => reject(tx.error);
  });
}

/** Guarda o vídeo de um treino. info: { uid, titulo, reps, duracaoMs } */
export async function guardarVideo(blob, info) {
  const meta = {
    id: `v${Date.now()}`,
    criadoEm: Date.now(),
    tamanho: blob.size,
    tipo: blob.type,
    ...info,
  };
  await transacao([META, ARQUIVOS], "readwrite", (tx) => {
    tx.objectStore(ARQUIVOS).put({ id: meta.id, blob });
    tx.objectStore(META).put(meta);
  });
  return meta;
}

/** Vídeos do atleta (só os dados, sem o arquivo), do mais novo para o mais antigo. */
export async function listarVideos(uid) {
  try {
    const lista = await transacao(META, "readonly", (tx) =>
      tx.objectStore(META).index("uid").getAll(uid),
    );
    return (lista || []).sort((a, b) => b.criadoEm - a.criadoEm);
  } catch (err) {
    console.warn("[listarVideos]", err);
    return [];
  }
}

/** Carrega o arquivo de um vídeo da lista: devolve { ...meta, blob }. */
export async function abrirVideo(meta) {
  const r = await transacao(ARQUIVOS, "readonly", (tx) =>
    tx.objectStore(ARQUIVOS).get(meta.id),
  );
  return r?.blob ? { ...meta, blob: r.blob } : null;
}

export const apagarVideo = (id) =>
  transacao([META, ARQUIVOS], "readwrite", (tx) => {
    tx.objectStore(META).delete(id);
    tx.objectStore(ARQUIVOS).delete(id);
  });

export function nomeDoArquivo(v) {
  const d = new Date(v.criadoEm || Date.now());
  const pad = (n) => String(n).padStart(2, "0");
  return `treino-farmers-${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}-${pad(d.getHours())}${pad(d.getMinutes())}.${extensao(v.blob)}`;
}

/** Compartilha pelo menu do celular (WhatsApp, Instagram...). Sem suporte, baixa o arquivo. */
export async function compartilharVideo(v, texto = "Meu treino no Farmers 🏀") {
  const arquivo = new File([v.blob], nomeDoArquivo(v), { type: v.blob.type });
  if (navigator.canShare?.({ files: [arquivo] })) {
    try {
      await navigator.share({ files: [arquivo], title: "Treino", text: texto });
      return "compartilhado";
    } catch (err) {
      if (err?.name === "AbortError") return "cancelado";
    }
  }
  baixarVideo(v);
  return "baixado";
}

export function baixarVideo(v) {
  const url = URL.createObjectURL(v.blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = nomeDoArquivo(v);
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10000);
}

export function tamanhoLegivel(bytes) {
  if (!bytes) return "0 MB";
  return bytes >= 1e9
    ? `${(bytes / 1e9).toFixed(1)} GB`
    : `${Math.max(0.1, bytes / 1e6).toFixed(1)} MB`;
}

/** Preferências do treino que valem para as próximas vezes (mão, gravar vídeo). */
const PREFS = "basqueteac_training_prefs";
export function lerPrefsTreino() {
  try {
    return { gravar: true, ...JSON.parse(localStorage.getItem(PREFS) || "{}") };
  } catch {
    return { gravar: true };
  }
}
export function salvarPrefsTreino(p) {
  try {
    localStorage.setItem(PREFS, JSON.stringify({ ...lerPrefsTreino(), ...p }));
  } catch {}
}
