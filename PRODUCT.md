# Treinos JM

> Contexto de produto para quem for mexer no app (pessoas ou agentes).
> Escrito a partir do pedido do dono do app em 30/11/2026, sem entrevista: o que está marcado
> como **suposição** não foi confirmado por ele.

## O que é

Aplicativo Android pessoal de um casal que treina na academia do condomínio. Monta o treino na hora
com os aparelhos que existem lá, mostra cada exercício em vídeo com os músculos destacados, registra
séries e cargas e cronometra o descanso. Não é produto comercial: são dois usuários e dois celulares.

## Quem usa

- **Ele**: quer hipertrofia e condicionamento, instala e mantém o app (cabo USB, modo desenvolvedor).
- **Ela**: 4 a 5 meses de pós-cesárea, com proteção contra diástase. Precisa de exercícios seguros e de
  entender por que cada um é seguro, sem alarmismo.

## A cena de uso

Academia pequena e clara. O celular fica apoiado no banco ou no chão, a um ou dois metros; as mãos
estão ocupadas ou suadas. A pessoa olha por dois segundos entre uma série e outra. Wi-Fi fraco ou
nenhum. É por isso que o app é claro (os vídeos têm fundo branco), usa números enormes no descanso,
tem um único botão grande por etapa, mantém a tela acesa e funciona sem rede.

## Trabalhos que o app faz

1. Chegar na academia e ter um treino pronto em um toque, sem esperar.
2. Ver alguém fazendo o exercício e qual músculo trabalha, antes de pegar o peso.
3. Marcar a série e enxergar o descanso de longe.
4. Lembrar a carga da última vez e mostrar a evolução.
5. Garantir que o treino dela não tenha nada que pressione a barriga.
6. Atualizar o app nos dois celulares sem loja e sem burocracia.

## Princípios

- **Sem espera no fluxo de treino.** O treino é montado no aparelho a partir da biblioteca embutida.
  A IA fica só no tutor de dúvidas e na ficha de aparelhos novos.
- **Imagem real no lugar de desenho.** Vídeo do exercício, foto do aparelho, mapa muscular anatômico.
- **Um trabalho por tela, uma ação principal por etapa.**
- **Segurança calma.** A proteção pós-parto é uma regra do gerador e uma nota curta no exercício, não um
  alerta piscando.
- **Nada de enfeite que se mexe.** O guia de inspirar e expirar animado foi removido a pedido.

## Voz

Português do Brasil, de academia: direto, concreto, no imperativo. "Solte o ar ao empurrar." Sem
jargão clínico desnecessário, sem emoji, sem exclamação.

## O que deve continuar

Quatro abas no rodapé (Treinar, Academia, Histórico, Perfis), vários perfis, academia personalizável,
histórico e evolução, cronômetro circular verde, paleta papel quente e verde-sálvia.

## Restrições

- Android nativo (Kotlin + Jetpack Compose), instalado por cabo USB. Sem Play Store.
- Dados no Firestore do projeto criado pelo AI Studio (login Google) ou só no aparelho (modo sem conta).
- Os vídeos de demonstração não pertencem a este projeto: são reproduzidos a partir da fonte original e
  guardados só no celular. Nunca entram no repositório.
- **Suposição**: os dois celulares são Android recentes (10 ou mais novo).
- **Suposição**: a academia tem estação multifuncional, acessórios de polia, halteres, esteira, banco
  regulável e colchonete (o padrão que já vinha marcado).

## O que este app não é

Não é rede social, não tem ranking, medalha nem sequência de dias. Não dá diagnóstico nem substitui
médico ou fisioterapeuta.
