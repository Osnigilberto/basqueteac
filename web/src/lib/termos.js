// Termos de uso e política de privacidade (páginas /termos e /privacidade e a
// autorização do responsável em /consentimento). Ao mudar o conteúdo, suba a versão:
// cada aceite guarda a versão que o responsável leu (members/{uid}.consent.versao).
//
// IMPORTANTE: rascunho para a diretoria revisar (de preferência com apoio jurídico)
// antes de usar com famílias. Não é parecer legal.

export const TERMO_VERSAO = '2026-12-rascunho-2'
export const TERMO_DATA = 'dezembro de 2026'

/** O que a associação guarda, quem vê e os direitos (resumo da autorização). */
export const resumo = {
  dados: [
    'Nome, apelido, data de nascimento, foto de perfil e posição em quadra.',
    'Presença nos treinos, estatísticas de jogos e resultados de desafios.',
    'Treinos com a câmera do celular: a análise do movimento é feita no próprio aparelho; o vídeo não é enviado para a associação.',
    'Nome e telefone do responsável, para contato da comissão técnica.',
  ],
  quemVe: 'A diretoria e a comissão técnica da categoria. Colegas da mesma categoria veem nome, foto e ranking dos desafios.',
  direitos:
    'A autorização pode ser revogada a qualquer momento pelo contato da associação; nesse caso o acesso do atleta é suspenso e os dados podem ser apagados a pedido.',
}

/** Seções das páginas: [título, parágrafos ou itens]. */
export const termosDeUso = [
  ['Quem somos', ['A Associação Antônio Carlos Farmers é um projeto social de basquete em Antônio Carlos (SC), sem fins lucrativos. O app e o site servem para organizar treinos, jogos, torneios e a comunicação com atletas e famílias. O uso é gratuito.']],
  ['Quem pode usar', ['Atletas, responsáveis, comissão técnica e diretoria da associação. Atletas menores de 18 anos só têm o acesso liberado depois da autorização de um responsável.']],
  ['Conta', ['A entrada é feita com uma conta Google. Cada pessoa usa a própria conta e cuida dela. A diretoria aprova os cadastros e define a turma de cada atleta.']],
  ['Uso correto', ['Respeite colegas, técnicos e adversários.', 'Não publique fotos ou dados de outras pessoas sem autorização.', 'Os números de jogos e treinos servem para acompanhar a evolução, não para expor ninguém.']],
  ['Fotos e vídeos', ['Fotos e vídeos de atletas menores só aparecem fora do app (redes sociais, cards de resultado) quando o responsável autorizou o uso de imagem. Essa autorização é separada da autorização geral e o responsável pode retirá-la a qualquer momento na tela do filho.', 'Atletas maiores de idade decidem por si em Editar perfil (“Uso de imagem”); a opção começa desmarcada. Sem autorização, o cartão de resultado mostra só o apelido e o número da camisa.']],
  ['Mudanças', ['Quando estes termos mudarem, avisamos no app. As autorizações registram a versão que foi aceita.']],
]

export const privacidade = [
  ['Que dados guardamos', resumo.dados],
  ['Para que usamos', ['Organizar turmas, chamadas, treinos e jogos.', 'Mostrar a evolução do atleta para ele, para o responsável e para a comissão técnica.', 'Avisar sobre treinos, jogos e resultados.']],
  ['Quem vê', [resumo.quemVe, 'Responsáveis veem os dados dos próprios filhos. Nada é vendido ou repassado a empresas.']],
  ['Câmera', ['Nos treinos com IA, a análise do movimento acontece no celular. O vídeo só fica guardado no próprio aparelho, se a pessoa escolher gravar.']],
  ['Onde fica', ['Os dados ficam no Firebase (Google), com acesso restrito por regras de segurança: cada pessoa só lê o que precisa.']],
  ['Seus direitos', [resumo.direitos, 'Você pode pedir para ver, corrigir ou apagar os seus dados (ou os do seu filho) pelo contato da associação.']],
]
