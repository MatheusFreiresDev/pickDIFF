# Componentes e controles JavaFX

> Etapa 02 · Tarefa 2.3
> Base: [wireframes.html](wireframes.html) · [identidade.md](../identidade.md)
> Status: **aprovado**

Este documento liga cada peça dos wireframes ao controle JavaFX que vai implementá-la. O objetivo é chegar na Etapa 03 sabendo **o que** construir e **com o quê**, e não descobrir no meio do código que o desenho é difícil de fazer.

## 1. Regra para criar um componente próprio

> Uma classe de componente própria (ex.: `ChampionIcon extends StackPane`) só existe se a peça aparece em **duas ou mais telas** ou tem **comportamento próprio** (estados, carregamento). O resto é montado direto no código da tela, com controles padrão e classes CSS.

Assim seguimos a regra do projeto de não criar abstrações sem justificativa. Pela regra, só **2** componentes viram classe:

| Componente | Usado em | Por que vira classe |
|---|---|---|
| `ChampionIcon` | Draft, Pool, Seletor, Formulário, Sugestões | Aparece em 5 lugares, carrega imagem em segundo plano e tem estados |
| `LaneChip` | Draft (aliados, inimigos, minha rota), Pool, Formulário | Aparece em 3 telas e tem o estado "incerta"/"fixa" |

O seletor de campeões é usado em duas telas, mas é um **painel**, não um componente pequeno. Ele vira uma classe de tela (`ChampionPickerPane`) e é tratado na seção 4.

## 2. Conceitos de JavaFX usados neste documento

- **Layout panes:** `HBox` (linha), `VBox` (coluna), `StackPane` (camadas, uma sobre a outra), `FlowPane`/`TilePane` (grade que quebra linha), `BorderPane` (topo, laterais, centro).
- **Classe CSS:** `node.getStyleClass().add("champion-icon")`, depois estilizado no `.css` como `.champion-icon { ... }`.
- **Pseudo-classe:** um estado visual ligado e desligado pelo código, como o `:hover`. É criado com `PseudoClass.getPseudoClass("banned")` e ativado com `node.pseudoClassStateChanged(BANNED, true)`. No CSS fica `.champion-icon:banned { -fx-opacity: 0.35; }`. **É o jeito idiomático de fazer estados no JavaFX:** a lógica diz *qual* é o estado, e o CSS diz *como* ele aparece.
- **Looked-up colors:** os tokens da identidade (`-pd-accent`…), definidos em `.root`.

## 3. Componentes

### 3.1 `ChampionIcon` (classe própria)

| | |
|---|---|
| **Base** | `StackPane` com um `Label` (iniciais, embaixo) e um `ImageView` (por cima) |
| **Tamanhos** | 24 (slots), 32 (sugestões), 48 (seletor, formulário) |
| **Estados** (pseudo-classes) | `:banned`, `:picked`, `:in-pool`, `:disabled` → esmaecido |
| **Cantos** | `Rectangle` como `clip` do `ImageView`, com `arcWidth`/`arcHeight` |
| **Carregamento** | `new Image(url, w, h, true, true, true)`. O último `true` é o *backgroundLoading*: a imagem baixa sem travar a interface |
| **Falha** | Se `image.isError()`, o `ImageView` fica vazio e as **iniciais** aparecem (estado do wireframe 4) |

Pontos de aprendizado:
- **Nunca carregar imagens na thread da interface.** O JavaFX tem uma única thread que desenha a tela (*JavaFX Application Thread*). Se ela espera um download, a janela congela. O *backgroundLoading* resolve isso para imagens.
- O tamanho pedido no construtor faz o JavaFX **redimensionar uma vez**, em vez de guardar a imagem grande na memória. Com 173 campeões, isso importa.

### 3.2 `LaneChip` (classe própria)

| | |
|---|---|
| **Base** | `Label` (só leitura) ou `ToggleButton` (selecionável), com a classe `.lane-chip` |
| **Estados** | `:selected` (já existe no `ToggleButton`), `:uncertain` (borda tracejada + "?"), `:locked` (ícone de cadeado) |
| **No inimigo** | Vira `MenuButton` com 5 `MenuItem`. Escolher uma rota **fixa** o chip (`:locked`) |

### 3.3 Seleção de rota única (minha rota, rota principal)

| | |
|---|---|
| **Base** | 5 `ToggleButton` num `HBox`, ligados a um `ToggleGroup` |
| **Cuidado** | ⚠️ No `ToggleGroup`, clicar no botão já selecionado **desmarca** ele, e o grupo fica sem seleção. Para rotas obrigatórias, precisamos impedir isso. Vamos ver como na Etapa 03 |

