# Identidade visual — PickDiff

> Etapa 01 · Tarefa 1.1
> Direção escolhida: **A · Violeta tático**
> Status: **aprovado**

## 1. Nome

- **PickDiff**: "pick" (a escolha do campeão) + "diff" (gíria de LoL para diferença de habilidade, como em "jungle diff").
- Uma busca na web (dez/2026) não encontrou nenhum produto com esse nome. ⚠️ Isso não substitui uma consulta formal de marca (INPI).
- O nome não usa nenhuma marca da Riot.

## 2. Tom

- Escuro, objetivo e "tático": a interface parece uma ferramenta de análise, não um pôster.
- Estética gamer **contida**: o destaque fica em poucos elementos, sem brilhos, degradês ou excesso de bordas.
- O texto é direto e explica o porquê ("+ adiciona iniciação"), nunca dá ordens ("pegue X").

## 3. O que evitar (política da Riot)

> Produtos não podem se parecer com jogos ou produtos da Riot no estilo (General Policies).

- ❌ Dourado + azul-petróleo, a combinação característica do cliente do LoL
- ❌ As fontes Beaufort e Spiegel, que são da Riot
- ❌ Moldura ornamentada, como a da tela de seleção do cliente
- ❌ Logos da Riot e do LoL
- ✅ As imagens de campeões do Data Dragon são permitidas

## 4. Paleta

Os nomes dos tokens viram variáveis CSS no JavaFX (os *looked-up colors*, definidos em `.root`), com o prefixo `-pd-`.

### Superfícies e texto

| Token | Hex | Uso |
|---|---|---|
| `-pd-bg` | `#0F1016` | Fundo da janela |
| `-pd-surface` | `#181A23` | Cards, painéis, sidebar |
| `-pd-surface-hover` | `#1F2230` | Hover em itens e linhas |
| `-pd-border` | `#262938` | Bordas **decorativas**: cards e divisores |
| `-pd-border-strong` | `#646A82` | Contorno de **controles**: campos, chips, botões secundários (≥ 3:1) |
| `-pd-text` | `#E6E8EF` | Texto principal |
| `-pd-text-muted` | `#8A8FA3` | Texto secundário, rótulos |

### Marca

| Token | Hex | Uso |
|---|---|---|
| `-pd-accent` | `#7C5CFF` | Destaque: item ativo da navegação, seleção, foco, bordas de destaque |
| `-pd-accent-strong` | `#6A4BEB` | **Fundo** de botões e selos com texto branco |
| `-pd-accent-text` | `#9B85FF` | **Texto** violeta: selos com contorno, links, marcações |

> Por que três violetas? O contraste depende do **par** de cores e do **uso**:
> - `#7C5CFF` passa como borda ou indicador (4,4:1, o mínimo para não-texto é 3:1), mas **falha como texto** (4,0–4,4:1, o mínimo é 4,5:1).
> - Texto branco sobre `#6A4BEB` tem 5,5:1 → fundos com texto.
> - `#9B85FF` sobre os fundos escuros tem 5,4–6,5:1 → texto violeta.
>
> Medido na tarefa 2.5 ([design/validacao.md](design/validacao.md)).

### Cores com significado (fixas, nunca usadas como decoração)

| Token | Hex | Significado |
|---|---|---|
| `-pd-positive` | `#3DDC97` | Ponto positivo ("+ adiciona CC") |
| `-pd-negative` | `#FF5C7A` | Ponto negativo ("− time só AD") |
| `-pd-warning` | `#FFB547` | Aviso, dado ausente, rota "incerta" |

### Cores de dados (gráficos)

| Token | Hex | Uso |
|---|---|---|
| `-pd-data-ad` | `#D4D7E0` | Parte de dano físico na barra AD/AP |
| `-pd-data-ap` | `#4FC3F7` | Parte de dano mágico na barra AD/AP |

> Adicionadas na tarefa 2.4. Elas não podem competir com o violeta (marca) nem com as cores de significado. Por isso foram escolhidos um cinza-claro e um azul-céu, longe do azul-petróleo do cliente da Riot. A barra sempre mostra o texto "AD 60 · AP 40" junto.

**Regra:** o significado nunca depende só da cor. Os pontos positivos sempre levam "+", os negativos "−" e os avisos um ícone. Assim a interface também funciona para quem tem daltonismo.

## 5. Tipografia

| Uso | Fonte | Pesos | Licença |
|---|---|---|---|
| Interface (texto, números, rótulos) | **Inter** | 400, 500, 600 | OFL |
| Títulos de tela e logotipo | **Chakra Petch** | 600 | OFL |

Escala (em px):

| Token | Tamanho | Uso |
|---|---|---|
| `title` | 24 | Título da tela (Chakra Petch) |
| `heading` | 18 | Título de seção |
| `body` | 14 | Texto padrão |
| `small` | 12 | Rótulos, justificativas |
| `tiny` | 11 | Metadados (nunca menor que isso) |

As fontes vão embutidas no app (arquivos `.ttf` nos recursos do projeto), para não depender das fontes instaladas no Windows.

## 6. Espaçamento e forma

- A **grade é de 4 px**: todos os espaçamentos são múltiplos de 4 (4, 8, 12, 16, 24, 32).
- **Raio dos cantos:** 6 px em botões e selos, 8 px em cards, 12 px em painéis grandes.
- **Bordas:** 1 px com `-pd-border`. Sem sombras: a profundidade vem da diferença entre `bg` e `surface`.

## 7. Ícones e logo

- **Ícones:** um pacote de ícones de traço (outline) de licença livre. A escolha da biblioteca fica para a Etapa 03, quando definirmos as dependências do JavaFX.
- **Logo:** no MVP, é o texto **PickDiff** em Chakra Petch 600, com o "Diff" em `-pd-accent`. Um símbolo gráfico fica para depois.

## 8. Aviso legal

O texto obrigatório da Riot (ver [pesquisa-riot.md §6](pesquisa-riot.md)) aparece na tela **Sobre**, em `small` e `-pd-text-muted`, legível e sem ficar escondido.
