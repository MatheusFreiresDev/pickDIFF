# Requisitos do MVP — PickDiff

> Etapa 01 · Tarefa 1.2
> Base: visão geral do projeto + [pesquisa-riot.md](pesquisa-riot.md)
> Status: **rascunho para aprovação**

## 1. Objetivo do MVP

Ajudar o jogador a decidir o pick durante o draft. Ele monta o draft na interface do PickDiff, e o app:

1. mostra o perfil da composição dos dois times;
2. sugere **várias opções** da pool do próprio jogador, cada uma com justificativa.

Tudo funciona **offline depois do primeiro carregamento** e sem nenhuma chave de API.

## 2. Escopo

### Dentro do MVP
- Catálogo de campeões (Data Dragon, pt_BR)
- Pool de campeões do jogador (local)
- Base de atributos curada (dano, CC, iniciação, escalamento)
- Draft montado manualmente
- Análise de composição + sugestões da pool
- Aviso legal da Riot

### Fora do MVP (com o motivo)

| Item | Motivo |
|---|---|
| Riot API, histórico, win rate e KDA | Exige backend para proteger a chave (pesquisa §5) |
| Backend Spring Boot / PostgreSQL | Sem Riot API, não há nada que exija servidor |
| LCU (detecção automática do draft) | Não é suportada oficialmente (pesquisa §3). Vira a Etapa 06, opcional. |
| Matchups | Não existe fonte oficial pronta (pesquisa §7) |
| Nota única ponderada (pesos 30/25/…) | Ainda não há dados para calibrar os pesos |
| Live Client Data / overlay | Só cobre o momento da partida, não o draft |
| IA generativa | Não é necessária para validar o motor |
| Contas / login | O app é local e de um único usuário |

## 3. Histórias de usuário e critérios de aceite

### H1 — Catálogo de campeões
> No MVP, o catálogo é um **componente seletor**, usado na Pool e no Draft, e não uma tela própria. O dashboard ficou fora do MVP.

**Como** jogador, **quero** ver todos os campeões com ícone e nome **para** encontrá-los rapidamente.

- [ ] Ao abrir o app, ele busca a versão usada no servidor brasileiro (`realms/br.json`) e a lista de campeões em pt_BR. *(Decidido na 4.1: o `versions.json` pode listar um patch que ainda não chegou ao BR.)*
- [ ] Exibe ícone, nome e classes (`tags`) de cada campeão.
- [ ] Permite buscar por nome, sem diferenciar maiúsculas e minúsculas nem acentos ("kaisa" encontra "Kai'Sa").
- [ ] Permite filtrar por classe.
- [ ] Os dados e as imagens ficam em cache local por versão. Sem internet, o app usa o último cache.
- [ ] Sem internet e sem cache, mostra uma mensagem clara em vez de travar.

### H2 — Montar a pool
**Como** jogador, **quero** cadastrar meus campeões com rota e nível de domínio **para** que as sugestões usem só o que eu sei jogar.

- [ ] Adiciono um campeão do catálogo à pool.
- [ ] Defino a **rota principal** (Topo, Caçador, Meio, Atirador, Suporte, os mesmos nomes do cliente), que é obrigatória.
- [ ] Defino uma **rota secundária**, que é opcional e diferente da principal.
- [ ] Defino o **nível de domínio**: 1 = Aprendendo, 2 = Confortável, 3 = Main.
- [ ] O mesmo campeão não pode entrar duas vezes na pool.
- [ ] Vejo a pool agrupada por rota.
- [ ] Edito e removo campeões da pool.
- [ ] A pool continua salva ao fechar e reabrir o app.

### H3 — Atributos de composição
**Como** sistema, **preciso** de atributos de cada campeão que o Data Dragon não fornece **para** analisar composições.

- [ ] Cada campeão tem: perfil de dano (AD, AP ou misto), nível de CC (0 a 3), nível de iniciação (0 a 3) e escalamento (início, meio ou fim de jogo).
- [ ] Cada campeão tem as **rotas em que costuma ser jogado**: uma principal e zero ou mais alternativas. É a base da dedução de rotas inimigas (H4b).
- [ ] Os dados ficam num arquivo versionado no repositório, legível e editável.
- [ ] Um campeão sem atributos cadastrados **não quebra** a análise: ele é ignorado nos critérios e a interface mostra um aviso.
- [ ] O arquivo registra para qual patch os atributos foram revisados.

