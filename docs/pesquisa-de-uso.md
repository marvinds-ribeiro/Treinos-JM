# Pesquisa de uso: o que o redesenho resolve

**Método.** Um participante (o dono do app), relato espontâneo por voz em 30/11/2026, somado a uma
revisão heurística do código e das telas da versão feita no AI Studio. É uma amostra de uma pessoa:
serve para priorizar o que consertar agora, não para generalizar. A segunda usuária (pós-parto) ainda
não foi ouvida; ver "Próximas perguntas".

## O trabalho que o app é contratado para fazer

> Quando chego na academia do condomínio, quero abrir o celular, saber o que fazer e como fazer, e
> voltar a olhar só entre as séries.

## Achados, por impacto

| # | O que foi dito | O que estava acontecendo | O que mudou |
|---|---|---|---|
| 1 | "O desenho da ativação dos músculos está ridículo." | Boneco desenhado em Canvas, com músculos em formas geométricas. | Vídeo em loop da execução com os músculos destacados no topo da tela; mapa muscular anatômico (frente e costas) como apoio e reserva. |
| 2 | "Gerar treino guiado está demorando bastante." | O treino inteiro era escrito pelo Gemini a cada pedido, com até 45 s de espera e mais 45 s de segunda tentativa. | Biblioteca embutida de 121 exercícios e gerador local: o treino sai em milissegundos, sem internet. |
| 3 | "O contador tem que ser maior, a pessoa vai estar treinando." | Anel de 54 dp dentro de um cartão no meio da lista. | Painel preso ao rodapé com anel de 236 dp e número de 104 sp, aviso sonoro e vibração, tela sempre acesa. |
| 4 | "Inspire, expire... é só poluição visual." | Faixa animada alternando verde e vermelho sobre o desenho. | Removida. A respiração virou uma linha de texto em "Postura e erros comuns". |
| 5 | "A execução passo a passo está no lugar errado." | Passos vinham depois de equipamento, abas, desenho, alerta e séries. | "Como fazer" é o primeiro bloco depois do vídeo. |
| 6 | "Cuidados e postura pode ficar junto com o que evitar." | Dois cartões separados e distantes. | Um bloco só, "Postura e erros comuns", com "Faça" e "Evite". |
| 7 | "Os ícones dos aparelhos parecem feitos no Paint." | Desenhos em Canvas; 12 renders de boa qualidade estavam no projeto sem uso. | Fotos dos aparelhos na Academia, na lista do treino e na tela do exercício. |
| 8 | "O tutor de IA demorou bastante." | Modelo maior com raciocínio ligado. | Modelo mais rápido primeiro, resposta aparecendo enquanto é escrita, e opção de usar a API do Claude. |
| 9 | "Quero instalar sem loja, nos dois celulares." | Só pelo AI Studio. | Build automático no GitHub e instalador de um clique por USB. |

## Achados da revisão (ninguém pediu, mas atrapalhavam)

- **Séries perdidas.** O progresso do treino vivia só na memória; se o Android fechasse o app, sumia.
  Agora fica gravado no aparelho até o treino ser finalizado.
- **Carga sem memória.** Cada treino começava de uma carga genérica. Agora parte da última carga
  registrada naquele exercício, e a série feita vira o ponto de partida da seguinte.
- **Três botões pequenos por série.** Marcar, ajustar carga e ajustar repetições disputavam 32 dp cada.
  Agora só a série da vez fica aberta, com um botão "Concluir série" de largura total.
- **Negrito falso.** O app tinha um único arquivo de fonte por família; o Android engrossava o traço
  artificialmente. Agora cada peso é um arquivo real.
- **Dependência de login.** Sem a conta Google configurada, nada funcionava. Agora existe o modo sem
  conta, com os dados no próprio celular.
- **Troca de exercício às cegas.** Pedia um motivo e esperava a IA. Agora mostra na hora as opções que
  trabalham o mesmo músculo com os aparelhos marcados.

## Jornada depois do redesenho

1. **Abrir**: o app lembra quem treina neste celular.
2. **Montar**: foco, tempo, intensidade, um toque. O treino abre na hora.
3. **Ver**: vídeo, músculos, aparelho e como montar; três passos curtos.
4. **Fazer e marcar**: "Concluir série" dispara o descanso.
5. **Descansar**: número enorme, bipes nos três últimos segundos, o que vem a seguir.
6. **Avançar**: "Próximo exercício" no rodapé, sem voltar para a lista.
7. **Finalizar**: esforço percebido, conforto da barriga (pós-parto), anotação.
8. **Acompanhar**: treinos por semana e evolução de carga por exercício.

## Próximas perguntas (para testar com os dois)

- Com o celular apoiado a dois metros, dá para ler o descanso e o número da série? (teste de 5 segundos)
- Ela entende, sem explicação, por que um exercício entrou ou ficou de fora do treino dela?
- As cargas iniciais sugeridas ficaram leves ou pesadas demais nas duas primeiras semanas?
- Os 19 exercícios de solo que só têm imagem estática fazem falta em vídeo?
- Depois de um mês: a tela de evolução é aberta por vontade própria ou só existe?
