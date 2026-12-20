# Roadmap — PickDiff

> Ordem revisada e aprovada na Etapa 01. Os números originais das etapas foram mantidos, por isso a sequência não é numérica.
> Escopo do MVP: ver [mvp.md](mvp.md).

## Ordem de execução

| # | Etapa | Escopo |
|---|---|---|
| 01 | Definição do projeto | MVP |
| 02 | Design da aplicação | MVP |
| 03 | Estrutura desktop | MVP |
| 04 | Dados dos campeões | MVP |
| 05 | Pool de campeões | MVP |
| 05b | Base de atributos curada | MVP |
| 08 | Motor de análise | MVP |
| 06 | Integração com LoL (LCU) | Opcional, depende de validação |
| 09 | Integração da experiência | MVP |
| 07 | Backend e histórico | Pós-MVP |
| 10 | Finalização | MVP |

---

### 01 — Definição do projeto · 4/4 ✅
- [x] Escolher nome e identidade visual → [identidade.md](identidade.md)
- [x] Definir requisitos do MVP → [mvp.md](mvp.md)
- [x] Pesquisar documentação e políticas da Riot → [pesquisa-riot.md](pesquisa-riot.md)
- [x] Criar repositório GitHub → [MatheusFreiresDev/pickDIFF](https://github.com/MatheusFreiresDev/pickDIFF)

### 02 — Design da aplicação · 5/5 ✅
- [x] 2.1 Arquitetura de informação e fluxos → [design/fluxos.md](design/fluxos.md)
- [x] 2.2 Wireframes (Draft, Pool, Sobre, seletor de campeões, navegação) → [design/wireframes.html](design/wireframes.html)
- [x] 2.3 Componentes e controles JavaFX correspondentes → [design/componentes.md](design/componentes.md)
- [x] 2.4 Mockups em alta fidelidade (HTML) → [design/mockups.html](design/mockups.html)
- [x] 2.5 Validação contra os critérios de aceite → [design/validacao.md](design/validacao.md)

> O dashboard saiu do MVP (não há estatísticas sem a Riot API) e volta com a Etapa 07. O catálogo virou um componente seletor, sem tela própria.

### 03 — Estrutura desktop · 5/5 ✅
- [x] Configurar JavaFX e Maven
- [x] Criar janela independente
- [x] Implementar navegação
- [x] Aplicar tema visual
- [x] Configurar gerenciamento de telas

### 04 — Dados dos campeões · 4/4 ✅
- [x] Integrar Data Dragon (versão + lista em pt_BR)
- [x] Cache local por versão
- [x] Exibir imagens e informações
- [x] Implementar busca e filtros

### 05 — Pool de campeões · 4/4 ✅
- [x] Cadastrar campeões (rota principal/secundária, domínio)
- [x] Organizar por rota
- [x] Persistir localmente
- [x] Editar e remover campeões

### 05b — Base de atributos curada · 0/4 *(nova)*
- [ ] Definir o formato do arquivo (atributos + rotas)
- [ ] Carregar e validar o arquivo
- [ ] Preencher os campeões (começando pelos mais jogados)
- [ ] Processo de revisão por patch

### 08 — Motor de análise · 0/6
- [ ] Modelar o draft (aliados, inimigos, bans)
- [ ] Deduzir rotas inimigas
- [ ] Analisar composição
- [ ] Gerar sugestões da pool com justificativas
- [ ] Criar testes unitários
- [ ] Validar resultados com drafts reais

### 06 — Integração com LoL · 0/5 *(opcional)*
- [ ] Estudar funcionamento da LCU
- [ ] Validar permissões e endpoints
- [ ] Detectar cliente aberto
- [ ] Monitorar estados disponíveis
- [ ] Tratar desconexões e erros

### 09 — Integração da experiência · 0/3
- [ ] Atualizar interface quando houver mudanças
- [ ] Integrar análises permitidas
- [ ] Validar comportamento completo

### 07 — Backend e histórico · 0/6 *(pós-MVP)*
- [ ] Criar API Spring Boot
- [ ] Configurar PostgreSQL e Flyway
- [ ] Integrar Riot Games API
- [ ] Buscar histórico de partidas
- [ ] Calcular estatísticas (win rate, KDA, frequência de rotas)
- [ ] Implementar cache e rate limit

### 10 — Finalização · 0/6
- [ ] Testes de integração
- [ ] Corrigir bugs
- [ ] Preparar instalador Windows
- [ ] Documentar arquitetura
- [ ] Registrar produto no Riot Developer Portal
- [ ] Publicar versão no GitHub

## Mudanças em relação ao roadmap original

- **Nova etapa 05b:** o Data Dragon não fornece rotas, CC, iniciação nem tipo de dano real.
- **08 antes de 06:** o motor funciona com draft manual, e a LCU não é suportada oficialmente.
- **07 vai para o pós-MVP:** a Riot API exige backend para proteger a chave.
- **09:** saiu "Conectar desktop ao backend", porque não há backend no MVP.
- **10:** "Documentar arquitetura" foi desmarcado (a arquitetura ainda não existe) e entrou "Registrar produto no Developer Portal", que é exigido pela política da Riot.
- **02:** entrou a tela Sobre, onde fica o aviso legal obrigatório.
