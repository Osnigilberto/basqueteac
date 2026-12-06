package com.basqueteac.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Regras resumidas, em português, a partir dos documentos oficiais da FIBA:
// Regras Oficiais de Basquete 2026, Regras Oficiais de 3x3 (vigentes desde 01/01/2026)
// e Manual de Minibasquete. Texto escrito para o app, não é tradução oficial.

private data class Bloco(val icone: ImageVector, val titulo: String, val itens: List<String>)
private data class AbaRegra(val id: String, val titulo: String, val intro: String, val blocos: List<Bloco>)

private val ABAS = listOf(
    AbaRegra(
        "3x3", "3x3",
        "Meia quadra, uma cesta, três contra três. É a versão de meia quadra que virou modalidade olímpica.",
        listOf(
            Bloco(
                Icons.Filled.CropFree, "Quadra e equipes",
                listOf(
                    "Joga-se em meia quadra com uma única cesta. A quadra oficial tem 15 m × 11 m, linha de 2 pontos a 6,75 m e lance livre a 5,80 m.",
                    "Embaixo da cesta fica o semicírculo sem carga: ali o defensor não pode cavar falta de ataque.",
                    "Cada equipe tem no máximo 4 jogadores: 3 em quadra e 1 reserva. Não há técnico no banco nem orientação de fora.",
                    "A bola é a própria do 3x3, usada em todas as categorias.",
                ),
            ),
            Bloco(
                Icons.Filled.SportsBasketball, "Pontuação",
                listOf(
                    "Cesta de dentro do arco: 1 ponto.",
                    "Cesta de fora do arco: 2 pontos.",
                    "Lance livre convertido: 1 ponto.",
                    "O arremesso é de fora quando nenhum dos pés está dentro ou em cima da linha do arco.",
                ),
            ),
            Bloco(
                Icons.Filled.EmojiEvents, "Tempo e vitória",
                listOf(
                    "Um único período de 10 minutos. O relógio para com a bola morta e nos lances livres.",
                    "Morte súbita: quem chegar primeiro a 21 pontos vence, desde que seja no tempo normal.",
                    "Se acabar empatado, há 1 minuto de intervalo e prorrogação: vence quem fizer 2 pontos primeiro.",
                    "Cara ou coroa define a primeira posse. Quem ganha escolhe entre a posse do início ou a da prorrogação.",
                    "Sem placar eletrônico, a FIBA recomenda combinar tempo e pontos: 10 min/10 pts, 15 min/15 pts ou 21 min/21 pts.",
                    "A equipe que não tiver 3 jogadores prontos no horário perde por W.O. (resultado w-0).",
                ),
            ),
            Bloco(
                Icons.Filled.SwapHoriz, "Como a bola circula",
                listOf(
                    "Depois de uma cesta, quem sofreu recomeça de baixo da cesta (dentro da quadra, não da linha de fundo) levando a bola para fora do arco, em passe ou drible. Nesse momento o defensor não pode disputar a bola dentro do semicírculo.",
                    "Após rebote defensivo, roubo ou toco, é preciso \"limpar\" a bola: levá-la para fora do arco antes de atacar.",
                    "Rebote de ataque não precisa limpar: pode arremessar direto.",
                    "Depois de bola morta (falta, saída, violação), o jogo recomeça com o \"check-ball\": troca de bola entre defensor e atacante no topo, atrás do arco.",
                    "Bola presa: posse para quem estava defendendo, com check-ball.",
                ),
            ),
            Bloco(
                Icons.Filled.Timer, "Posse e retardo",
                listOf(
                    "A equipe tem 12 segundos para arremessar. O relógio de posse começa quando a bola fica à disposição do atacante.",
                    "Sem relógio de posse, o árbitro avisa contando em voz alta os últimos 5 segundos.",
                    "Dentro do arco, o atacante não pode driblar de costas ou de lado para a cesta por mais de 3 segundos seguidos.",
                    "Enrolar sem tentar pontuar é violação.",
                ),
            ),
            Bloco(
                Icons.Filled.FrontHand, "Faltas no 3x3",
                listOf(
                    "Ninguém é excluído por número de faltas pessoais. A equipe entra no bônus depois de 6 faltas coletivas.",
                    "Falta no arremesso de dentro do arco que erra: 1 lance livre. De fora do arco que erra: 2 lances livres. Se a cesta cai, vale a cesta + 1 lance livre.",
                    "Faltas coletivas 7, 8 e 9: sempre 2 lances livres. Da 10ª em diante: 2 lances livres + posse de bola.",
                    "Falta técnica: 1 lance livre, cobrado na hora. Falta de ataque não dá lance livre: a bola vai para o adversário.",
                    "Falta antidesportiva conta como 2 faltas coletivas. Duas antidesportivas do mesmo jogador = desqualificado do jogo.",
                ),
            ),
            Bloco(
                Icons.Filled.PauseCircle, "Substituições e tempo",
                listOf(
                    "Substituição com a bola morta, antes do check-ball ou do lance livre, atrás da linha de fundo. Não precisa avisar a mesa.",
                    "Cada equipe tem 1 pedido de tempo de 30 segundos.",
                ),
            ),
            Bloco(
                Icons.Filled.ChildCare, "Sub-12 (adaptação oficial)",
                listOf(
                    "Se der, a cesta pode ser baixada para 2,60 m.",
                    "Na prorrogação vence quem pontuar primeiro.",
                    "Sem relógio de posse: o árbitro conta os últimos 5 segundos quando a equipe não ataca.",
                    "Sem bônus de faltas: as faltas voltam com check-ball, exceto no arremesso, técnicas e antidesportivas.",
                    "Sem pedidos de tempo.",
                ),
            ),
        ),
    ),
    AbaRegra(
        "5x5", "5x5",
        "O basquete tradicional, em quadra inteira, cinco contra cinco.",
        listOf(
            Bloco(
                Icons.Filled.CropFree, "Quadra e equipes",
                listOf(
                    "Quadra de 28 m × 15 m, linha de 3 pontos a 6,75 m e lance livre a 5,80 m.",
                    "Cinco jogadores de cada lado em quadra. Na súmula oficial cabem até 12 por equipe.",
                    "Bola tamanho 7 no masculino adulto e tamanho 6 no feminino.",
                ),
            ),
            Bloco(
                Icons.Filled.SportsBasketball, "Pontuação",
                listOf(
                    "Cesta de dentro da linha de 3: 2 pontos.",
                    "Cesta de fora da linha de 3: 3 pontos.",
                    "Lance livre: 1 ponto.",
                ),
            ),
            Bloco(
                Icons.Filled.AccessTime, "Tempo de jogo",
                listOf(
                    "4 quartos de 10 minutos. Intervalo de 2 minutos entre os quartos e de 15 minutos no meio do jogo.",
                    "Empate no fim: prorrogação de 5 minutos, quantas forem necessárias até ter um vencedor.",
                    "O relógio de jogo para na bola morta, nas faltas e nos pedidos de tempo.",
                ),
            ),
            Bloco(
                Icons.Filled.Timer, "Posse de bola",
                listOf(
                    "24 segundos para arremessar. A bola precisa tocar o aro para o relógio reiniciar.",
                    "Rebote de ataque reinicia o relógio em 14 segundos. Falta a favor do ataque no campo de ataque devolve pelo menos 14 segundos.",
                    "8 segundos para passar a bola do campo de defesa para o campo de ataque.",
                    "Depois de passar para o ataque, a equipe não pode voltar com a bola para o campo de defesa.",
                    "O atacante não pode ficar mais de 3 segundos seguidos dentro do garrafão adversário.",
                ),
            ),
            Bloco(
                Icons.Filled.FrontHand, "Faltas no 5x5",
                listOf(
                    "Com 5 faltas (pessoais e técnicas somadas) o jogador é excluído e precisa ser substituído.",
                    "A equipe entra no bônus depois de 4 faltas coletivas no quarto: da 5ª em diante, toda falta pessoal de defesa vale 2 lances livres. As faltas coletivas zeram a cada quarto; as da prorrogação contam como 4º quarto.",
                    "Duas faltas flagrantes, ou uma flagrante e uma técnica, desqualificam o jogador do jogo.",
                    "Falta em arremesso que erra: 2 lances livres (3 se era de 3). Se a cesta cai: cesta + 1 lance livre.",
                ),
            ),
            Bloco(
                Icons.Filled.PauseCircle, "Pedidos de tempo",
                listOf(
                    "2 pedidos no 1º tempo e 3 no 2º tempo (no máximo 2 deles nos últimos 2 minutos do 4º quarto).",
                    "1 pedido em cada prorrogação. Pedido que não é usado não passa para a fase seguinte.",
                    "Cada pedido dura 1 minuto.",
                ),
            ),
        ),
    ),
    AbaRegra(
        "mini", "Minibasquete",
        "Para crianças até 12 anos. O foco é diversão, participação de todos e aprender os fundamentos.",
        listOf(
            Bloco(
                Icons.Filled.Groups, "Todos jogam",
                listOf(
                    "Todo jogador precisa entrar em quadra pelo menos em cada metade do jogo.",
                    "Uma boa prática é parar o jogo no meio de cada quarto para uma substituição obrigatória.",
                    "Pode-se tirar de quadra quem fizer 10 pontos (podendo voltar depois), para envolver o time todo.",
                    "Substituições podem ser feitas com o jogo em andamento ou quando o árbitro parar a partida.",
                ),
            ),
            Bloco(
                Icons.Filled.SportsBasketball, "Pontuação adaptada",
                listOf(
                    "Arremesso de fora da linha de 3 vale só 2 pontos, para não incentivar chute longo antes da técnica estar pronta.",
                    "Para desestimular ainda mais, pode valer 1 ponto ou não contar.",
                ),
            ),
            Bloco(
                Icons.Filled.FrontHand, "Faltas",
                listOf(
                    "Ninguém é excluído por 5 faltas: a criança continua jogando.",
                    "Se alguém estiver jogando de forma bruta, o árbitro pode substituí-lo.",
                ),
            ),
            Bloco(
                Icons.Filled.CropFree, "Equipamento",
                listOf(
                    "Altura da cesta: 2,60 m para sub-12, 2,43 m para sub-10 e 1,83 m para sub-6 (a oficial é 3,05 m).",
                    "Bola: tamanho 5 no sub-12, tamanho 5 mais macia no sub-8 e tamanho 3 no sub-6.",
                    "Se não der para baixar a cesta, pode-se dar ponto quando a bola bate no aro, na tabela ou na rede.",
                ),
            ),
        ),
    ),
    AbaRegra(
        "racha", "Racha e 1x1",
        "Jogos informais do grupo. Não existe regulamento FIBA para 1x1: valem as regras da casa.",
        listOf(
            Bloco(
                Icons.Filled.Groups, "Racha livre",
                listOf(
                    "Pontuação do 5x5: 2 pontos dentro do arco, 3 de fora e 1 no lance livre.",
                    "Você escolhe se tem limite de pontos (11, 15, 21, 30…) ou se o jogo é encerrado quando o grupo decidir.",
                    "Relógio de posse opcional: 24, 14 ou 12 segundos.",
                    "Faltas e violações seguem o padrão FIBA.",
                ),
            ),
            Bloco(
                Icons.Filled.SportsBasketball, "1x1",
                listOf(
                    "Mesma pontuação: 2 dentro do arco, 3 de fora, 1 no lance livre.",
                    "Posse de 14 segundos.",
                    "Faltas e violações seguem o padrão FIBA.",
                ),
            ),
        ),
    ),
    AbaRegra(
        "faltas", "Faltas e violações",
        "Valem para todas as modalidades, com as diferenças de cada uma explicadas nas outras abas.",
        listOf(
            Bloco(
                Icons.Filled.FrontHand, "Tipos de falta",
                listOf(
                    "Pessoal: contato ilegal com o adversário (empurrar, segurar, bloquear de forma irregular).",
                    "Técnica: infração sem contato, ligada a comportamento (reclamar, desrespeitar, atrasar o jogo).",
                    "Disruptiva (5x5, nova em 2026): contato desnecessário para parar um contra-ataque ou o relógio no fim do quarto, ou falta por trás/de lado em quem parte livre para a cesta. Dá 2 lances livres + reposição no ataque.",
                    "Flagrante (5x5, nome novo da antiga antidesportiva): contato que fere o espírito esportivo, imprudente, violento ou excessivo. Dá lances livres + posse. Duas flagrantes = desqualificação do jogo.",
                    "Antidesportiva (3x3): continua com esse nome no 3x3; conta como 2 faltas coletivas.",
                    "Desqualificante: atitude grave. O jogador é expulso na hora.",
                    "Falta de ataque: cometida por quem está com a bola (ou pela equipe que ataca). Não dá lance livre.",
                ),
            ),
            Bloco(
                Icons.Filled.Block, "Violações",
                listOf(
                    "Andar: mover o pé de apoio ou dar passos com a bola na mão sem driblar.",
                    "Drible duplo: driblar, segurar a bola e voltar a driblar.",
                    "Bola fora: a bola, ou quem está com ela, toca a linha ou sai da quadra.",
                    "Interferência: tocar a bola quando ela já está descendo em direção à cesta ou dentro do cilindro do aro.",
                    "3 segundos no garrafão (5x5), 8 segundos para passar o meio da quadra (5x5) e tempo de posse esgotado.",
                ),
            ),
            Bloco(
                Icons.Filled.Gavel, "Como o app ajuda",
                listOf(
                    "No jogo ao vivo, toque no jogador e use o \"+\" de Faltas: o app soma a falta do jogador e a do time.",
                    "O placar mostra \"Bônus\" quando a próxima falta já dá lances livres, e avisa quando um jogador chega ao limite de faltas.",
                ),
            ),
        ),
    ),
    AbaRegra(
        "sumula", "Estatísticas",
        "Como cada número do app é contado durante o jogo.",
        listOf(
            Bloco(
                Icons.Filled.BarChart, "O que marcamos",
                listOf(
                    "Pontos: cada cesta soma o valor dela (1, 2 ou 3, conforme a modalidade). Lance livre soma 1.",
                    "Rebote: recuperar a bola depois de um arremesso errado, no ataque ou na defesa.",
                    "Assistência: o passe que leva diretamente a uma cesta do companheiro.",
                    "Toco: desviar ou bloquear o arremesso do adversário.",
                    "Roubo: tirar a bola do adversário, interceptando um passe ou desarmando o drible.",
                    "Faltas: as faltas pessoais de cada jogador (nas modalidades com controle de faltas).",
                ),
            ),
            Bloco(
                Icons.Filled.Scoreboard, "MVP e ranking",
                listOf(
                    "O MVP do jogo é quem tem a maior soma de pontos, rebotes, assistências, tocos e roubos. Empates dividem o prêmio.",
                    "O ranking do mês usa os jogos encerrados. Jogos excluídos não entram.",
                ),
            ),
        ),
    ),
)

