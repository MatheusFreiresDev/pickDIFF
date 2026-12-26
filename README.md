# PickDiff

Assistente de draft para League of Legends. É um aplicativo desktop para Windows que analisa a composição dos times e sugere opções da **sua** pool de campeões, sempre com a justificativa de cada sugestão.

> **Versão 0.1.0 (MVP).** Funciona, mas os atributos dos campeões ainda são um rascunho e precisam de revisão.

## Usar (sem instalar nada)

1. Baixe o `PickDiff-windows.zip` na página de [Releases](https://github.com/MatheusFreiresDev/pickDIFF/releases).
2. Extraia o zip (botão direito → **Extrair tudo**).
3. Abra a pasta `PickDiff` e dê dois cliques em **`Abrir PickDiff.bat`**.
4. Na primeira vez, o Windows pode avisar que o app não é assinado: **Mais informações → Executar assim mesmo**.

O pacote leva um Java próprio. Só funciona no Windows 64 bits. A primeira abertura precisa de internet para baixar os campeões; depois funciona offline.

## O que faz

- **Pool:** seus campeões por rota, com o nível de domínio (Aprendendo, Confortável, Main).
- **Draft:** você monta os times e os bans, pelo mouse ou pelo teclado (`Ctrl+1` aliado, `Ctrl+2` inimigo, `Ctrl+B` ban, `Ctrl+L` limpa).
- **Rotas inimigas:** o app deduz a rota provável de cada inimigo, marca as incertas com "?" e destaca o seu oponente com **VS**. Você pode corrigir.
- **Sugestões:** até 3 campeões da sua pool, cada um com os motivos: equilíbrio de dano, iniciação, controle de grupo, ritmo de jogo e o que o time inimigo tem.

O PickDiff **sugere, não decide**: mostra várias opções com justificativa, conforme as políticas para desenvolvedores da Riot.

### Como o motor decide
Cada regra que muda a nota também aparece como justificativa, então não há caixa-preta. As regras ficam em [`PickSuggester`](src/main/java/io/github/matheusfreiresdev/pickdiff/analysis/PickSuggester.java), e os atributos de cada campeão (rotas, dano, CC, iniciação, escalamento) em [`champion-attributes.json`](src/main/resources/io/github/matheusfreiresdev/pickdiff/attributes/champion-attributes.json).

### Limites conhecidos
- O draft é montado à mão: ler o draft do cliente (LCU) depende de registro na Riot.
- Sem matchups nem estatísticas de partidas: exigem a Riot API com backend (pós-MVP).
- Os atributos dos 173 campeões são um rascunho do patch 16.24.

## Rodar a partir do código

Requisitos: JDK 25 com `JAVA_HOME` apontando para ele. O Maven vem junto (Maven Wrapper).

```powershell
.\mvnw.cmd javafx:run          # abre o app
.\mvnw.cmd test                # roda os testes
powershell -ExecutionPolicy Bypass -File scripts\empacotar.ps1   # gera target\PickDiff-windows.zip
```

## Tecnologias

Java 25 · JavaFX 25 · Maven · Jackson 3 · JUnit 6

## Arquitetura

Um módulo Java, com pacotes por funcionalidade:

| Pacote | Responsabilidade |
|---|---|
| `app` | Janela, navegação e posição salva |
| `champion` | Data Dragon: catálogo, cache offline, ícones, busca |
| `pool` | Pool do jogador e gravação em `%APPDATA%\PickDiff\pool.json` |
| `attributes` | Base curada de atributos dos campeões |
| `analysis` | Motor de sugestões e dedução de rotas (regras puras, sem JavaFX, testadas) |
| `draft`, `about`, `ui`, `storage` | Telas, componentes e utilitários |
## Documentação

| Documento | Conteúdo |
|---|---|
| [docs/roadmap.md](docs/roadmap.md) | Etapas e progresso |
| [docs/mvp.md](docs/mvp.md) | Requisitos, histórias de usuário e critérios de aceite |
| [docs/pesquisa-riot.md](docs/pesquisa-riot.md) | Documentação e políticas da Riot que afetam o projeto |
| [docs/identidade.md](docs/identidade.md) | Paleta, tipografia e diretrizes visuais |
| [docs/design/](docs/design/) | Fluxos, wireframes, mockups e validação do design |

## Fluxo de trabalho

- `main` é sempre estável. Cada etapa ou funcionalidade é desenvolvida numa branch própria (ex.: `etapa-03/estrutura-desktop`) e entra na `main` por pull request.
- Os commits seguem o [Conventional Commits](https://www.conventionalcommits.org/pt-br/):
  `feat:` funcionalidade · `fix:` correção · `docs:` documentação · `test:` testes · `refactor:` refatoração · `chore:` configuração e manutenção

## Licença

[MIT](LICENSE)

---

PickDiff isn't endorsed by Riot Games and doesn't reflect the views or opinions of Riot Games or anyone officially involved in producing or managing Riot Games properties. Riot Games, and all associated properties are trademarks or registered trademarks of Riot Games, Inc.
