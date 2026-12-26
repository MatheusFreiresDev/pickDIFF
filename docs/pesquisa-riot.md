# Pesquisa — Documentação e políticas da Riot

> Etapa 01 · Tarefa 1.3
> Data da pesquisa: 2026-11-27
> Status de cada item: ✅ confirmado na fonte · ⚠️ pendente / interpretação · ❌ não encontrado

Fontes lidas:

- [General Policies](https://developer.riotgames.com/policies/general), última atualização em 29/05/2025
- [League of Legends Docs](https://developer.riotgames.com/docs/lol), inclui as seções *Game Integrity* e *Game Policy*
- [Developer Portal — Getting Started](https://developer.riotgames.com/docs/portal)
- Leitura direta do `champion.json` do Data Dragon (versão 16.23.1)

---

## 1. Data Dragon

| Item | Conclusão | Status |
|---|---|---|
| Versões | `https://ddragon.leagueoflegends.com/api/versions.json`. A primeira posição é a mais recente. A Riot recomenda usar sempre a build mais recente de um patch. | ✅ |
| Lista de campeões | `https://ddragon.leagueoflegends.com/cdn/{versao}/data/{locale}/champion.json` | ✅ |
| Campeão individual | `.../cdn/{versao}/data/{locale}/champion/{id}.json`, com habilidades, skins e lore | ✅ |
| Idioma pt_BR | Suportado (listado em `cdn/languages.json`) | ✅ |
| Ícone (quadrado) | `.../cdn/{versao}/img/champion/{id}.png` | ✅ |
| Splash | `.../cdn/img/champion/splash/{id}_{num}.jpg` (sem versão no caminho) | ✅ |
| Atualização | Manual: pode atrasar em relação ao patch. A versão do Data Dragon pode não bater com a versão do cliente da região. | ✅ |
| Cache | A documentação não fala de cache. Decisão nossa: guardar em cache local por versão. | ⚠️ |
| Uso das imagens | A política geral autoriza usar os assets do Data Dragon no desenvolvimento e no marketing. | ✅ |

**Campos do `champion.json`** (verificado no arquivo real, 173 campeões):
`id, key, name, title, blurb, info, image, tags, partype, stats`

- `tags`: classes, como `Fighter`, `Mage`, `Tank`, `Assassin`, `Marksman`, `Support`
- `info`: notas de 0 a 10 para `attack`, `defense`, `magic` e `difficulty`
- `stats`: atributos base (vida, armadura, alcance etc.)

### ⚠️ O que o Data Dragon NÃO fornece (impacta o projeto)

- **Rota/posição do campeão.** Não existe campo de lane. A rota da pool vai ser escolhida pelo usuário.
- **Tipo de dano real** (físico, mágico ou misto). `info.attack` e `info.magic` são só aproximações genéricas.
- **Controle de grupo, iniciação e escalamento.** Não existem.
- **Matchups e win rates.** Não existem.

➡️ Isso confirma que precisamos da etapa nova, **05b — Base de atributos curada**.

> Nota técnica: o JSON vem em UTF-8 (ex.: "Poço de Sangue"). No Java, a leitura precisa usar UTF-8 explicitamente.

---

## 2. Regras para ferramentas de draft (Game Integrity / Game Policy)

A documentação **não tem uma regra específica sobre seleção de campeões**. As regras gerais que se aplicam:

| Regra | Impacto no PickDiff | Status |
|---|---|---|
| Os produtos devem **aumentar, e não reduzir**, a diversidade de decisões (builds, composições, campeões). | O motor não pode convergir sempre para os mesmos picks. | ✅ |
| Os produtos não devem **remover decisões**, mas podem destacar decisões importantes e **oferecer várias opções**. | Mostrar **várias opções com justificativa**, nunca "escolha X". | ✅ |
| "Apps that dictate player decisions" aparece como caso de uso **não aprovado**. | Mesma conclusão: sugerir, não ditar. | ✅ |
| Não usar informação **ausente do cliente** que dê vantagem competitiva. | Usar só o que o jogador já vê no draft. | ✅ |
| Não identificar nem analisar jogadores **deliberadamente ocultos** pelo jogo. | Nunca tentar descobrir quem são os jogadores anônimos do draft. | ✅ |
| Não criar alternativas ao ranking oficial (calculadoras de MMR/ELO). | Fora do escopo. Não fazer. | ✅ |
| Não mostrar win rate de Augments ou itens do Arena. | Fora do escopo. | ✅ |

**Interpretação ⚠️:** uma análise de draft que mostra **pontos fortes e fracos da composição** e **várias opções de pick com justificativa**, baseada na pool do próprio jogador e em dados estáticos, parece compatível com as regras. Uma recomendação única e imperativa ("pegue X") parece incompatível. Só a Riot pode confirmar isso, no registro do produto.

---

## 3. LCU (League Client API)

| Item | Conclusão | Status |
|---|---|---|
| Suporte | **Não é oficialmente suportada** para terceiros. Sem garantias de documentação, disponibilidade ou aviso de mudanças. | ✅ |
| Exigência | Registrar a aplicação no Developer Portal (ou anotar numa já existente) **informando quais endpoints usa e como**. | ✅ |
| Endpoints | A documentação oficial **não lista** endpoints da LCU. Qualquer endpoint teria fonte não oficial. | ⚠️ |
| Política geral | "Products should use supported services for data ingestion". A LCU não é um serviço suportado. | ✅ |

➡️ Isso confirma a decisão de deixar a LCU depois do motor, como preenchimento automático opcional do draft.

### 3.1 Revisão de dezembro de 2026: draft ao vivo pela LCU

Pedido do usuário: o PickDiff atualizar sozinho durante a seleção de campeões.
Fontes lidas em 2026-12-26 (as páginas de política em support-developer.riotgames.com
recusaram leitura automática e precisam ser lidas no navegador):

| Fonte | O que diz | Data |
|---|---|---|
| [docs/lol, seção League Client API](https://developer.riotgames.com/docs/lol) | Não é suportada para terceiros; pede criar uma aplicação ou deixar nota na existente, dizendo **quais endpoints e como**; ajuda no Discord de desenvolvedores | sem data (rodapé © 2021) |
| [Changes to the LCU API Policy](https://www.riotgames.com/en/DevRel/changes-to-the-lcu-api-policy) | **Avisar a Riot antes de lançar ou atualizar** um app de LCU; **só endpoints de uma lista aprovada**; LCU proibida para jogadores da Coreia "por enquanto" | 24/01/2019 |
| [DevRel update, dezembro de 2026](https://developer.riotgames.com/devrel-update-december-2026.html) | As páginas de política estão sendo **revisadas** com o jurídico e os times dos jogos; mudanças nos endpoints das chaves de desenvolvimento e pessoais | dez/2026 |
| [docs/lol, Developer API Policy](https://developer.riotgames.com/docs/lol) | Ver a tabela abaixo | sem data |

**Regras da política que tocam a seleção de campeões** (nenhuma cita a seleção de campeões pelo nome):

| Regra (resumo) | Impacto no PickDiff com draft ao vivo |
|---|---|
| Não usar informação que não esteja no cliente do jogo | ✅ Ler picks e bans que o próprio cliente mostra ao jogador é informação presente no cliente |
| Não identificar nem analisar jogadores escondidos pelo jogo | ⚠️ **Proibido** mostrar nomes ou histórico dos outros jogadores da seleção (em ranqueada eles são anônimos). O PickDiff não faz isso e não vai fazer |
| Não remover decisões; pode destacar decisões e dar **várias opções** | ✅ Já é o formato das sugestões (até 3 opções com o porquê) |
| "Apps that dictate player decisions" não são aprovados | ✅ Nunca escolher, banir ou travar campeão pelo jogador; só mostrar |
| Não fornecer informação da partida que o jogador não saberia | ✅ A rota deduzida dos inimigos vem só dos campeões que o cliente já mostra |
| Não criar alternativa ao ranqueamento (MMR, ELO) | ✅ Não se aplica |
| Overlays com dados estáticos anteriores ao jogo são aprovados | ✅ O PickDiff é uma janela própria, nem overlay é |

**Conclusões**

1. Tecnicamente possível, mas **não suportado**: sem documentação dos endpoints, sem garantia de que continuem funcionando. Pela regra do projeto, nenhum endpoint da LCU será usado a partir de fonte não oficial sem antes ser declarado à Riot.
2. A exigência mais recente que achei de **lista aprovada de endpoints e aviso antes do lançamento** é de 2019, e não achei página que a revogue. Até prova em contrário, vale.
3. A Riot está revisando as políticas agora (dez/2026): qualquer conclusão pode mudar em breve.
4. O conteúdo do PickDiff durante a seleção já respeita as regras acima. O ponto aberto é só o **uso da LCU** como fonte.
5. Só leitura: o app nunca enviaria comandos ao cliente (escolher, banir, trocar).

**Próximo passo (externo):** depois da aprovação do registro, perguntar à Riot pelo
suporte de desenvolvedores ou pelo Discord: (a) se o PickDiff pode ler a seleção de
campeões pela LCU, (b) quais endpoints são permitidos para isso, (c) se a lista
aprovada de 2019 ainda vale. A Etapa 06 começa só com a resposta.

## 4. Live Client Data API

- É local, `https://127.0.0.1:2999`, com certificado autoassinado (a Riot fornece o certificado raiz). ✅
- Fornece dados **durante a partida** (jogador ativo, lista de jogadores, itens, eventos). Não cobre o draft. ✅
- **Fora do escopo do MVP.**

---

## 5. Chaves da Riot API (para o pós-MVP)

| Tipo | Validade | Limites | Uso | Status |
|---|---|---|---|---|
| Development | Desativa a cada **24h** | Não informado | Só protótipo | ✅ |
| Personal | Não informada | 20 req/1s · 100 req/2min por região | Projetos pessoais. **Proibido em produto público**, inclusive alpha/beta aberto. | ✅ |
| Production | Não informada | 500 req/10s · 30.000 req/10min por região | Produto público. Exige protótipo funcional e aprovação da Riot. | ✅ |

- "Do not include your API key in your code, especially if you plan on distributing a binary." ✅
  ➡️ Isso confirma que **a Riot API exige backend**, e por isso ela fica fora do MVP.

---

## 6. Marca, nome e aviso legal

| Item | Conclusão | Status |
|---|---|---|
| Nome do produto | A política não proíbe nomes específicos, mas o produto não pode se parecer com jogos ou produtos da Riot. Logos e marcas da Riot só podem ser usados quando inevitáveis. | ✅ |
| "PickDiff" | Não usa marca da Riot. Parece seguro. | ⚠️ falta checar colisão com outros produtos |
| Aviso legal | **Obrigatório**, em local facilmente visível. Texto abaixo. | ✅ |
| Monetização | Só com o produto registrado e aprovado. Exige uma versão gratuita. Proíbe apostas, cripto e blockchain. | ✅ (não planejamos monetizar) |
| Registro | "If your product serves players, you must register it", **mesmo sem usar APIs oficiais**. | ✅ |

Texto obrigatório (adaptado com o nome do produto):

> PickDiff isn't endorsed by Riot Games and doesn't reflect the views or opinions of Riot Games or anyone officially involved in producing or managing Riot Games properties. Riot Games, and all associated properties are trademarks or registered trademarks of Riot Games, Inc.

---

## 7. Consequências para o planejamento

1. **Data Dragon** é a única integração externa do MVP. É oficial, gratuita e não precisa de chave.
2. **Rota da pool:** quem escolhe é o usuário. Não existe dado oficial de rota.
3. **Base curada (05b):** dano, CC, iniciação e escalamento vão ser mantidos por nós. Isso precisa de um processo de manutenção a cada patch.
4. **Matchups:** sem fonte oficial pronta. No MVP, a análise vai se apoiar em **composição e pool**. Matchup fica como critério futuro (dados próprios via Riot API, já no backend).
5. **Formato da análise:** várias opções com justificativa, sem recomendação imperativa.
6. **Aviso legal:** precisa aparecer na interface (por exemplo, na tela "Sobre" ou no rodapé).
7. **Registro no Developer Portal:** fazer antes da publicação. A LCU exige declarar os endpoints usados.

## 8. Pendências que dependem de validação externa

- [ ] Confirmar com a Riot (registro do produto) que o formato "várias opções com justificativa" no draft é aceito.
- [ ] Checar colisão do nome "PickDiff" com outros produtos (feito na tarefa 1.1).
- [ ] Antes da Etapa 06: decidir se vale usar a LCU, sabendo que ela não é suportada.
- [ ] Ler no navegador as páginas General Policies e League of Legends do support-developer.riotgames.com (recusaram leitura automática).
- [ ] Perguntar à Riot sobre a LCU na seleção de campeões (seção 3.1): permissão, endpoints aprovados e se a lista de 2019 ainda vale.