A rota secundária usa o mesmo padrão, com um botão a mais ("Nenhuma"). O botão igual à rota principal fica `disable`.

### 3.4 Domínio (Aprendendo / Confortável / Main)

O mesmo padrão do 3.3: 3 `ToggleButton` + `ToggleGroup`, estilizados como um controle segmentado (cantos arredondados só nas pontas, via CSS). Na Pool, aparece só como leitura: um `Label` com pontos (●●○).

### 3.5 Campo de entrada rápida (Aliados / Inimigos / Bans)

| | |
|---|---|
| **Base** | `TextField` + um `Label` logo abaixo, com o primeiro resultado: "Enter → Nocturne" |
| **Enter** | `textField.setOnAction(...)`: no `TextField`, o *action* dispara justamente com o Enter |
| **Esc** | `setOnKeyPressed` que verifica `KeyCode.ESCAPE` e limpa o campo |
| **Atalhos globais** | `Ctrl+1/2/B/L` registrados na `Scene` com `scene.getAccelerators().put(...)` |

**Por que não uma lista de sugestões que abre embaixo (autocomplete)?** O JavaFX não tem um campo de autocomplete pronto. Construir um com `Popup` dá trabalho e cria problemas de foco. Na prática, digitar 3 letras já deixa um único campeão na frente, e o `Label` "Enter → Nome" mostra qual é. Se no uso real isso não bastar, evoluímos depois.

### 3.6 Slot do draft

| | |
|---|---|
| **Base** | `HBox`: `ChampionIcon` (24) + `Label` (nome, cresce com `HBox.setHgrow`) + `LaneChip` |
| **Remover** | Um botão "×" que aparece no `:hover` do slot, ou o menu de contexto (`ContextMenu`) |
| **Destaque** | `:opponent` → borda em `-pd-accent` (o provável oponente) |
| **Vazio** | `:empty` → ícone pontilhado e o texto "vazio" em `-pd-text-muted` |

O slot é montado direto no código da tela (não é classe própria), porque só aparece no Draft.

### 3.7 Card de sugestão

| | |
|---|---|
| **Base** | `VBox` com a classe `.suggestion-card` |
| **Cabeçalho** | `HBox`: `ChampionIcon` (32) + `VBox` (nome + selo de domínio) |
| **Justificativas** | Um `Label` por linha, com a classe `.reason-positive` ou `.reason-negative` e o texto já com "+" ou "−" |
| **Grade** | 3 cards num `HBox`, cada um com `HBox.setHgrow(card, Priority.ALWAYS)` e `maxWidth` infinito, para dividirem a largura igualmente |

### 3.8 Barra de dano AD/AP

| | |
|---|---|
| **Base** | `ProgressBar` com `progress` = a fração de dano AD (0.0 a 1.0) |
| **Estilo** | A barra (`.bar`) em uma cor e o fundo (`.track`) em outra: a parte preenchida é o AD, e o resto é o AP |

Reaproveitar a `ProgressBar` evita criar um componente novo para algo que ela já desenha. Ela é pensada para "progresso", mas visualmente é exatamente uma barra com duas partes.

### 3.9 Medidor em pontos (CC, iniciação)

| | |
|---|---|
| **Base** | `HBox` com 3 `Region` circulares (`-fx-background-radius` = metade do tamanho) |
| **Estado** | Cada `Region` recebe a classe `.dot` e, se preenchido, `.dot-filled` |

Usar `Region` em vez dos caracteres "●○" garante o mesmo tamanho e alinhamento, independente da fonte.

### 3.10 Bans recolhíveis

| | |
|---|---|
| **Base** | `TitledPane`: o controle de painel recolhível que já vem no JavaFX |
| **Conteúdo** | Campo de entrada rápida (3.5) + `FlowPane` com até 10 `ChampionIcon` (24) |
| **Título** | Atualizado com a contagem: "Bans · 6 de 10 · Ctrl+B" |

### 3.11 Barra de navegação

| | |
|---|---|
| **Base** | `VBox` de `ToggleButton` com ícone, num `ToggleGroup` |
| **Tooltip** | `button.setTooltip(new Tooltip("Pool"))` |
| **Espaço** | Uma `Region` com `VBox.setVgrow(spacer, Priority.ALWAYS)` empurra "Sobre" e "Sempre no topo" para baixo |
| **Ícones** | ⚠️ A biblioteca fica para a Etapa 03. A candidata é a **Ikonli**, que fornece pacotes de ícones como fonte para JavaFX. Vamos confirmar quais pacotes ela tem e escolher um de traço (outline) |

