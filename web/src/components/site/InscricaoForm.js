'use client'

import { useState } from 'react'
import { addDoc, collection, serverTimestamp } from 'firebase/firestore'
import { db } from '@/lib/firebase'
import { ORG_ID, ageFromISO } from '@/lib/categories'
import styles from './InscricaoForm.module.css'

function mensagemWhatsapp(d, idade, turma, menor) {
  return [
    '*Pré-inscrição — Farmers*',
    `Atleta: ${d.nome}`,
    `Nascimento: ${d.nascimento.split('-').reverse().join('/')} (${idade} anos)`,
    `Turma: ${turma ? turma.name : d.turma}`,
    menor ? `Responsável: ${d.responsavel}` : null,
    `Telefone: ${d.telefone}`,
    d.experiencia ? `Experiência: ${d.experiencia}` : null,
    menor
      ? 'O responsável autoriza a participação e o uso de imagem nas atividades do projeto.'
      : 'Autorizo o uso de imagem nas atividades do projeto.',
  ]
    .filter(Boolean)
    .join('\n')
}

export default function InscricaoForm({ turmas, whatsapp }) {
  const [nascimento, setNascimento] = useState('')
  const [estado, setEstado] = useState('editando') // editando | enviando | enviado | erro
  const [linkWhatsapp, setLinkWhatsapp] = useState(null)
  const idade = ageFromISO(nascimento)
  const menor = idade !== null && idade < 18

  async function enviar(e) {
    e.preventDefault()
    const d = Object.fromEntries(new FormData(e.currentTarget))
    const turma = turmas.find((t) => t.id === d.turma)

    setEstado('enviando')
    try {
      const inscricao = {
        nome: d.nome.trim(),
        nascimento: d.nascimento,
        categoryId: d.turma,
        telefone: d.telefone.trim(),
        consentimento: true,
        status: 'pendente',
        origem: 'site',
        createdAt: serverTimestamp(),
      }
      if (menor && d.responsavel) inscricao.responsavel = d.responsavel.trim()
      if (d.experiencia?.trim()) inscricao.experiencia = d.experiencia.trim()

      await addDoc(collection(db, 'organizations', ORG_ID, 'inscricoes'), inscricao)

      if (whatsapp) {
        const texto = encodeURIComponent(mensagemWhatsapp(d, idade, turma, menor))
        setLinkWhatsapp(`https://wa.me/${whatsapp}?text=${texto}`)
      }
      setEstado('enviado')
    } catch (error) {
      console.error('[inscricao]', error)
      setEstado('erro')
    }
  }

  if (estado === 'enviado') {
    return (
      <div className={styles.form} role="status">
        <h3>Pré-inscrição recebida!</h3>
        <p>
          A equipe técnica vai entrar em contato pelo WhatsApp informado. Se o atleta for menor de idade, o
          responsável recebe um link para confirmar a autorização.
        </p>
        {linkWhatsapp && (
          <a href={linkWhatsapp} target="_blank" rel="noopener" className="btn btn-verde">
            Avisar também pelo WhatsApp
          </a>
        )}
      </div>
    )
  }

  return (
    <form className={styles.form} onSubmit={enviar}>
      {estado === 'erro' && (
        <p className={styles.aviso} role="alert">
          Não conseguimos enviar agora. Confira a internet e tente de novo.
        </p>
      )}

      <fieldset disabled={estado === 'enviando'}>
        <label>
          Nome do atleta
          <input name="nome" required autoComplete="name" maxLength={120} />
        </label>

        <div className={styles.linha}>
          <label>
            Data de nascimento
            <input
              name="nascimento"
              type="date"
              required
              value={nascimento}
              onChange={(e) => setNascimento(e.target.value)}
            />
          </label>
          <label>
            Turma
            <select name="turma" required defaultValue="">
              <option value="" disabled>
                Selecione
              </option>
              {turmas.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name} ({t.idade})
                </option>
              ))}
            </select>
          </label>
        </div>

        {menor && (
          <label>
            Nome do responsável
            <input name="responsavel" required maxLength={120} />
          </label>
        )}

        <label>
          WhatsApp para contato{menor ? ' (do responsável)' : ''}
          <input
            name="telefone"
            type="tel"
            required
            autoComplete="tel"
            minLength={8}
            maxLength={30}
            placeholder="(48) 9 0000-0000"
          />
        </label>

        <label>
          <span>
            Já jogou basquete? <span className={styles.opcional}>(opcional)</span>
          </span>
          <textarea name="experiencia" rows={3} maxLength={1000} />
        </label>

        <label className={styles.check}>
          <input type="checkbox" name="consentimento" required />
          <span>
            {menor
              ? 'Sou o responsável legal e autorizo a participação do atleta e o uso dos dados apenas para as atividades do projeto. O uso de imagem é pedido à parte, na autorização do responsável.'
              : 'Autorizo o uso dos meus dados apenas para as atividades do projeto.'}{' '}
            Veja os <a href="/termos" target="_blank">termos</a> e a <a href="/privacidade" target="_blank">privacidade</a>.
          </span>
        </label>

        <button type="submit" className="btn btn-vermelho">
          {estado === 'enviando' ? 'Enviando…' : 'Enviar pré-inscrição'}
        </button>
      </fieldset>
    </form>
  )
}
