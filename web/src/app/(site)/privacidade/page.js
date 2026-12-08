import PageHeader from '@/components/site/PageHeader'
import Link from 'next/link'
import { privacidade, TERMO_DATA, TERMO_VERSAO } from '@/lib/termos'
import styles from '../interno.module.css'

export const metadata = { title: 'Privacidade', description: 'Como a Antônio Carlos Farmers cuida dos dados de atletas e famílias.' }

export default function Privacidade() {
  return (
    <>
      <PageHeader rotulo="Privacidade" titulo="Política de privacidade">
        Como cuidamos dos dados de atletas e famílias, em especial dos menores de idade.
      </PageHeader>
      <section className="secao">
        <div className={`container ${styles.texto}`}>
          {privacidade.map(([t, itens]) => (
            <div key={t}>
              <h2>{t}</h2>
              {itens.length > 1 ? <ul>{itens.map((i) => <li key={i}>{i}</li>)}</ul> : <p>{itens[0]}</p>}
            </div>
          ))}
          <p>
            Veja também os <Link href="/termos">termos de uso</Link>.
          </p>
          <p><small>Atualizado em {TERMO_DATA} · versão {TERMO_VERSAO}</small></p>
        </div>
      </section>
    </>
  )
}
