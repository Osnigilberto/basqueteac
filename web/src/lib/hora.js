// Hora do treino. O plano guarda `hora` ("19:00"); sem ela vale o horário da turma
// (texto livre como "Ter e Qui 19h"). Espelho de horaDoTexto em android/.../data/Gestao.kt.

/** "19h", "19:30", "19h30 às 21h" → "19:00" / "19:30"; senão null. */
export function horaDoTexto(t) {
  const m = String(t || '').match(/(\d{1,2})\s*(?:h|:)\s*(\d{2})?/i)
  if (!m || Number(m[1]) > 23) return null
  return `${m[1].padStart(2, '0')}:${m[2] || '00'}`
}

/** Texto de quando é o treino: "às 19:00" se o plano tem hora; senão o horário da turma. */
export const horaDoPlano = (plano, horarioTurma) => (plano?.hora ? `às ${plano.hora}` : horarioTurma || '')
