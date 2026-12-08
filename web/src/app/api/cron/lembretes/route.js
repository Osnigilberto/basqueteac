// Lembretes de 3 horas e de 30 minutos antes de treinos, jogos e torneios.
// Chamado a cada 10 minutos pelo GitHub Actions (.github/workflows/lembretes.yml na raiz do repositório),
// com Authorization: Bearer $CRON_SECRET. Cada lembrete sai uma vez só por horário (ver lib/eventos.js).
import { lembretesPendentes } from '@/lib/eventos'

export async function GET(request) {
  const segredo = process.env.CRON_SECRET
  if (!segredo || request.headers.get('authorization') !== `Bearer ${segredo}`) return new Response('Não autorizado', { status: 401 })
  const resultado = await lembretesPendentes()
  return Response.json({ em: new Date().toISOString(), resultado })
}
