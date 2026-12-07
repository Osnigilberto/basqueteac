"use client";

// Player do vídeo de um treino com os botões de compartilhar e baixar.
// Usado no resumo logo depois do treino e na lista "Meus vídeos".

import { useCallback, useState } from "react";
import { Share2, Download, Trash2, Loader2 } from "lucide-react";
import {
  compartilharVideo,
  baixarVideo,
  tamanhoLegivel,
} from "@/lib/videosTreino";
import styles from "./VideoTreino.module.css";

export default function VideoTreino({
  video,
  gerando = false,
  textoGerando = "Preparando o vídeo do treino…",
  legenda,
  onApagar,
  escuro = false,
}) {
  const [aviso, setAviso] = useState("");
  const blob = video?.blob;
  // O endereço do vídeo nasce e é liberado junto com o player (sem vazar memória)
  const ligarPlayer = useCallback(
    (el) => {
      if (!el || !blob) return;
      const u = URL.createObjectURL(blob);
      el.src = u;
      return () => URL.revokeObjectURL(u);
    },
    [blob],
  );

  if (gerando) {
    return (
      <div className={`${styles.caixa} ${escuro ? styles.escuro : ""}`}>
        <p className={styles.gerando}>
          <Loader2 size={16} className={styles.gira} /> {textoGerando}
        </p>
      </div>
    );
  }
  if (!video?.blob) return null;

  async function compartilhar() {
    const r = await compartilharVideo(video);
    if (r === "baixado")
      setAviso(
        "Este navegador não compartilha vídeos: baixamos o arquivo para você enviar.",
      );
  }

  return (
    <div className={`${styles.caixa} ${escuro ? styles.escuro : ""}`}>
      <video
        ref={ligarPlayer}
        className={styles.player}
        controls
        playsInline
        preload="metadata"
      />
      <div className={styles.linha}>
        <span className={styles.legenda}>
          {legenda || "Vídeo do treino"} · {tamanhoLegivel(video.blob.size)}
        </span>
      </div>
      <div className={styles.botoes}>
        <button
          type="button"
          className={styles.principal}
          onClick={compartilhar}
        >
          <Share2 size={16} /> Compartilhar
        </button>
        <button
          type="button"
          className={styles.secundario}
          onClick={() => baixarVideo(video)}
        >
          <Download size={16} /> Baixar
        </button>
        {onApagar && (
          <button
            type="button"
            className={styles.secundario}
            onClick={onApagar}
            aria-label="Apagar vídeo"
          >
            <Trash2 size={16} />
          </button>
        )}
      </div>
      {aviso && <p className={styles.aviso}>{aviso}</p>}
    </div>
  );
}
