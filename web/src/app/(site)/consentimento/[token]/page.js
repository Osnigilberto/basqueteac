import PageHeader from '@/components/site/PageHeader'
import { adminDb } from '@/lib/firebaseAdmin'
import { ORG_ID } from '@/lib/categories'
import ConsentForm from './ConsentForm'
import { termo, TERMO_VERSAO } from './termo'
import styles from '../../interno.module.css'

export const metadata = {
  title: 'Autorização do responsável',
  robots: { index: false, follow: false },
}

async function carregar(token) {
  if (!/^[a-f0-9]{32}$/.test(token)) return { erro: 'Link inválido.' }
  let snap
  try {
    snap = await adminDb().doc(`organizations/${ORG_ID}/consents/${token}`).get()
  } catch (error) {
    console.error('[consentimento]', error)
    return { erro: 'Não foi possível abrir a autorização agora. Tente de novo em instantes.' }
  }
  if (!snap.exists) return { erro: 'Link inválido.' }
  const c = snap.data()
  if (c.status !== 'pendente') return { erro: 'Esta autorização já foi confirmada. Obrigado!' }
  if (c.expiresAt?.toDate() < new Date()) return { erro: 'Este link expirou. Peça um novo à associação.' }
  // Só o primeiro nome aparece para quem abre o link
  return { atleta: (c.athleteName ?? 'o atleta').split(' ')[0] }
}

export default async function Consentimento({ params }) {
  const { token } = await params
  const { erro, atleta } = await carregar(token)

  return (
    <>
      <PageHeader rotulo="Autorização" titulo={erro ? 'Autorização do responsável' : `Autorização para ${atleta}`}>
        {erro ?? `${atleta} foi cadastrado na Associação Antônio Carlos Farmers. Por ser menor de idade, precisamos da sua autorização antes de liberar o acesso ao app.`}
      </PageHeader>
      {!erro && (
        <section className="secao">
          <div className={`container ${styles.texto}`}>
            <h2>O que a associação guarda</h2>
            <ul>
              {termo.dados.map((d) => (
                <li key={d}>{d}</li>
              ))}
            </ul>
            <h2>Quem vê</h2>
            <p>{termo.quemVe}</p>
            <h2>Seus direitos</h2>
            <p>{termo.direitos}</p>
            <p>
              Leia também os <a href="/termos" target="_blank">termos de uso</a> e a{' '}
              <a href="/privacidade" target="_blank">política de privacidade</a>. A autorização guarda a versão {TERMO_VERSAO}.
            </p>
            <ConsentForm token={token} atleta={atleta} />
          </div>
        </section>
      )}
    </>
  )
}