### 3.12 Painéis sobrepostos (seletor e formulário)

Os wireframes 4 e 5 mostram painéis **por cima** da tela. Há duas formas de fazer isso:

| Opção | Como | Avaliação |
|---|---|---|
| **A · Camada na mesma janela** *(recomendada)* | Raiz da cena = `StackPane` com [tela atual, véu escuro (`Region`), painel] | O painel nunca sai da janela compacta e convive bem com o "sempre no topo" |
| B · Janela modal separada | `Stage` ou `Dialog` com `initOwner(janelaPrincipal)` | É uma janela a mais para posicionar e dimensionar, e pode ficar desalinhada com a janela compacta |

**Recomendação: A.** A raiz da aplicação vai ser um `StackPane`: a camada de baixo tem a barra lateral e a tela, e a camada de cima recebe os painéis quando abertos.

> Exceção: a confirmação de **Remover** pode usar `Alert` (`AlertType.CONFIRMATION`), que é pronto e simples. A regra é sempre chamar `alert.initOwner(stage)`. Sem um dono, o alerta pode abrir **atrás** da janela "sempre no topo".

### 3.13 Estados vazio, erro e offline

| Estado | Base |
|---|---|
| Vazio / erro (centralizado) | `VBox` com `alignment: center`: ícone + título + texto + botão |
| Aviso offline | `Label` no rodapé da tela, com a classe `.status-offline` |
| Aviso de atributos ausentes | `Label` com a classe `.reason-warning` e um ícone de alerta |

## 4. Seletor de campeões (`ChampionPickerPane`)

| | |
|---|---|
| **Base** | `VBox`: cabeçalho + `TextField` (busca) + `HBox` de chips de classe + `ScrollPane` com a grade |
| **Grade** | `TilePane` com um `ChampionIcon` (48) + nome por célula |
| **Uso** | Uma única classe, recebe uma regra de "indisponível" diferente em cada tela (na Pool: "já está na pool"; no Draft: "banido/escolhido") |

⚠️ **Desempenho, a validar na Etapa 04:** o `TilePane` cria os **173 nós de uma vez**. Deve funcionar, mas se a abertura ou a busca ficarem lentas, a alternativa é uma grade **virtualizada**, que só cria as células visíveis (por exemplo, o `GridView` da biblioteca ControlsFX). Vamos medir antes de decidir, em vez de adicionar uma dependência por precaução.

✅ **Medido na Etapa 04 (4.4), patch 16.24.1, ícones já no cache:** criar as 173 células levou ~195 ms (uma vez só, ao carregar o catálogo) e ~235 ms até o primeiro desenho. Cada filtragem levou entre 1 e 20 ms. **Decisão: fica o `TilePane`**, sem grade virtualizada. As células são criadas uma vez, e filtrar só troca quais estão na grade.

## 5. Classes CSS previstas

```
.root                      → tokens -pd-* (cores), fonte padrão
.sidebar, .nav-button
.screen-title, .section-label
.champion-icon             :banned :picked :in-pool :disabled
.lane-chip                 :selected :uncertain :locked
.draft-slot                :empty :opponent
.suggestion-card
.reason-positive  .reason-negative  .reason-warning
.dot  .dot-filled
.overlay-scrim, .overlay-panel
.status-offline
```

## 6. Decisões tomadas nesta tarefa

| Decisão | Alternativa descartada | Motivo |
|---|---|---|
| Só 2 componentes como classe própria | Uma classe para cada peça | Evitar abstração sem justificativa |
| Estados via pseudo-classes CSS | Trocar estilos direto no código | Separa a lógica (o estado) da aparência (o CSS) |
| "Enter → Nome" em vez de autocomplete | `Popup` com lista | O JavaFX não tem autocomplete pronto. 3 letras já bastam |
| `ProgressBar` para AD/AP | Componente de barra próprio | O controle já desenha o que precisamos |
| `TitledPane` para os bans | Painel recolhível feito à mão | Já existe no JavaFX |
| Painéis como camada (`StackPane`) | Janela modal separada | Fica dentro da janela compacta e "sempre no topo" |
| `TilePane` primeiro, virtualizar só se medir lentidão | ControlsFX desde o início | Não adicionar dependência sem evidência |
