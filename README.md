# PickDiff

Assistente de draft para League of Legends. É um aplicativo desktop para Windows que analisa a composição dos times e sugere opções da **sua** pool de campeões, sempre com a justificativa de cada sugestão.

> 🚧 **Em desenvolvimento.** O projeto está na fase de planejamento (Etapa 01 concluída). Ainda não há versão executável.

## O que o MVP vai fazer

- **Catálogo de campeões** com dados e imagens oficiais (Riot Data Dragon)
- **Pool de campeões**: seus campeões por rota e nível de domínio
- **Draft manual**: você monta o draft, e o app deduz a rota provável dos inimigos
- **Análise de composição**: dano físico/mágico, controle de grupo, iniciação e escalamento
- **Sugestões explicáveis**: até 3 opções da sua pool, cada uma com os motivos

O PickDiff **sugere, não decide**: mostra várias opções com justificativa, conforme as políticas para desenvolvedores da Riot.

## Tecnologias planejadas

Java (LTS) · JavaFX · Maven · JUnit 5

## Documentação

| Documento | Conteúdo |
|---|---|
| [docs/roadmap.md](docs/roadmap.md) | Etapas e progresso |
| [docs/mvp.md](docs/mvp.md) | Requisitos, histórias de usuário e critérios de aceite |
| [docs/pesquisa-riot.md](docs/pesquisa-riot.md) | Documentação e políticas da Riot que afetam o projeto |
| [docs/identidade.md](docs/identidade.md) | Paleta, tipografia e diretrizes visuais |

## Fluxo de trabalho

- `main` é sempre estável. Cada etapa ou funcionalidade é desenvolvida numa branch própria (ex.: `etapa-03/estrutura-desktop`) e entra na `main` por pull request.
- Os commits seguem o [Conventional Commits](https://www.conventionalcommits.org/pt-br/):
  `feat:` funcionalidade · `fix:` correção · `docs:` documentação · `test:` testes · `refactor:` refatoração · `chore:` configuração e manutenção

## Licença

[MIT](LICENSE)

---

PickDiff isn't endorsed by Riot Games and doesn't reflect the views or opinions of Riot Games or anyone officially involved in producing or managing Riot Games properties. Riot Games, and all associated properties are trademarks or registered trademarks of Riot Games, Inc.
