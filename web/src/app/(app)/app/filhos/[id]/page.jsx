'use client'

import { useEffect, useMemo, useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { ArrowLeft, ShieldCheck, CalendarDays, CalendarCheck, Trophy, Dumbbell, TrendingUp } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { idsDosFilhos, filhoCompleto, idade } from '@/lib/responsavel'
import { fetchGroupData, playerGameLog, computeAverages } from '@/lib/gameStats'
import { evolucaoMensal } from '@/lib/evolucao'
import { chamarServidor } from '@/lib/notificacoes'
import EvolucaoMensal from '@/components/Evolucao/EvolucaoMensal'
import BottomNav from '@/components/BottomNav/BottomNav'
import styles from './page.module.css'

const dataBR = (iso) => {
  const [a, m, d] = iso.split('-')
  return `${d}/${m}/${a}`
}

export default function FilhoPage() {
  const { id } = useParams()
  const router = useRouter()
  const { user, loading } = useAuth()
  const [f, setF] = useState(undefined)
  const [grupo, setGrupo] = useState(null)
  const [evolucao, setEvolucao] = useState(null)
  const [trocando, setTrocando] = useState(false)

  useEffect(() => {
    if (!loading && !user) router.push('/app')
  }, [loading, user, router])

  useEffect(() => {
    if (!user) return
    idsDosFilhos(user.uid)
      .then((ids) => (ids.includes(id) ? filhoCompleto(id) : null))
      .then(setF)
      .catch(() => setF(null))
  }, [user, id])

  useEffect(() => {
    if (f?.temConta) fetchGroupData().then(setGrupo).catch(() => {})
    if (f) evolucaoMensal({ chave: f.temConta ? f.id : `a:${f.id}`, uid: f.temConta ? f.id : null, cats: f.categoryIds }).then(setEvolucao)
  }, [f])

  const jogos = useMemo(() => {
    if (!grupo || !f) return null
    const log = playerGameLog(grupo.games, f.id)
    return { log: log.slice(0, 5), medias: computeAverages(log) }
  }, [grupo, f])

  if (loading || !user) return null

  const pct = f?.presencas?.length ? Math.round((f.presencas.filter((p) => p.presente).length * 100) / f.presencas.length) : null

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => router.push('/app/profile')} aria-label="Voltar">
          <ArrowLeft size={20} />
        </button>
        <h1 className={styles.title}>{f?.nome || 'Meu filho'}</h1>
      </header>

      <div className={styles.content}>
        {f === undefined && <p className={styles.empty}>Carregando...</p>}
        {f === null && <p className={styles.empty}>Atleta não encontrado ou não vinculado à sua conta.</p>}
        {f && (
          <>
            <section className={styles.top}>
              <span className={`${styles.avatar} avatar-farmers`}>{f.nome.charAt(0)}</span>
              <div>
                <strong>{f.nome}</strong>
                <small>
                  {[idade(f.birthDate) != null ? `${idade(f.birthDate)} anos` : null, f.turmas.map((t) => t.nome).join(', ') || null]
                    .filter(Boolean)
                    .join(' · ')}
                </small>
              </div>
            </section>

            <Secao icone={ShieldCheck} titulo="Autorização">
              {f.aguardando ? (
                <p className={styles.alerta}>
                  Aguardando sua autorização. Use o link que a associação enviou por WhatsApp ou e-mail para autorizar.
                </p>
              ) : f.autorizadoEm ? (
                <>
                  <p>Autorizado em {f.autorizadoEm.toLocaleDateString('pt-BR')}.</p>
                  <p className={styles.sub}>
                    Uso de imagem: {f.usoDeImagem ? 'autorizado (fotos e vídeos nas redes da associação)' : 'não autorizado (a foto não aparece no cartão de MVP)'}
                  </p>
                  <button
                    type="button"
                    className={styles.trocar}
                    disabled={trocando}
                    onClick={async () => {
                      setTrocando(true)
                      try {
                        const r = await chamarServidor('/api/imagem', { body: { atletaId: f.id, autorizado: !f.usoDeImagem } })
                        setF({ ...f, usoDeImagem: r.usoDeImagem })
                      } catch (e) {
                        alert(e.message || 'Não foi possível salvar.')
                      }
                      setTrocando(false)
                    }}
                  >
                    {trocando ? 'Salvando...' : f.usoDeImagem ? 'Retirar autorização de imagem' : 'Autorizar uso de imagem'}
                  </button>
                </>
              ) : (
                <p className={styles.sub}>Sem registro de autorização no sistema.</p>
              )}
            </Secao>

            <Secao icone={CalendarDays} titulo="Turma e treinos">
              {f.turmas.length === 0 && <p className={styles.sub}>Ainda não está em nenhuma turma.</p>}
              {f.turmas.map((t) => (
                <div key={t.id} className={styles.linha}>
                  <strong>{t.nome}</strong>
                  <span className={styles.sub}>{[t.dias, t.horario, t.local].filter(Boolean).join(' · ') || 'Horário a definir'}</span>
                </div>
              ))}
              {f.plano && (
                <div className={styles.plano}>
                  <small>Próximo treino · {dataBR(f.plano.date)}</small>
                  <strong>{f.plano.titulo || 'Treino'}</strong>
                  {f.plano.objetivo && <span className={styles.sub}>{f.plano.objetivo}</span>}
                </div>
              )}
            </Secao>

            <Secao icone={CalendarCheck} titulo="Presença · últimos 90 dias">
              {pct == null ? (
                <p className={styles.sub}>Nenhuma chamada registrada no período.</p>
              ) : (
                <>
                  <p>
                    <strong className={styles.grande}>{pct}%</strong> de presença ({f.presencas.filter((p) => p.presente).length} de {f.presencas.length} treinos)
                  </p>
                  <div className={styles.dias}>
                    {f.presencas.slice(0, 24).map((p) => (
                      <span key={p.data} title={dataBR(p.data)} className={p.presente ? styles.diaOk : styles.diaFalta}>
                        {p.data.slice(8, 10)}
                      </span>
                    ))}
                  </div>
                </>
              )}
            </Secao>

            <Secao icone={TrendingUp} titulo="Evolução · últimos 6 meses">
              {!evolucao ? <p className={styles.sub}>Carregando...</p> : <EvolucaoMensal dados={evolucao} semConta={!f.temConta} />}
            </Secao>

            {f.temConta && (
              <>
                <Secao icone={Trophy} titulo="Jogos">
                  {!jogos ? (
                    <p className={styles.sub}>Carregando...</p>
                  ) : !jogos.medias ? (
                    <p className={styles.sub}>Ainda não jogou nenhum jogo registrado.</p>
                  ) : (
                    <>
                      <p>
                        {jogos.medias.games} jogos · {jogos.medias.wins} vitórias · {jogos.medias.points.toFixed(1)} pontos por jogo
                      </p>
                      {jogos.log.map((g) => (
                        <div key={g.gameId} className={styles.linha}>
                          <span>{g.ownTeamName} {g.ownScore} × {g.oppScore} {g.oppTeamName}</span>
                          <span className={styles.sub}>{g.points} pts · {g.rebounds} reb · {g.assists} ast</span>
                        </div>
                      ))}
                    </>
                  )}
                </Secao>
                <Secao icone={Dumbbell} titulo="Treinos e desafios">
                  <p>{f.treinos30} treino{f.treinos30 === 1 ? '' : 's'} com o Coach nos últimos 30 dias.</p>
                </Secao>
              </>
            )}
          </>
        )}
      </div>
      <BottomNav />
    </main>
  )
}

function Secao({ icone: Icone, titulo, children }) {
  return (
    <section className={styles.card}>
      <div className={styles.cardHeader}>
        <Icone size={14} /> {titulo.toUpperCase()}
      </div>
      {children}
    </section>
  )
}