### H4 — Montar o draft
**Como** jogador, **quero** montar o draft na tela **para** analisar a situação atual.

- [ ] Escolho a minha rota.
- [ ] Preencho até 4 aliados, cada um com a sua rota (o cliente mostra a rota dos aliados).
- [ ] Preencho até 5 inimigos **sem informar a rota** (o cliente mostra só "Inimigo 1 a 5"). A rota é deduzida (H4b).
- [ ] Marco até 10 bans, sem separar por time (o banido fica indisponível para os dois lados, então o time não muda a análise). Os campeões banidos ficam indisponíveis.
- [ ] Um campeão não pode aparecer em dois lugares ao mesmo tempo.
- [ ] O draft incompleto é o caso normal (os picks são alternados), e a análise funciona com qualquer quantidade de campeões.
- [ ] Posso limpar o draft e começar de novo.
- [ ] A análise se atualiza **a cada mudança**, sem botão de "analisar".
- [ ] O app não pede nem guarda nomes de jogadores.
- [ ] Adiciono um campeão **só pelo teclado**: foco o campo do time, digito o começo do nome e aperto Enter. Ele vai para o próximo slot vazio. Atalhos em [design/fluxos.md](design/fluxos.md).

### H4b — Deduzir rotas inimigas
**Como** jogador, **quero** que o app deduza a rota de cada inimigo **para** saber quem provavelmente vai ser meu oponente de rota.

- [ ] Cada rota do campeão tem um peso: principal = 3, alternativa = 1, não joga ali = 0.
- [ ] O app testa todas as formas de distribuir os inimigos escolhidos entre as 5 rotas (no máximo 5! = 120) e escolhe a de maior soma.
- [ ] Se a segunda melhor distribuição empatar ou ficar perto da melhor, as rotas em disputa aparecem como **"incertas"**.
- [ ] O jogador pode corrigir a rota de um inimigo. A correção fica **fixa**, e só o resto é redistribuído.
- [ ] Um inimigo sem rotas na base curada recebe a rota que sobrar e aparece como "incerta".
- [ ] A tela destaca o **provável oponente da minha rota**.
- [ ] No MVP, a rota deduzida **não altera** as sugestões (sem matchups). Ela serve para exibição e para preparar os matchups do pós-MVP.
- [ ] Testes unitários cobrem, no mínimo:
  - 4 inimigos com rotas principais diferentes recebem essas 4 rotas;
  - uma rota corrigida pelo jogador nunca é alterada;
  - dois inimigos com a mesma rota principal geram uma rota "incerta" ou vão para a alternativa;
  - um draft sem inimigos não gera erro.

### H5 — Analisar a composição
**Como** jogador, **quero** entender os pontos fortes e fracos de cada time **para** saber o que falta no meu.

- [ ] Mostra, para cada time: a distribuição de dano (AD/AP), o CC total, a iniciação total e a curva de escalamento.
- [ ] Mostra os alertas em linguagem simples, por exemplo: "Seu time tem quase só dano físico" ou "Falta iniciação".
- [ ] Cada alerta indica **qual regra** o gerou. A análise é explicável.

### H6 — Sugerir picks
**Como** jogador, **quero** ver opções da minha pool para a minha rota **para** decidir melhor.

- [ ] Sugere só campeões da **minha pool**, na **minha rota** (principal ou secundária), que **não** estejam banidos nem escolhidos.
- [ ] Mostra **várias opções** (até 3), nunca uma única ordem do tipo "pegue X".
- [ ] Cada opção tem justificativas ligadas às regras, por exemplo: "+ Equilibra o dano (AD 50 · AP 50)" e "+ Melhor iniciação do time (3/3)". O domínio aparece no card (pontos + nome do nível).
- [ ] O **time inimigo** também pesa, com peso menor: controle contra iniciação forte, pressão cedo contra time que escala e avisos sobre o dano e o controle inimigos. *(Mudança aprovada pelo usuário em 12/2026; a versão original deixava o inimigo fora das sugestões.)*
- [ ] Se nenhum campeão da pool servir, mostra isso claramente.
- [ ] As regras de pontuação têm testes unitários.
- [ ] As sugestões ficam visíveis **sem rolar a tela** na janela de 480×720.

### H7 — Aviso legal
- [ ] O texto obrigatório da Riot aparece numa tela "Sobre", acessível pela navegação.

