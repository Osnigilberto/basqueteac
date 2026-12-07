"use client";

// Lista dos vídeos de treino guardados neste aparelho.

import { useEffect, useState } from "react";
import { Video } from "lucide-react";
import {
  listarVideos,
  abrirVideo,
  apagarVideo,
  tamanhoLegivel,
} from "@/lib/videosTreino";
import VideoTreino from "./VideoTreino";
import styles from "./VideoTreino.module.css";

function quando(ms) {
  return new Date(ms).toLocaleString("pt-BR", {
    day: "2-digit",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  });
}

/** `versao` muda quando um treino novo é salvo, para recarregar a lista. */
export default function MeusVideos({
  uid,
  versao = 0,
  classeTitulo,
  classeVazio,
}) {
  const [videos, setVideos] = useState(null);
  // Vídeo aberto, já com o arquivo carregado (os outros ficam só na lista)
  const [aberto, setAberto] = useState(null);

  async function abrir(v) {
    setAberto({ id: v.id, carregando: true });
    const completo = await abrirVideo(v).catch(() => null);
    setAberto(completo ? completo : null);
    if (!completo) alert("Não foi possível abrir este vídeo.");
  }

  useEffect(() => {
    if (!uid) return;
    let vivo = true;
    listarVideos(uid).then((l) => vivo && setVideos(l));
    return () => {
      vivo = false;
    };
  }, [uid, versao]);

  async function apagar(v) {
    if (
      !confirm(
        "Apagar este vídeo do aparelho? Não dá para desfazer (o treino continua no histórico).",
      )
    )
      return;
    await apagarVideo(v.id);
    setVideos((l) => l.filter((x) => x.id !== v.id));
    setAberto(null);
  }

  if (!videos?.length) {
    return (
      <>
        <div className={classeTitulo}>
          <h2>Meus vídeos</h2>
          <Video size={18} />
        </div>
        <p className={classeVazio}>
          {videos
            ? 'Os treinos gravados aparecem aqui. Ligue "Gravar vídeo" antes de começar.'
            : "Carregando vídeos…"}
        </p>
      </>
    );
  }

  const total = videos.reduce((a, v) => a + (v.tamanho || 0), 0);
  return (
    <>
      <div className={classeTitulo}>
        <h2>Meus vídeos</h2>
        <Video size={18} />
      </div>
      <p className={classeVazio}>
        {videos.length} {videos.length === 1 ? "vídeo" : "vídeos"} ·{" "}
        {tamanhoLegivel(total)} neste aparelho. Eles não vão para a internet:
        compartilhe ou baixe os que quiser guardar.
      </p>
      <div className={styles.lista}>
        {videos.map((v) =>
          aberto?.id === v.id ? (
            <VideoTreino
              key={v.id}
              video={aberto.blob ? aberto : null}
              gerando={!aberto.blob}
              textoGerando="Abrindo o vídeo…"
              legenda={`${v.titulo} · ${quando(v.criadoEm)}`}
              onApagar={() => apagar(v)}
            />
          ) : (
            <button
              key={v.id}
              type="button"
              className={styles.item}
              onClick={() => abrir(v)}
            >
              <span className={styles.itemIcone}>▶</span>
              <span className={styles.itemTexto}>
                <strong>{v.titulo}</strong>
                <small>
                  {quando(v.criadoEm)} · {v.reps} reps ·{" "}
                  {tamanhoLegivel(v.tamanho)}
                </small>
              </span>
            </button>
          ),
        )}
      </div>
    </>
  );
}
