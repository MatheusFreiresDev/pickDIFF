# Arquitetura de informação e fluxos

> Etapa 02 · Tarefa 2.1
> Status: **aprovado**

## 1. Contexto de uso

O cenário que guia todas as decisões de design:

- **Um monitor.** O PickDiff fica **sobreposto** ao cliente do LoL durante a seleção de campeões.
- **Pouco tempo.** Cada turno do draft dura poucos segundos (o print mostrava o cronômetro em 20 s), e o jogador ainda precisa escolher no próprio cliente.
- **Atenção dividida.** O jogador alterna o olhar entre o cliente e o PickDiff.

### Requisitos que saem desse contexto

| # | Requisito | Por quê |
|---|---|---|
| D1 | Janela **compacta**: tamanho-alvo **480×720**, redimensionável | Cobrir o mínimo possível do cliente |
| D2 | Opção **"sempre no topo"** (ligada por padrão) | Sem ela, clicar no cliente esconde o PickDiff atrás dele |
| D3 | O app **lembra a posição e o tamanho** da janela | O jogador posiciona uma vez e esquece |
| D4 | Montar o draft **pelo teclado**: digitar o nome e apertar Enter | É muito mais rápido que procurar o ícone numa grade com o mouse |
| D5 | As sugestões aparecem **acima da dobra** da tela de draft | O jogador não tem tempo para rolar a tela |
| D6 | Texto curto e escaneável: ícones, "+"/"−" e números | A leitura acontece em 2 ou 3 segundos |

> **Não é um overlay do jogo.** O PickDiff é uma janela comum do Windows marcada como "sempre no topo" (no JavaFX, `Stage.setAlwaysOnTop(true)`). Ele não desenha nada dentro do cliente nem do jogo. As políticas da Riot citam "overlays com dados estáticos disponíveis antes do jogo" como caso aprovado, e nós nem chegamos a ser um overlay. ⚠️ Confirmar no registro do produto.

## 2. Mapa de navegação

```
┌──┬──────────────────────────┐
│D │                          │   D = Draft (tela inicial)
│P │       área da tela       │   P = Pool
│  │                          │   S = Sobre
│  │                          │
│S │                          │   No rodapé da barra:
│📌│                          │   📌 = alternar "sempre no topo"
└──┴──────────────────────────┘
 56px
```

- A **barra lateral só tem ícones** (56 px), com tooltip em cada um. Numa janela de 480 px, uma sidebar com texto ocuparia um terço da largura.
- São **3 destinos**, então não há submenus.
- O **seletor de campeões** não é um destino. Ele abre como um painel dentro da Pool e do Draft.

## 3. Fluxos

### F1 — Primeira execução
1. O app abre na tela de Draft.
2. Ele carrega o Data Dragon (estado *carregando*).
3. A pool está vazia, então o painel de sugestões mostra o estado vazio: *"Monte sua pool para receber sugestões"*, com um botão **Ir para Pool**.
4. A análise de composição funciona mesmo sem pool.

### F2 — Montar a pool
1. O jogador vai para a Pool e clica em **Adicionar campeão**.
2. O seletor abre. Ele busca, por exemplo, "sej", e escolhe Sejuani.
3. Um formulário curto pede a rota principal (obrigatória), a rota secundária (opcional) e o domínio (1–3).
4. Ele salva. O campeão aparece no grupo da rota e fica salvo no disco imediatamente.
5. Para editar ou remover, ele clica no campeão e usa **Remover**, que pede confirmação.

### F3 — Durante o draft (fluxo principal)
1. O jogador escolhe a **própria rota**. Ela fica salva entre os drafts, porque geralmente é a mesma.
2. A cada pick que aparece no cliente:
   - ele foca o campo **Inimigos** (ou **Aliados**), digita o começo do nome e aperta Enter;
   - o campeão vai para o **próximo slot vazio** daquele time.
3. A cada mudança, o app recalcula as rotas inimigas, a análise e as sugestões (menos de 100 ms, RNF3).
4. Os **bans** ficam numa linha recolhível. Eles importam menos que os picks e seriam digitados no começo.
5. Ao final, o jogador usa **Limpar draft** (atalho `Ctrl+L`).

Atalhos propostos:

| Atalho | Ação |
|---|---|
| `Ctrl+1` | Focar o campo Aliados |
| `Ctrl+2` | Focar o campo Inimigos |
| `Ctrl+B` | Focar o campo Bans |
| `Enter` | Adicionar o primeiro resultado da busca |
| `Esc` | Limpar o campo de busca |
| `Ctrl+L` | Limpar o draft |

### F4 — Corrigir uma rota inimiga
1. O jogador clica no chip de rota de um inimigo, por exemplo `Caçador?` (a interrogação indica "incerta").
2. Um menu lista as 5 rotas.
3. Ele escolhe uma. O chip fica fixo (com um ícone de cadeado), e o resto é redistribuído.

## 4. Estados de cada tela

| Tela / componente | Estado | O que mostrar |
|---|---|---|
| App (início) | Carregando o Data Dragon | Indicador + "Carregando campeões…" |
| App (início) | Sem internet, **com** cache | Funciona normalmente + aviso discreto "Offline · dados do patch X" |
| App (início) | Sem internet, **sem** cache | Tela de erro: explicação + botão **Tentar de novo** |
| Draft | Vazio | Slots vazios + dica dos atalhos |
| Draft · sugestões | Pool vazia | "Monte sua pool para receber sugestões" + **Ir para Pool** |
| Draft · sugestões | Nenhum campeão da pool serve | "Nenhum campeão da sua pool para [rota] está disponível" |
| Draft · análise | Campeão sem atributos curados | Aviso âmbar: "Sem dados de Fulano: ignorado na análise" |
| Draft · rotas | Rota incerta | Chip âmbar com "?" |
| Draft · busca | Sem resultado | "Nenhum campeão encontrado" |
| Draft · busca | Campeão já usado ou banido | Dica âmbar no campo ("Morgana já está no draft"), e o Enter não faz nada |
| Pool | Vazia | Convite: "Adicione os campeões que você joga" + **Adicionar campeão** |
| Pool | Campeão já está na pool | Aparece desabilitado no seletor: "Já está na pool" |
| Seletor | Imagem não carregou | Iniciais do campeão no lugar do ícone |

## 5. Alterações propostas no `mvp.md`

Se este documento for aprovado, o `mvp.md` recebe:

- **RNF8:** janela compacta, de 480×720 a tela cheia, que lembra a posição e o tamanho → D1, D3
- **RNF9:** opção "sempre no topo", ligada por padrão → D2
- **H4:** novo critério: adicionar um campeão digitando o nome e apertando Enter, sem usar o mouse → D4
- **H6:** novo critério: as sugestões ficam visíveis sem rolar a tela na janela de 480×720 → D5
- **Telas:** dashboard fora do MVP. O catálogo (H1) vira o componente seletor, sem tela própria.
