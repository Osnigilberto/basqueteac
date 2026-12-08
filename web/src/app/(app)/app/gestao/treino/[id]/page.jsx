'use client'

// Treino em andamento (comissão): exercícios do plano em sequência com cronômetro,
// presença da turma e observação. "Finalizar treino" salva a chamada do dia e marca o
// plano como realizado. Espelho de TreinoEmAndamento.kt.

import { useEffect, useMemo, useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { ChevronLeft, ChevronRight, PlayCircle } from 'lucide-react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela from '@/components/Gestao/GestaoTela'
import { turma as lerTurma, lerChamada, planoPorId, finalizarTreino } from '@/lib/gestao'
import { animacaoDe } from '@/lib/animacoes'
import { lerPlano, tituloDe, quandoTreino, JanelaQuadra, useCronometro, relogio } from '@/components/ProximoTreino/ProximoTreino'
import styles from '../../../torneios/torneios.module.css'
import css from '@/components/ProximoTreino/ProximoTreino.module.css'

export default function TreinoEmAndamentoPage() {
  const { id } = useParams()
  const router = useRouter()
  const g = useGestao('tecnico')
  const [plano, setPlano] = useState(undefined)
  const [turma, setTurma] = useState(null)
  const [presentes, setPresentes] = useState([])
  const [obs, setObs] = useState('')
  const [salvando, setSalvando] = useState(false)
  const [aviso, setAviso] = useState('')

  useEffect(() => {
    if (!g.user || !id) return
    planoPorId(id)
      .then(async (p) => {
        setPlano(p)
        if (!p) return
        const c = await lerChamada(p.categoryId, p.data).catch(() => null)
        if (c) {
          setPresentes(c.presentes)
          setObs(c.observacao)
        }
        setTurma(await lerTurma([p.categoryId]).catch(() => []))
      })
      .catch(() => setPlano(null))
  }, [g.user, id])

  const passos = useMemo(() => (plano ? lerPlano(plano.blocos).etapas.flatMap((et) => et.lista.map((e) => ({ etapa: et.nome, e }))) : []), [plano])
  const tog = (x) => setPresentes((p) => (p.includes(x) ? p.filter((y) => y !== x) : [...p, x]))

  async function finalizar() {
    setSalvando(true)
    try {
      await finalizarTreino(plano, presentes, turma?.length || 0, obs, g.user.uid)
      router.push('/app/training')
    } catch {
      setAviso('Não foi possível salvar. Confira a conexão.')
      setSalvando(false)
    }
  }

  return (
    <GestaoTela
      titulo="Treino em andamento"
      g={g}
      voltar={() => router.back()}
      rodape={
        <>
          <p>{aviso}</p>
          <button type="button" className={styles.primary} disabled={!plano || !turma || salvando} onClick={finalizar}>
            {salvando ? 'Salvando...' : 'Finalizar treino'}
          </button>
        </>
      }
    >
      {plano === undefined ? (
        <p className={styles.empty}>Carregando...</p>
      ) : plano === null ? (
        <p className={styles.empty}>Plano não encontrado.</p>
      ) : (
        <>
          <section className={styles.section}>
            <span className={css.quando}>
              {quandoTreino(plano.data)} · {g.nomeCat(plano.categoryId)}
            </span>
            <strong className={css.titulo}>{tituloDe({ ...plano, date: plano.data }, lerPlano(plano.blocos))}</strong>
            {plano.objetivo && <span className={css.objetivo}>{plano.objetivo}</span>}
          </section>

          {passos.length > 0 && <Painel passos={passos} />}

          {!turma ? (
            <p className={styles.empty}>Carregando a turma...</p>
          ) : (
            <section className={styles.section}>
              <div className={styles.contador}>
                <strong>
                  Presença · {presentes.length}/{turma.length}
                </strong>
                <button type="button" className={styles.secondary} onClick={() => setPresentes(presentes.length === turma.length ? [] : turma.map((a) => a.id))}>
                  {presentes.length === turma.length && turma.length ? 'Limpar' : 'Todos'}
                </button>
              </div>
              {turma.length === 0 && <p className={styles.empty}>Nenhum atleta nesta turma. Aprove membros ou cadastre atletas em Atletas.</p>}
              <div className={styles.lista} style={{ maxHeight: 'none' }}>
                {turma.map((a) => (
                  <label key={a.id} className={presentes.includes(a.id) ? styles.listaItemOn : styles.listaItem}>
                    <span>
                      {a.nome}
                      {!a.temConta && <small style={{ marginLeft: 6, opacity: 0.6 }}>sem conta</small>}
                    </span>
                    <input type="checkbox" checked={presentes.includes(a.id)} onChange={() => tog(a.id)} />
                  </label>
                ))}
              </div>
              <textarea className={styles.input} rows={2} placeholder="Observação do treino (opcional)" value={obs} onChange={(e) => setObs(e.target.value)} />
            </section>
          )}
        </>
      )}
    </GestaoTela>
  )
}

/** Exercício atual com cronômetro (minutos do exercício), anterior/próximo e a animação. */
function Painel({ passos }) {
  const [i, setI] = useState(0)
  const [vendo, setVendo] = useState(false)
  const { etapa, e } = passos[i]
  const total = Math.max(1, e.minutos) * 60
  const { resta, rodando, alternar, reiniciar } = useCronometro(total)
  const ir = (n) => {
    setI(n)
    reiniciar(Math.max(1, passos[n].e.minutos) * 60)
  }

  return (
    <section className={css.card}>
      <span className={css.metaLinha}>
        Exercício {i + 1} de {passos.length} · {etapa}
      </span>
      <strong className={css.titulo}>{e.nome}</strong>
      <p className={css.objetivo}>{e.descricao}</p>
      {e.dica && <p className={css.metaLinha}>Dica: {e.dica}</p>}
      <div className={`${css.relogio} ${resta === 0 ? css.relogioFim : ''}`}>{relogio(resta)}</div>
      <div className={css.acoes} style={{ justifyContent: 'space-between', alignItems: 'center' }}>
        <button type="button" className={css.botaoContorno} disabled={i === 0} onClick={() => ir(i - 1)} aria-label="Exercício anterior">
          <ChevronLeft size={16} />
        </button>
        <button type="button" className={css.botaoCheio} onClick={alternar}>
          {rodando ? 'Pausar' : resta > 0 && resta < total ? 'Continuar' : 'Começar'}
        </button>
        <button type="button" className={css.botaoContorno} disabled={i === passos.length - 1} onClick={() => ir(i + 1)} aria-label="Próximo exercício">
          <ChevronRight size={16} />
        </button>
      </div>
      {animacaoDe(e.id) && (
        <button type="button" className={css.casa} style={{ marginLeft: 0 }} onClick={() => setVendo(true)}>
          <PlayCircle size={14} /> Ver na quadra
        </button>
      )}
      {vendo && <JanelaQuadra e={e} onFechar={() => setVendo(false)} />}
    </section>
  )
}
