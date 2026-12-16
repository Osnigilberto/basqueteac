import PageHeader from '@/components/site/PageHeader'
import InscricaoForm from '@/components/site/InscricaoForm'
import { site } from '@/lib/site'
import { getActiveCategories } from '@/lib/orgServer'

export const metadata = {
  title: 'Pré-inscrição',
  description: `Pré-inscrição nas turmas de basquete do ${site.nome}.`,
}
// Na prévia do link (WhatsApp etc.) o título da página, não só o nome do site
metadata.openGraph = { title: `${metadata.title} · ${site.nome}`, description: metadata.description, locale: 'pt_BR', type: 'website' }

export const revalidate = 300

export default async function Inscricao() {
  const turmas = await getActiveCategories()

  return (
    <>
      <PageHeader rotulo="Inscrição" titulo="Pré-inscrição">
        Preencha os dados abaixo. A equipe técnica recebe a sua pré-inscrição e entra em contato quando as
        turmas abrirem.
      </PageHeader>
      <section className="secao">
        <div className="container">
          <InscricaoForm
            turmas={turmas.map(({ id, name, idade }) => ({ id, name, idade }))}
            whatsapp={site.contato.whatsapp}
          />
        </div>
      </section>
    </>
  )
}
