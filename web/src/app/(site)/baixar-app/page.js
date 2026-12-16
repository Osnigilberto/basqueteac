import Image from 'next/image'
import PageHeader from '@/components/site/PageHeader'
import { site } from '@/lib/site'
import { APP_ANDROID, linkApk } from '@/lib/appAndroid'
import styles from './baixarApp.module.css'

export const metadata = {
  title: 'Baixar o app',
  description: `Baixe o app do ${site.nome} para Android: treinos, desafios, jogos, torneios e a gestão da associação.`,
  alternates: { canonical: '/baixar-app' },
}
// Na prévia do link (WhatsApp etc.) o título da página, não só o nome do site
metadata.openGraph = { title: `${metadata.title} · ${site.nome}`, description: metadata.description, locale: 'pt_BR', type: 'website' }

const PASSOS_ANDROID = [
  { titulo: 'Baixe o app', texto: `Toque em "Baixar o app" aqui em cima. O arquivo tem cerca de ${APP_ANDROID.tamanhoMb} MB: se puder, use o Wi-Fi.` },
  { titulo: 'Abra o arquivo', texto: 'Quando terminar, toque na notificação do download (ou abra em Arquivos → Downloads → Farmers.apk).' },
  { titulo: 'Permita a instalação', texto: 'Se o Android avisar que o app é de "fonte desconhecida", toque em Configurações, ligue "Permitir desta fonte" e volte. O aviso aparece porque o app ainda não está na Play Store.' },
  { titulo: 'Entre com o Google', texto: 'Abra o app e toque em "Entrar com Google". Use a mesma conta do site: seus treinos, desafios e dados da associação aparecem igualzinho.' },
]

const PASSOS_IPHONE = [
  { titulo: 'Abra no Safari', texto: `Entre em ${site.url.replace('https://', '')}/app pelo Safari (não funciona por outros navegadores no iPhone).` },
  { titulo: 'Compartilhar', texto: 'Toque no botão de compartilhar (o quadrado com a seta para cima), na barra de baixo.' },
  { titulo: 'Adicionar à Tela de Início', texto: 'Role a lista, toque em "Adicionar à Tela de Início" e depois em "Adicionar". O Farmers vira um ícone na tela, como um app.' },
]

function Passos({ lista }) {
  return (
    <ol className={styles.passos}>
      {lista.map((p, n) => (
        <li key={p.titulo}>
          <span className={styles.numero}>{n + 1}</span>
          <div>
            <strong>{p.titulo}</strong>
            <p>{p.texto}</p>
          </div>
        </li>
      ))}
    </ol>
  )
}

export default function BaixarApp() {
  return (
    <>
      <PageHeader rotulo="App" titulo="Leve o Farmers no bolso">
        Treinos com cronômetro, desafios com estrelas, jogos e torneios ao vivo e, para a comissão técnica, chamada e
        planejamento de treino com os exercícios animados na quadra.
      </PageHeader>

      <section className="secao">
        <div className={`container ${styles.grade}`}>
          <article className={styles.cartao}>
            <div className={styles.topo}>
              <Image src="/img/circular.png" alt="" width={64} height={64} />
              <div>
                <h2>Android</h2>
                <small>Versão {APP_ANDROID.versao} · cerca de {APP_ANDROID.tamanhoMb} MB · Android 9 ou mais novo</small>
              </div>
            </div>
            <a className={`btn btn-vermelho ${styles.baixar}`} href={linkApk()} download="Farmers.apk">
              Baixar o app (Android)
            </a>
            <h3>Como instalar</h3>
            <Passos lista={PASSOS_ANDROID} />
            <p className={styles.nota}>Quando sair uma versão nova, o próprio app avisa e traz você de volta para esta página.</p>
          </article>

          <article className={styles.cartao}>
            <div className={styles.topo}>
              <span className={styles.icone} aria-hidden>
                <svg viewBox="0 0 24 24" width="34" height="34" fill="currentColor"><path d="M16.4 12.6c0-2.6 2.1-3.8 2.2-3.9-1.2-1.8-3.1-2-3.7-2-1.6-.2-3.1.9-3.9.9-.8 0-2-.9-3.4-.9-1.7 0-3.3 1-4.2 2.6-1.8 3.1-.5 7.7 1.3 10.2.9 1.2 1.9 2.6 3.2 2.6 1.3-.1 1.8-.8 3.3-.8 1.6 0 2 .8 3.4.8 1.4 0 2.3-1.3 3.1-2.5 1-1.4 1.4-2.8 1.4-2.9-.1 0-2.7-1-2.7-4.1zM13.9 5c.7-.9 1.2-2 1-3.2-1 0-2.3.7-3 1.6-.7.8-1.2 2-1.1 3.1 1.2.1 2.3-.6 3.1-1.5z" /></svg>
              </span>
              <div>
                <h2>iPhone</h2>
                <small>Sem baixar nada: o site vira um app na tela de início</small>
              </div>
            </div>
            <a className={`btn btn-contorno ${styles.baixar}`} href="/app">Abrir o app no navegador</a>
            <h3>Como colocar na tela de início</h3>
            <Passos lista={PASSOS_IPHONE} />
            <p className={styles.nota}>Funciona também no computador: abra o app e entre com a sua conta Google.</p>
          </article>
        </div>
      </section>

      <section className="secao secao-creme">
        <div className={`container ${styles.seguro}`}>
          <h2>É seguro?</h2>
          <p>
            Sim. O app é do {site.nome}, feito pela própria associação. Ele usa a mesma conta Google do site, só pede a
            câmera quando você grava um treino ou troca a foto do perfil, e os dados dos atletas ficam protegidos: cada
            pessoa vê só o que a função dela permite.
          </p>
        </div>
      </section>
    </>
  )
}
