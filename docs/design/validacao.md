# Validação do design

> Etapa 02 · Tarefa 2.5
> Base: [mvp.md](../mvp.md) · [mockups.html](mockups.html)
> Status: **concluído: as 7 lacunas foram corrigidas (ver §4)**

Legenda: ✅ coberto no mockup · ⚙️ comportamento, sem elemento visual (validado nos testes das etapas de código) · 🟡 parcial · ❌ lacuna

## 1. Critérios de aceite × mockups

### H1 — Catálogo (seletor)
| Critério | Status | Onde |
|---|---|---|
| Busca versão e lista ao abrir | ⚙️ | Etapa 04 |
| Exibe ícone, nome e **classes** | 🟡 | Ícone e nome no quadro 4. Classes só no filtro e no quadro 5 → **L6** |
| Busca sem maiúsculas e sem acentos | ⚙️ | Quadro 4 (campo de busca) |
| Filtro por classe | ✅ | Quadro 4 |
| Cache por versão / offline | ✅ | Quadro 6 (data do cache) e quadro 7 (variação com cache) |
| Sem internet e sem cache: mensagem clara | ✅ | Quadro 7 |

### H2 — Pool
| Critério | Status | Onde |
|---|---|---|
| Adicionar a partir do catálogo | ✅ | Quadros 4 → 5 |
| Rota principal obrigatória | ✅ | Quadro 5 (asterisco) |
| Rota secundária opcional e diferente | ✅ | Quadro 5 ("Nenhuma" + igual à principal desabilitada) |
| Domínio em 3 níveis | ✅ | Quadro 5 |
| Sem duplicatas | ✅ | Quadro 4 ("Na pool" esmaecido) |
| Agrupada por rota | ✅ | Quadro 3 |
| Editar e remover | ✅ | Quadro 3 (linha da Vi). Confirmação via `Alert` padrão, sem desenho próprio |
| Persistência | ⚙️ | Etapa 05 |

### H3 — Atributos
| Critério | Status | Onde |
|---|---|---|
| Atributos e rotas por campeão, arquivo versionado | ⚙️ | Etapa 05b |
| Campeão sem atributos: **aviso na interface** | ❌ | Não desenhado → **L3** |
| Patch de revisão registrado | ✅ | Quadro 6 |

### H4 — Draft
| Critério | Status | Onde |
|---|---|---|
| Minha rota | ✅ | Quadro 1 |
| Até 4 aliados com rota | ✅ | Quadro 1 |
| Até 5 inimigos sem rota | ✅ | Quadro 1 |
| **Até 5 bans por time** | 🟡 | O quadro 1 mostra "6 de 10" sem separar por time → **L5** |
| Campeão não repete | 🟡 | No seletor sim. Na entrada rápida, o retorno não foi desenhado → **L7** |
| Draft incompleto | ✅ | Quadro 1 |
| Limpar | ✅ | Quadros 1 e 2 |
| Recalcula a cada mudança | ⚙️ | Etapa 08/09 |
| Sem nomes de jogadores | ✅ | Nenhum campo pede nome |
| Entrada só pelo teclado | ✅ | Quadro 1 ("malp\|" → "Enter → Malphite") |

### H4b — Rotas inimigas
| Critério | Status | Onde |
|---|---|---|
| Pesos, força bruta, testes | ⚙️ | Etapa 08 |
| Rota incerta | ✅ | Quadro 1 (Morgana) |
| Correção fixa | ✅ | Quadro 1 (Azir com cadeado). Menu de correção = `MenuButton` padrão |
| Inimigo sem rotas → incerta | ✅ | Mesmo visual da Morgana |
| Oponente provável destacado | ✅ | Quadro 1 (Nocturne, VS) |

### H5 — Composição
| Critério | Status | Onde |
|---|---|---|
| Dano, CC, iniciação, escalamento por time | ✅ | Quadro 1 |
| Alertas em linguagem simples | ✅ | Quadro 1 |
| Regra que gerou o alerta | ✅ | Quadro 1 ("· iniciação < 2") |

### H6 — Sugestões
| Critério | Status | Onde |
|---|---|---|
| Só pool, minha rota, disponíveis | ⚙️ | Etapa 08 |
| Até 3 opções, sem ordem imperativa | ✅ | Quadro 1 |
| Justificativas ligadas às regras | ✅ | Quadro 1 |
| **Nenhum campeão serve: mensagem** | ❌ | Não desenhado → **L4** |
| Sem rolar em 480×720 | ✅ | Medido: sobram ~50 px |

