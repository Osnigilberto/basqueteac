import { gerarOg, ogTamanho, ogTipo } from '@/lib/ogImagem'

export const alt = 'Escudo do Antônio Carlos Farmers e o título da página'
export const size = ogTamanho
export const contentType = ogTipo

export default function Image() {
  return gerarOg({ titulo: 'Baixe o app', subtitulo: 'Treinos com IA, desafios, jogos e torneios no Android' })
}
