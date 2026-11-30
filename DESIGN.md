# Design do Treinos JM

Registro das decisões visuais que estão no código. O app é uma superfície de operação: a pessoa está
no meio de uma tarefa (treinar), então clareza e alvo de toque vêm antes de expressão.

## A cena que decide tudo

Academia clara, celular apoiado a um ou dois metros, mãos ocupadas. Daí saem as três regras:
tema claro (os vídeos têm fundo branco e se fundem ao palco), números enormes onde o olhar é de longe
(descanso), e um único botão principal por etapa com no mínimo 58 dp de altura.

## Cor

Estratégia contida: neutros quentes e um verde. O vermelhão não é cor de marca, é dado.

| Papel | Token (`ui/theme/Color.kt`) | Valor | Onde aparece |
|---|---|---|---|
| Chão | `AlabasterBackground` | `#F4F2EC` | Fundo de todas as telas; mesmo tom do fundo das fotos dos aparelhos |
| Painel | `CeramicWhite` | `#FFFFFF` | Painéis e o palco do vídeo |
| Recuo | `SoftLinen` | `#EAE7DE` | Trilhas de progresso, série em foco, miniaturas sem foto |
| Linha | `EditorialHairline` | `#DDD9CE` | Divisores dentro de painel e contorno de opção não escolhida |
| Ação | `ClinicalSage` | `#245C55` | Botão principal, seleção, cronômetro de descanso |
| Ação suave | `PaleMintContainer` | `#DCEBE7` | Botões de mais e menos, número do passo, "Faça" |
| Músculo principal | `AnatomicalCrimson` | `#C9482D` | Só músculo trabalhado (amostrado dos vídeos) e exclusão |
| Músculo auxiliar | `AnatomicalCoral` | `#EBA996` | Só músculo auxiliar |
| Atenção | `TherapeuticAmber` / `AmberSoftContainer` | `#9A5A14` / `#FAF0DF` | "Evite" e a nota de proteção pós-parto |
| Texto | `DeepGraphite`, `SoftSlate`, `MutedAsh` | `#161B19`, `#4A5450`, `#66706C` | Principal, secundário, legenda |

O verde nunca decora: se está verde, dá para tocar ou está selecionado.

## Tipografia

- **Plus Jakarta Sans** (500, 600, 700, 800): títulos, botões e todos os números de medida, com
  algarismos tabulares (`numeralStyle`). O zero é limpo, sem ponto.
- **Inter** (400, 500, 600, 700): instruções e textos corridos.
- Cada peso é um arquivo próprio em `res/font`. Nunca usar um peso que não exista no arquivo: o Android
  sintetiza o negrito e o texto perde a forma.
- Escala (Material 3): corpo de instrução em 17 sp (`bodyLarge`), apoio em 15 sp, legenda em 13 sp.
  O número do descanso usa 108 sp; o resumo de séries do treino, 56 sp.

## Forma e espaço

- Painel: branco, raio 22 dp, sem borda e sem sombra, 18 dp de respiro interno. Painel não vai dentro
  de painel; dentro dele, separação é por linha fina ou por um bloco em `SoftLinen`.
- Controles: raio 16 dp. Altura mínima 58 dp para ação principal, 52 dp para opção, 48 dp para ícone.
- Margem lateral das telas: 20 dp. Entre painéis: 12 a 14 dp. Mais espaço acima de um título de seção
  do que abaixo dele.

## Componentes (`ui/components`)

- `ExerciseStage`: palco 4:3 branco. Vídeo em loop sem som, recortado pelo centro; enquanto não há
  vídeo, imagem do exercício ou `MuscleMap`. O botão no canto alterna vídeo e mapa.
- `MuscleMap`: corpo de frente e de costas em cinza quente; principal em vermelhão, auxiliar em coral.
- `RestTimerPanel`: preso ao rodapé, verde, anel de 236 dp, três ações de 60 dp. Bipe nos três
  últimos segundos, bipe longo e vibração ao zerar. Pode ser reduzido a uma faixa.
- `Panel`, `PrimaryButton`, `QuietButton`, `ChoicePill`, `Stepper`, `Measure`, `MuscleTag`,
  `EquipmentImage`, `ProfileBadge`, `StatFigure`, `EmptyState`.
- `EquipmentImage`: foto do aparelho quando existe; pictograma de traço único nos cinco sem foto
  (Smith, abdutora, kettlebell, caneleiras, elíptico) e no "peso do corpo".

## A tela do exercício

Ordem fixa, de cima para baixo: nome, vídeo, músculos, **Como fazer** (aparelho e montagem, passos
numerados, dica para sentir o músculo), **Séries** (só a série da vez fica aberta, com "Concluir
série"), **Postura e erros comuns** (Faça, Evite, respiração em uma linha), nota de proteção pós-parto
quando o perfil pede, e o tutor. No rodapé: o cronômetro durante o descanso, ou "Próximo exercício".

## Movimento

Quase nenhum. O anel do descanso anima a cada segundo; palco e painéis trocam por esmaecimento.
Não há animação de respiração, pulsação de músculos nem entrada coreografada de tela.

## Texto

Imperativo curto, de academia. Botão diz a ação ("Concluir série", "Montar treino"). Erro diz o que
houve e o que fazer. Sem emoji e sem exclamação.