### H7 e RNFs
| Critério | Status | Onde |
|---|---|---|
| H7 aviso legal | ✅ | Quadro 6 |
| RNF2 interface em pt_BR | ✅ | O aviso legal fica em inglês, que é o texto oficial exigido pela Riot |
| RNF7 tema escuro | ✅ | Todos |
| RNF8 janela 480×720 | ✅ | Medido: nenhum quadro corta conteúdo |
| RNF9 sempre no topo | ✅ | Pino na barra lateral |
| Acessibilidade (contraste) | ❌ | Duas falhas → **L1, L2** |

## 2. Contraste (WCAG 2.1)

Medido com a fórmula de luminância relativa da WCAG. Mínimos: **4,5:1** para texto normal e **3:1** para bordas de controles e ícones (critério 1.4.11).

| Frente | Fundo | Contraste | Resultado |
|---|---|---|---|
| `text` #E6E8EF | `bg` / `surface` | 15,5 / 14,2 | ✅ |
| `text-muted` #8A8FA3 | `bg` / `surface` / `surface-hover` | 5,9 / 5,4 / 4,9 | ✅ |
| `positive` #3DDC97 | `bg` | 10,7 | ✅ |
| `negative` #FF5C7A | `bg` | 6,4 | ✅ |
| `warning` #FFB547 | `surface` | 9,9 | ✅ |
| branco | `accent-strong` #6A4BEB | 5,5 | ✅ |
| **`accent` #7C5CFF como texto** | `bg` / `surface` | **4,4 / 4,0** | ❌ **L1** |
| `accent` como borda/indicador | `bg` | 4,4 | ✅ (≥ 3:1) |
| **`border` #262938 em campos e chips** | `bg` | **1,3** | ❌ **L2** |

## 3. Lacunas e correções propostas

| # | Lacuna | Correção proposta |
|---|---|---|
| **L1** | O violeta usado como **texto** (selo "Confortável", "VS", chip da minha rota, links) fica em 4,0–4,4:1 | Novo token **`-pd-accent-text` #9B85FF** (6,5 / 5,9 / 5,4:1) só para texto violeta. `-pd-accent` continua para bordas e indicadores |
| **L2** | Borda de **controles** (campos, chips, botões secundários) em 1,3:1: o campo de busca quase some | Novo token **`-pd-border-strong` #646A82** (3,6 / 3,2:1) para controles interativos. `-pd-border` continua para divisores e cards, que são decorativos |
| **L3** | Aviso de campeão sem atributos não desenhado | No quadro 1, card de composição: linha âmbar "! Sem dados de Malphite · ignorado na análise". No slot, um pequeno "!" âmbar ao lado do nome |
| **L4** | Estado "nenhum campeão da pool serve" não desenhado | Novo quadro: card de sugestões com "Nenhum campeão da sua pool para Caçador está disponível" + o motivo (banidos/escolhidos) |
| **L5** | Critério "até 5 bans por time" sem separação na tela | **Simplificar o critério para "até 10 bans"**. O time que baniu não muda nada na análise (o banido fica indisponível para os dois times), e separar por time custa espaço e um campo a mais |
| **L6** | Classes não aparecem nos ícones do seletor | Tooltip no ícone com as classes ("Tanque · Lutador"). As classes já aparecem no filtro e no formulário. Escrever as classes embaixo de cada ícone poluiria a grade |
| **L7** | Retorno da entrada rápida para campeão repetido ou banido | Variação da dica do campo: "Morgana já está no draft" em âmbar, e o Enter não faz nada |

## 4. Resultado das correções

| # | Aplicado em | Verificação |
|---|---|---|
| L1 | Token `-pd-accent-text` na identidade. Selo "Confortável", "VS", chip da minha rota, links e logo da barra lateral nos mockups | Script no navegador: nenhum texto pequeno usa `#7C5CFF`. Sobra só o "Diff" do logo na tela Sobre, com 28 px: texto grande exige 3:1, e ele tem 4,4:1 ✅ |
| L2 | Token `-pd-border-strong`. Campos, chips, botões secundários, segmentado e rotas | Script: 0 controles com a borda fraca ✅ |
| L3 | Quadro 1: "!" no slot da Xayah + linha "Sem dados de Xayah · ignorada na análise" | Visual ✅ |
| L4 | Quadro 8 (novo): estado sem sugestões, com o motivo | Visual ✅ |
| L5 | `mvp.md` H4: "até 10 bans, sem separar por time" | — |
| L6 | Quadro 4: tooltip "Lutador" no ícone em foco | Visual ✅ |
| L7 | Quadro 8: dica "! Morgana já está no draft". `fluxos.md` atualizado | Visual ✅ |

Depois das correções, os **8 quadros** foram medidos de novo: nenhum corta conteúdo em 480×720.

Itens sem desenho próprio, de propósito: o menu de correção de rota (`MenuButton`) e a confirmação de remoção (`Alert`) usam controles padrão do JavaFX, estilizados pelo tema.