private fun abaInicial(id: String?): String = when (id) {
    "3x3", "3x3-sub12" -> "3x3"
    "5x5" -> "5x5"
    "mini" -> "mini"
    "racha", "1x1" -> "racha"
    "faltas", "sumula" -> id
    else -> "3x3"
}

@Composable
internal fun RegrasScreen(inicial: String?) {
    var aba by rememberSaveable { mutableStateOf(abaInicial(inicial)) }
    val atual = ABAS.first { it.id == aba }

    TelaInterna(titulo = "Regras do jogo", rotulo = "FIBA · em português") {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ABAS.forEach { a -> Chip(a.id == aba, a.titulo) { aba = a.id } }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text(
                    atual.intro, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            items(atual.blocos, key = { atual.id + it.titulo }) { b ->
                Secao(b.icone, b.titulo, extra = { IconeEmCaixa(b.icone, MaterialTheme.colorScheme.secondary, 34.dp) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        b.itens.forEach { t ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = 8.dp).size(6.dp).let { m -> m }) {
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(6.dp)) {}
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(t, style = MaterialTheme.typography.bodyMedium, lineHeight = 21.sp)
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Info, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Resumo feito para o app a partir das Regras Oficiais de Basquete FIBA 2026, das Regras Oficiais de 3x3 (vigentes desde 1º/01/2026) e do Manual de Minibasquete da FIBA. Em caso de dúvida, vale o texto oficial.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
