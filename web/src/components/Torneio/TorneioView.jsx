'use client'

// Classificação, jogos, chave e equipes de um torneio. Usado na página
// pública (/torneio/[id]) e na gestão (/app/torneios/[id]).

import { useMemo, useState } from 'react'
import Link from 'next/link'
import { Trophy, Medal, Radio } from 'lucide-react'
import { calcularTorneio, blocosDeJogos, nomeRodadaMata, formato } from '@/lib/torneio'
import { modalidade } from '@/lib/modalidade'
import ComoChegar from '@/components/ComoChegar/ComoChegar'
import styles from './TorneioView.module.css'

const ABAS = [
  { id: 'classificacao', titulo: 'Classificação' },
  { id: 'jogos', titulo: 'Jogos' },
  { id: 'chave', titulo: 'Chave' },
  { id: 'equipes', titulo: 'Equipes' },
]

/**
 * t: torneio (lerTorneio), placares: { gameId: {status,a,b} },
 * nomes: { uid: nome } (opcional), onPartida(situacao) (gestão, opcional),
 * linkJogo: prefixo do link do jogo ao vivo (ex.: "/app/game/").
 */
export default function TorneioView({ t, placares, nomes = {}, onPartida, linkJogo }) {
  const calc = useMemo(() => calcularTorneio(t, placares), [t, placares])
  const temGrupos = t.formato !== 'mata'
  const temChave = t.formato !== 'pontos'
  const abas = ABAS.filter((a) => (a.id === 'classificacao' ? temGrupos : a.id === 'chave' ? temChave : true))
  const [aba, setAba] = useState(abas[0].id)
  const nomeEq = (id) => calc.equipe(id)?.nome

  return (
    <div className={styles.wrap}>
      <Resumo t={t} calc={calc} nomeEq={nomeEq} />

      <nav className={styles.tabs}>
        {abas.map((a) => (
          <button key={a.id} type="button" className={`${styles.tab} ${aba === a.id ? styles.tabActive : ''}`} onClick={() => setAba(a.id)}>
            {a.titulo}
          </button>
        ))}
      </nav>

      {aba === 'classificacao' && <Classificacao t={t} calc={calc} />}
      {aba === 'jogos' && <Jogos t={t} calc={calc} onPartida={onPartida} linkJogo={linkJogo} />}
      {aba === 'chave' && <Chave t={t} calc={calc} onPartida={onPartida} />}
      {aba === 'equipes' && <Equipes t={t} nomes={nomes} />}

      {(t.local || t.endereco) && !t.encerrado && <ComoChegar local={t.local} endereco={t.endereco} ponto={t.localGeo} titulo="Como chegar ao torneio" />}
    </div>
  )
}

function Resumo({ t, calc, nomeEq }) {
  const mod = modalidade(t.modalidade)
  const pct = calc.total ? Math.round((calc.encerradas / calc.total) * 100) : 0
  const [campeao, vice, terceiro] = calc.podio
  return (
    <section className={styles.card}>
      <div className={styles.meta}>
        <span>{mod?.titulo || t.modalidade}</span>
        <span>· {formato(t.formato).titulo}</span>
        <span>· {t.equipes.length} equipes</span>
        {t.encerrado && <span className={styles.badgeDone}>Encerrado</span>}
      </div>
      {campeao ? (
        <div className={styles.podio}>
          <div className={styles.campeao}>
            <Trophy size={22} />
            <div>
              <small>Campeão</small>
              <strong>{nomeEq(campeao)}</strong>
            </div>
          </div>
          {vice && <div className={styles.podioLinha}><Medal size={16} /> 2º {nomeEq(vice)}</div>}
          {terceiro && <div className={styles.podioLinha}><Medal size={16} /> 3º {nomeEq(terceiro)}</div>}
        </div>
      ) : (
        <>
          <div className={styles.progressLabel}>
            {calc.encerradas} de {calc.total} jogos disputados
          </div>
          <div className={styles.progress}><span style={{ width: `${pct}%` }} /></div>
        </>
      )}
    </section>
  )
}

