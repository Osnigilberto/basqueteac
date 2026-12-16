import Link from 'next/link'
import PageHeader from '@/components/site/PageHeader'
import { site } from '@/lib/site'
import { getActiveCategories } from '@/lib/orgServer'
import styles from '../interno.module.css'

export const metadata = {
  title: 'Turmas',
  description: 'Turmas de basquete por faixa etária do Antônio Carlos Farmers.',
}
// Na prévia do link (WhatsApp etc.) o título da página, não só o nome do site
metadata.openGraph = { title: `${metadata.title} · ${site.nome}`, description: metadata.description, locale: 'pt_BR', type: 'website' }

// Relê as categorias ativas a cada 5 minutos
export const revalidate = 300

export default async function Turmas() {
  const turmas = await getActiveCategories()

  return (
    <>
      <PageHeader rotulo="Turmas" titulo="Escolha sua turma">
        Horários e locais estão sendo definidos. Faça a pré-inscrição e avisamos você assim que as aulas
        começarem.
      </PageHeader>

      <section className="secao">
        <div className="container">
          <div className={styles.grade3}>
            {turmas.map((t) => (
              <article key={t.id} className={styles.cartaoTurma}>
                <h3>{t.name}</h3>
                <span className={styles.idade}>{t.idade}</span>
                {t.foco && <p>{t.foco}</p>}
                <dl className={styles.detalhes}>
                  <dt>Dias</dt>
                  <dd>{t.dias || 'A definir'}</dd>
                  <dt>Local</dt>
                  <dd>{t.local || 'A definir'}</dd>
                </dl>
              </article>
            ))}
          </div>
          <p style={{ marginTop: 40, textAlign: 'center' }}>
            <Link href="/inscricao" className="btn btn-vermelho">
              Fazer pré-inscrição
            </Link>
          </p>
        </div>
      </section>
    </>
  )
}
