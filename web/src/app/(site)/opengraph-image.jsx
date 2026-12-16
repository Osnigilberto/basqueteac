import { gerarOg, ogTamanho, ogTipo } from '@/lib/ogImagem'

export const alt = 'Escudo do Antônio Carlos Farmers e o título da página'
export const size = ogTamanho
export const contentType = ogTipo

export default function Image() {
  return gerarOg({ titulo: 'Basquete que planta futuro.', subtitulo: 'Projeto social de basquete em Antônio Carlos/SC' })
}
