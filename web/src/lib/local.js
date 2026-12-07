// Endereço para o mapa a partir do texto livre do campo "Local".
// "Ginásio Municipal" sozinho pode cair em qualquer cidade: quando o texto não
// cita cidade/estado, completamos com a cidade da associação.

const CIDADE = 'Antônio Carlos - SC'

const tira = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()

export function enderecoCompleto(local) {
  const s = (local || '').trim()
  if (!s || /^a definir$/i.test(s)) return ''
  const n = tira(s)
  // Já cita a cidade, ou termina em estado ("..., Biguaçu - SC", "... / SC").
  if (n.includes('antonio carlos') || /[-,/]\s*[a-z]{2}\s*$/.test(n) || n.includes('santa catarina')) return s
  return `${s}, ${CIDADE}`
}