## 4. Requisitos não funcionais

| # | Requisito |
|---|---|
| RNF1 | Windows 10/11, com uma janela própria (sem overlay) |
| RNF2 | Interface em português (pt_BR) |
| RNF3 | Análise recalculada em menos de 100 ms depois de cada mudança no draft |
| RNF4 | O app abre e funciona com cache, sem internet |
| RNF5 | Os dados do usuário ficam só na máquina dele |
| RNF6 | As regras de negócio (pool, análise e sugestão) ficam separadas da interface e têm testes |
| RNF7 | Tema escuro |
| RNF8 | Janela compacta: de 480×720 até tela cheia. O app lembra a posição e o tamanho |
| RNF9 | Opção "sempre no topo", ligada por padrão (o app fica sobreposto ao cliente) |

## 5. Regras de conformidade (vindas da pesquisa)

- Sugerir, nunca ditar: várias opções com justificativa.
- Usar só informação que o jogador já vê no draft.
- Nunca tentar identificar jogadores ocultos. O app não usa nomes de jogadores.
- A dedução de rotas usa só os campeões visíveis no draft.
- Mostrar o aviso legal.
- Registrar o produto no Developer Portal antes de publicar.

## 6. Decisões tomadas nesta tarefa

| Decisão | Alternativa descartada | Motivo |
|---|---|---|
| Draft montado manualmente | Leitura automática via LCU | Testável, sem depender de API não suportada |
| Domínio em 3 níveis | Escala de 1 a 5 ou de 1 a 10 | Três níveis são fáceis de decidir sem dados de partidas |
| Atributos curados em 0–3 | Valores contínuos | Mais simples de preencher e revisar a cada patch |
| Até 3 sugestões | Lista completa ordenada | Atende ao "múltiplas opções" sem virar ranking absoluto |
| Persistência local | PostgreSQL | O app tem um único usuário e roda offline |
| Rota inimiga deduzida, com correção manual | O jogador informa a rota de cada inimigo | O cliente não mostra a rota inimiga, e deduzir economiza cliques |
| Força bruta (120 combinações) na dedução | Algoritmo de atribuição (ex.: húngaro) | Com 120 casos, a força bruta é instantânea, mais simples de entender e de testar |
| Rotas curadas manualmente | Frequências reais da Riot API | No MVP não há backend. A troca fica para o pós-MVP. |
| Nomes de rota iguais aos do cliente | Top/Jungle/Mid/ADC | O jogador reconhece os mesmos termos da tela do jogo |

## 7. Mudanças durante o desenvolvimento

| Mudança | Antes | Motivo |
|---|---|---|
| O time inimigo influencia as sugestões (H6) | Só o próprio time e o domínio | Pedido do usuário: as sugestões explicavam pouco o contexto do draft |
| Base de atributos com os 173 campeões, como rascunho | Cobertura parcial no lançamento | Pedido do usuário; os valores ainda precisam de revisão por patch |
| Atalhos abrem o seletor de campeões | Um campo de texto em cada time (mockup) | Reaproveita a busca já testada; o fluxo pelo teclado é o mesmo |
| Até 3 justificativas visíveis por sugestão, todas na dica | Todas visíveis | Os 3 cards precisam caber lado a lado na janela de 480×720 |
| Sugestões consideram o time inimigo, mas sem sustentação, mobilidade ou alcance | — | A base não tem esses atributos; o motor só usa dados que existem |
| Histórico de partidas pela Riot API direto no app (parte da Etapa 07) | Só com backend, depois do MVP | Pedido do usuário. Usa a chave pessoal na variável `PICKDIFF_RIOT_KEY`, nunca no código nem no pacote; só account-v1 e match-v5 |
| Taxa de vitória e matchups do próprio jogador pesam nas sugestões | Matchups fora do MVP | Dados das partidas ranqueadas do jogador, com mínimo de partidas (3 por campeão, 2 por matchup). Matchup geral de todos os jogadores continua fora: exige backend e chave de produção |
| Draft ao vivo lido do cliente (LCU), só leitura | Fora do MVP até resposta da Riot | Pedido do usuário. Só `GET /lol-champ-select/v1/session`, conferido no `/help` do cliente; não lê nomes nem PUUID de outros jogadores; só ativo com `-Dpickdiff.liveDraft=true` (rodando pelo código), fora do zip |
