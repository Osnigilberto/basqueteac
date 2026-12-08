import PageHeader from '@/components/site/PageHeader'
import Link from 'next/link'
import { termosDeUso, TERMO_DATA, TERMO_VERSAO } from '@/lib/termos'
import styles from '../interno.module.css'

export const metadata = { title: 'Termos de uso', description: 'Regras de uso do app e do site da Antônio Carlos Farmers.' }

export default function Termos() {
  return (
    <>
      <PageHeader rotulo="Termos" titulo="Termos de uso">
        Regras simples para usar o app e o site da associação.
      </PageHeader>
      <section className="secao">
        <div className={`container ${styles.texto}`}>
          {termosDeUso.map(([t, itens]) => (
            <div key={t}>
              <h2>{t}</h2>
              {itens.length > 1 ? <ul>{itens.map((i) => <li key={i}>{i}</li>)}</ul> : <p>{itens[0]}</p>}
            </div>
          ))}
          <p>
            Veja também a <Link href="/privacidade">política de privacidade</Link>.
          </p>
          <p><small>Atualizado em {TERMO_DATA} · versão {TERMO_VERSAO}</small></p>
        </div>
      </section>
    </>
  )
}