function Classificacao({ t, calc }) {
  const fiba3 = t.modalidade === '3x3' || t.modalidade === '3x3-sub12'
  const grupos = calc.nomesGrupos.length ? calc.nomesGrupos : ['A']
  const passam = t.formato === 'grupos' ? t.classificam : t.formato === 'pontos' ? 3 : 0
  return (
    <>
      {grupos.map((g) => (
        <section key={g} className={styles.card}>
          <h3 className={styles.cardTitle}>
            {t.formato === 'pontos' ? 'Tabela' : `Grupo ${g}`}
            {calc.gruposCompletos.has(g) && <span className={styles.badgeDone}>Fechado</span>}
          </h3>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>#</th>
                <th className={styles.left}>Equipe</th>
                <th>J</th>
                <th>V</th>
                <th>D</th>
                {!fiba3 && <th>Pts</th>}
                <th>Saldo</th>
              </tr>
            </thead>
            <tbody>
              {(calc.classificacao[g] || []).map((l, i) => (
                <tr key={l.equipe} className={i < passam ? styles.passa : ''}>
                  <td>{i + 1}</td>
                  <td className={styles.left}>{calc.equipe(l.equipe)?.nome}</td>
                  <td>{l.jogos}</td>
                  <td>{l.vitorias}</td>
                  <td>{l.derrotas}</td>
                  {!fiba3 && <td><strong>{l.pontos}</strong></td>}
                  <td>{l.saldo > 0 ? `+${l.saldo}` : l.saldo}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      ))}
      <p className={styles.nota}>
        {fiba3
          ? 'Desempate (FIBA 3x3): vitórias, confronto direto, média de pontos (até 21 por jogo) e pontos marcados.'
          : 'Desempate (FIBA): pontos de classificação (2 por vitória, 1 por derrota), confronto direto, saldo e pontos marcados.'}
        {t.formato === 'grupos' && ` Classificam ${t.classificam} por grupo${t.extras ? ` + ${t.extras} melhor(es) ${t.classificam + 1}º colocado(s)` : ''}.`}
      </p>
    </>
  )
}

function LinhaPartida({ s, onPartida, linkJogo }) {
  const a = s.rotuloA || 'A definir'
  const b = s.rotuloB || 'A definir'
  const venceuA = s.vencedor && s.vencedor === s.equipeA
  const venceuB = s.vencedor && s.vencedor === s.equipeB
  const conteudo = (
    <>
      <span className={`${styles.lado} ${venceuA ? styles.venceu : ''}`}>{a}</span>
      <span className={styles.placar}>
        {s.folga ? 'folga' : s.placarA != null ? `${s.placarA} × ${s.placarB}` : '×'}
        {s.aoVivo && <span className={styles.aoVivo}><Radio size={11} /> ao vivo</span>}
      </span>
      <span className={`${styles.lado} ${styles.ladoB} ${venceuB ? styles.venceu : ''}`}>{b}</span>
    </>
  )
  if (onPartida && !s.folga) {
    return <button type="button" className={`${styles.partida} ${styles.clicavel}`} onClick={() => onPartida(s)}>{conteudo}</button>
  }
  if (s.partida.gameId && linkJogo) {
    return <Link href={`${linkJogo}${s.partida.gameId}`} className={`${styles.partida} ${styles.clicavel}`}>{conteudo}</Link>
  }
  return <div className={styles.partida}>{conteudo}</div>
}

function Jogos({ t, calc, onPartida, linkJogo }) {
  return blocosDeJogos(t).map((b) => (
    <section key={b.titulo} className={styles.card}>
      <h3 className={styles.cardTitle}>{b.titulo}</h3>
      {b.partidas.map((p) => (
        <LinhaPartida key={p.id} s={calc.situacoes[p.id]} onPartida={onPartida} linkJogo={linkJogo} />
      ))}
    </section>
  ))
}

function Chave({ t, calc, onPartida }) {
  const mata = t.partidas.filter((p) => p.fase === 'mata')
  const rodadas = [...new Set(mata.map((p) => p.rodada))].sort((a, b) => a - b)
  const terceiro = t.partidas.find((p) => p.fase === 'terceiro')
  if (!mata.length) return <p className={styles.nota}>Sem mata-mata neste torneio.</p>
  return (
    <section className={styles.card}>
      <div className={styles.chave}>
        {rodadas.map((r) => {
          const ps = mata.filter((p) => p.rodada === r).sort((a, b) => a.ordem - b.ordem)
          return (
            <div key={r} className={styles.coluna}>
              <h4>{nomeRodadaMata(ps.length)}</h4>
              <div className={styles.colunaJogos}>
                {ps.map((p) => <CaixaChave key={p.id} s={calc.situacoes[p.id]} onPartida={onPartida} />)}
              </div>
            </div>
          )
        })}
      </div>
      {terceiro && (
        <div className={styles.terceiro}>
          <h4>Disputa de 3º lugar</h4>
          <CaixaChave s={calc.situacoes[terceiro.id]} onPartida={onPartida} />
        </div>
      )}
    </section>
  )
}

function CaixaChave({ s, onPartida }) {
  const linha = (rot, placar, venceu) => (
    <div className={`${styles.caixaLinha} ${venceu ? styles.venceu : ''}`}>
      <span>{rot || 'A definir'}</span>
      <b>{s.folga ? '' : placar ?? ''}</b>
    </div>
  )
  const corpo = (
    <>
      {linha(s.rotuloA, s.placarA, s.vencedor && s.vencedor === s.equipeA)}
      {linha(s.folga && !s.equipeB ? 'Folga' : s.rotuloB, s.placarB, s.vencedor && s.vencedor === s.equipeB)}
    </>
  )
  if (onPartida && !s.folga) return <button type="button" className={`${styles.caixa} ${styles.clicavel}`} onClick={() => onPartida(s)}>{corpo}</button>
  return <div className={styles.caixa}>{corpo}</div>
}

function Equipes({ t, nomes }) {
  return (
    <div className={styles.equipes}>
      {t.equipes.map((e) => (
        <section key={e.id} className={styles.card}>
          <h3 className={styles.cardTitle}>
            {e.nome}
            {e.grupo && t.formato === 'grupos' && <span className={styles.badge}>Grupo {e.grupo}</span>}
          </h3>
          {e.jogadores.length ? (
            <ul className={styles.elenco}>
              {e.jogadores.map((u) => <li key={u}>{nomes[u] || 'Jogador'}</li>)}
            </ul>
          ) : (
            <p className={styles.nota}>Elenco não informado.</p>
          )}
        </section>
      ))}
    </div>
  )
}
