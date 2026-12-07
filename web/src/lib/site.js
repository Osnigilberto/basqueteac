// Configuração central do site — edite aqui contatos e PIX.
// Campos vazios ('') fazem o site mostrar "em breve" no lugar.

export const site = {
  nome: 'Antônio Carlos Farmers',
  nomeCurto: 'Farmers',
  cidade: 'Antônio Carlos',
  estado: 'SC',
  slogan: 'Basquete que planta futuro.',
  descricao:
    'Projeto social de basquete em Antônio Carlos, Santa Catarina. Esporte, disciplina e comunidade para crianças, jovens e adultos.',
  url: 'https://basqueteac.vercel.app', // trocar quando o domínio próprio for registrado

  contato: {
    // Número no formato internacional, só dígitos. Ex.: '5548999999999'
    whatsapp: '',
    instagram: '', // ex.: 'acfarmers' (sem @)
    email: '',
  },

  pix: {
    chave: '', // preencher após abrir a conta PJ da associação
    favorecido: 'Associação Antônio Carlos Farmers',
  },
}

// As turmas vêm das categorias ativas da associação (src/lib/orgServer.js),
// ligadas e desligadas em Configurações → Categorias no app.

export const nav = [
  { href: '/', label: 'Início' },
  { href: '/sobre', label: 'Sobre' },
  { href: '/turmas', label: 'Turmas' },
  { href: '/apoie', label: 'Apoie' },
  { href: '/baixar-app', label: 'App' },
]

export function whatsappLink(mensagem = '') {
  if (!site.contato.whatsapp) return null
  const texto = mensagem ? `?text=${encodeURIComponent(mensagem)}` : ''
  return `https://wa.me/${site.contato.whatsapp}${texto}`
}

export function instagramLink() {
  return site.contato.instagram ? `https://instagram.com/${site.contato.instagram}` : null
}
