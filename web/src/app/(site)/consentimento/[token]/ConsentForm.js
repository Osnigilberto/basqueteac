'use client'

import { useActionState } from 'react'
import { confirmarConsentimento } from './actions'
import styles from '@/components/site/InscricaoForm.module.css'

export default function ConsentForm({ token, atleta }) {
  const [estado, acao, enviando] = useActionState(confirmarConsentimento.bind(null, token), {})

  if (estado?.ok) {
    return (
      <div className={styles.form} role="status">
        <h3>Autorização confirmada!</h3>
        <p>
          Obrigado. {atleta} já pode entrar no app da Farmers com a conta Google cadastrada. Guarde este
          link: ele não vale mais para uma nova confirmação.
        </p>
      </div>
    )
  }

  return (
    <form className={styles.form} action={acao}>
      {estado?.erro && (
        <p className={styles.aviso} role="alert">
          {estado.erro}
        </p>
      )}
      <fieldset disabled={enviando}>
        <label>
          Nome completo do responsável
          <input name="nome" required autoComplete="name" maxLength={120} />
        </label>
        <div className={styles.linha}>
          <label>
            Parentesco
            <select name="parentesco" required defaultValue="">
              <option value="" disabled>
                Selecione
              </option>
              <option>Mãe</option>
              <option>Pai</option>
              <option>Avó/Avô</option>
              <option>Tia/Tio</option>
              <option>Responsável legal</option>
            </select>
          </label>
          <label>
            WhatsApp
            <input name="telefone" type="tel" required autoComplete="tel" maxLength={30} placeholder="(48) 9 0000-0000" />
          </label>
        </div>
        <label className={styles.check}>
          <input type="checkbox" name="aceite" required />
          <span>
            Sou responsável por {atleta} e autorizo a participação nas atividades da Associação Antônio Carlos
            Farmers e o uso dos dados descritos acima.
          </span>
        </label>
        <label className={styles.check}>
          <input type="checkbox" name="imagem" />
          <span>
            Autorizo também o uso de fotos e vídeos de {atleta} em jogos e treinos nas redes sociais da
            associação. <em className={styles.opcional}>(opcional)</em>
          </span>
        </label>
        <button type="submit" className="btn btn-vermelho">
          {enviando ? 'Confirmando…' : 'Confirmar autorização'}
        </button>
      </fieldset>
    </form>
  )
}
