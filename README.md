# Treinos JM

Aplicativo Android pessoal para treinar na academia do condomínio: monta o treino na hora com os
aparelhos que existem, mostra cada exercício em vídeo com os músculos destacados, registra séries e
cargas e cronometra o descanso. Tem proteção pós-parto para treinos sem pressão na barriga.

Contexto do produto: [PRODUCT.md](PRODUCT.md). Decisões visuais: [DESIGN.md](DESIGN.md).
O que motivou o redesenho: [docs/pesquisa-de-uso.md](docs/pesquisa-de-uso.md).

## Instalar no celular (cabo USB)

1. No celular: ative as **Opções do desenvolvedor** e a **Depuração USB** (já está ativo em quem
   instalava pelo AI Studio).
2. Ligue o celular no computador pelo cabo.
3. Dê dois cliques em **`Instalar no celular.bat`**.

O instalador baixa a versão mais recente, encontra o celular, instala e abre o app. Na primeira vez
ele baixa também a ferramenta `adb` do Google (cerca de 7 MB) para a pasta `ferramentas`.
Para o segundo celular, é só trocar o cabo e rodar de novo.

Se o celular ainda tiver a versão instalada pelo AI Studio, o instalador avisa que ela precisa ser
removida antes (a assinatura é outra) e pergunta se pode remover.

No Brasil, desde 30/09/2026 o Android exige verificação do desenvolvedor para instalar aplicativos
por fora da loja, mas a instalação por cabo USB (ADB), que é a que este instalador usa, fica de fora
dessa exigência.

## Como as versões são geradas

Cada envio para o GitHub dispara o fluxo **APK Android** (`.github/workflows/android.yml`), que
compila o app, roda os testes e gera capturas de tela das telas. No branch `main`, o APK é publicado
em *Releases* e passa a ser o que o instalador baixa.

Dois *secrets* do repositório controlam o build:

| Secret | Para que serve | Sem ele |
|---|---|---|
| `DEBUG_KEYSTORE_B64` | Chave de assinatura fixa, para uma versão nova instalar por cima da anterior. | Cada build sai com uma chave diferente e não é publicado. |
| `GOOGLE_SERVICES_JSON` | Liga o app ao projeto Firebase (login Google e dados na nuvem). | O app funciona no modo "sem conta", com os dados no aparelho. |

A chave de assinatura fica em `local/treinos-jm.keystore` (fora do Git). Para gravá-la como secret:

```powershell
gh secret set DEBUG_KEYSTORE_B64 --repo marvinds-ribeiro/Treinos-JM --body ([Convert]::ToBase64String([IO.File]::ReadAllBytes("local\treinos-jm.keystore")))
```

## Ligar na nuvem (mesmo banco de dados do AI Studio)

O app instalado por aqui é assinado com outra chave, então o Firebase precisa conhecê-la uma vez:

1. No [console do Firebase](https://console.firebase.google.com), abra o projeto criado pelo AI Studio,
   vá em **Configurações do projeto > Seus apps > app Android** (`com.aistudio.treinosmv.kxzpqr`).
2. Em **Impressões digitais do certificado SHA**, adicione as duas linhas de
   `local/impressoes-digitais.txt` (SHA-1 e SHA-256).
3. Baixe o `google-services.json` dessa mesma tela e grave como secret:

```powershell
gh secret set GOOGLE_SERVICES_JSON --repo marvinds-ribeiro/Treinos-JM < google-services.json
```

4. Se o projeto exigir App Check, registre um token de depuração em **App Check > Apps > Gerenciar
   tokens de depuração** e salve o mesmo valor em `local/appcheck-debug-token.txt`. O instalador
   passa esse token para o app ao abrir.

Enquanto isso não é feito, o botão **Usar sem conta** na tela de entrada deixa tudo funcionando com
os dados guardados no próprio celular.

## Vídeos dos exercícios

Os vídeos não fazem parte deste repositório nem do APK. Cada celular busca a demonstração na fonte
configurada em `ExerciseMediaStore.MEDIA_BASE_URL` na primeira vez que o exercício aparece e guarda
uma cópia local (Perfis > Vídeos dos exercícios > Baixar todos deixa tudo pronto para usar sem
internet). Quando não há vídeo, o app mostra a imagem do exercício ou o mapa muscular.

Para usar um pacote próprio de animações licenciadas, coloque os arquivos em
`app/src/main/assets/exercise_media/<id-do-exercício>.mp4`: eles têm prioridade sobre a internet.

## Estrutura

- `domain/` biblioteca de exercícios (`assets/exercises.json`), gerador de treino e modelos
- `data/` nuvem (Firestore), modo local, vídeos, rascunho do treino, IA do tutor
- `ui/components/` palco de vídeo, mapa muscular, cronômetro, kit de interface
- `ui/screens/` Treinar, Treino, Exercício, Academia, Histórico, Perfis
- `ferramentas/` instalador por USB

## Créditos

- Contornos do mapa muscular: [react-native-body-highlighter](https://github.com/HichamELBSI/react-native-body-highlighter) (MIT).
- Fontes: Plus Jakarta Sans e Inter (SIL Open Font License).
