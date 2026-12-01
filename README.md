# Controle Financeiro Gamer Pro Max

Aplicativo desktop de controle financeiro pessoal, desenvolvido em **Java 21 + JavaFX**, com dados salvos localmente em **SQLite**.

Com ele é possível registrar receitas e despesas, organizá-las por categoria, consultar o histórico com filtros e acompanhar a evolução das finanças por meio de um dashboard e de relatórios com gráficos.

![Dashboard](docs/screenshots/dashboard.png)

---

## Sobre o projeto

Desenvolvi o Controle Financeiro Gamer Pro Max durante meus estudos de Engenharia de Software para praticar:

- programação orientada a objetos em Java;
- acesso a banco de dados relacional com **JDBC** e **SQL**;
- organização de código em camadas (model, repository, service, controller);
- construção de interfaces gráficas com **JavaFX**, **FXML** e **CSS**;
- testes automatizados com **JUnit 5**.

A ideia era construir algo que eu mesmo usaria no dia a dia: simples de operar, com visual moderno e que não dependa de internet nem de servidor.

## Funcionalidades

**Dashboard**
- Saldo total, total de receitas e total de despesas
- Saldo do mês atual e percentual da renda que foi guardado
- Gráfico de receitas x despesas dos últimos 6 meses
- Visão do mês: comprometimento da renda e categoria com maior gasto
- Lista das movimentações mais recentes

**Receitas e Despesas**
- Cadastro, edição e exclusão (com confirmação)
- Descrição, valor, categoria e data
- Busca por texto e filtro por categoria
- Totais do mês e geral
- Atalhos: duplo clique ou `Enter` para editar, `Delete` para excluir

**Histórico**
- Todas as movimentações em uma única tabela
- Filtros por período (data inicial e final), tipo, categoria e texto
- Totais de receitas, despesas e saldo do período filtrado

**Relatórios**
- Receitas e despesas por mês (gráfico de barras)
- Despesas por categoria (gráfico de pizza com percentuais)
- Evolução do saldo acumulado ao longo do ano
- Tabela de resumo mensal
- Seleção do ano

**Validações e qualidade**
- Não aceita valores negativos, zerados, inválidos ou com mais de duas casas decimais
- Não permite salvar com descrição, categoria ou data vazias
- Valores em Real (`R$ 1.234,56`) e datas no padrão brasileiro (`dd/mm/aaaa`)
- Mensagens de sucesso e de erro na própria interface
- Erros de banco de dados são registrados no console e exibidos ao usuário com detalhes

O saldo é sempre calculado a partir dos registros: **Saldo = Total de Receitas − Total de Despesas**.

## Tecnologias

| Tecnologia | Uso |
|---|---|
| Java 21 | Linguagem principal |
| JavaFX 21 | Interface gráfica (controles, gráficos, FXML) |
| CSS (JavaFX) | Tema escuro e identidade visual |
| SQLite | Banco de dados local em arquivo |
| JDBC (`sqlite-jdbc`) | Conexão e consultas SQL |
| Maven | Build e gerenciamento de dependências |
| JUnit 5 | Testes automatizados |

## Arquitetura

O projeto é dividido em camadas, e cada uma conversa apenas com a camada logo abaixo dela:

```
Tela (FXML + CSS)
      │
 controller   →  reage às ações do usuário e preenche a tela
      │
  service     →  regras de negócio, validações e cálculos
      │
 repository   →  SQL (INSERT, SELECT, UPDATE, DELETE)
      │
  database    →  conexão JDBC e criação do banco
```

As classes de `model` (`Transaction`, `Category`, etc.) são usadas por todas as camadas para transportar os dados.

### Estrutura de pastas

```
personal-finance/
├── src/
│   ├── main/
│   │   ├── java/com/personalfinance/
│   │   │   ├── Main.java                  # ponto de entrada
│   │   │   ├── PersonalFinanceApp.java    # inicializa banco, services e janela
│   │   │   ├── controller/                # controllers das telas
│   │   │   ├── database/                  # DatabaseManager e DatabaseException
│   │   │   ├── model/                     # Transaction, Category, TransactionType...
│   │   │   ├── repository/                # acesso ao banco com JDBC
│   │   │   ├── service/                   # regras de negócio e relatórios
│   │   │   └── util/                      # formatação, ícones, modais, notificações
│   │   └── resources/
│   │       ├── css/style.css              # tema visual
│   │       ├── fxml/                      # layout das telas
│   │       ├── images/icon.png            # ícone da janela
│   │       └── sql/schema.sql             # criação das tabelas
│   └── test/java/com/personalfinance/     # testes JUnit
├── database/                              # arquivo .db criado na primeira execução
├── docs/screenshots/
├── mvnw / mvnw.cmd                        # Maven Wrapper
├── pom.xml
└── README.md
```

### Banco de dados

```sql
categories (id, name, type)                        -- type: INCOME ou EXPENSE
transactions (id, description, amount_cents, category_id → categories.id, date, created_at)
```

Algumas decisões:

- **Valores em centavos (`INTEGER`)**: `R$ 12,30` é gravado como `1230`. Assim não há erros de arredondamento de ponto flutuante. No Java, os valores são tratados com `BigDecimal`.
- **Datas em texto ISO (`2026-11-20`)**: o formato se ordena corretamente e funciona com as funções de data do SQLite.
- **Tipo na categoria**: a transação só aponta para a categoria, e o tipo (receita ou despesa) vem dela via `JOIN`, sem duplicar informação.
- **Chave estrangeira com `ON DELETE RESTRICT`** e `PRAGMA foreign_keys = ON`, para garantir a integridade dos dados.

O banco, as tabelas e as categorias padrão são criados automaticamente na primeira execução, no arquivo `database/personal-finance.db`. Os dados continuam salvos depois que o aplicativo é fechado.

## Pré-requisitos

- **Windows 10 ou 11** (também funciona em Linux e macOS)
- **JDK 21**, por exemplo o [Eclipse Temurin 21](https://adoptium.net/temurin/releases/?version=21)

Não é obrigatório instalar o Maven: o projeto inclui o **Maven Wrapper** (`mvnw.cmd`), que baixa a versão correta automaticamente.

Para instalar o JDK pelo terminal do Windows:

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
```

Depois, feche e abra o terminal e confira:

```powershell
java -version
```

## Como executar

### Pelo terminal

Na pasta do projeto:

```powershell
.\mvnw.cmd javafx:run
```

A primeira execução demora um pouco mais, porque o Maven baixa as dependências.

Para rodar os testes:

```powershell
.\mvnw.cmd test
```

### Pelo IntelliJ IDEA

1. `File > Open` e selecione a pasta `personal-finance` (o IntelliJ reconhece o `pom.xml` e importa o projeto Maven).
2. Em `File > Project Structure > Project`, selecione o **SDK 21**.
3. Abra a aba **Maven** (lateral direita) e execute `Plugins > javafx > javafx:run`.
   - Alternativa: abra `Main.java` e clique no botão ▶ ao lado do método `main`.

### Pelo VS Code

1. Instale a extensão **Extension Pack for Java** (Microsoft).
2. `File > Open Folder` e selecione a pasta `personal-finance`.
3. Abra o terminal integrado (`Ctrl + '`) e execute:

   ```powershell
   .\mvnw.cmd javafx:run
   ```

   - Alternativa: abra `Main.java` e clique em **Run** acima do método `main`.

> **Observação:** ao executar pela classe `Main`, o JavaFX mostra no console o aviso
> `Unsupported JavaFX configuration: classes were loaded from 'unnamed module'`.
> Isso acontece porque o projeto roda pelo classpath (sem `module-info.java`), o que mantém a configuração mais simples. O aviso não afeta o funcionamento.
>
> O arquivo do banco é criado na pasta `database/`, relativa ao diretório onde o app foi iniciado. Rode sempre a partir da raiz do projeto para usar o mesmo banco.

## Testes

São 31 testes automatizados com JUnit 5, cobrindo:

- criação do banco, das tabelas e das categorias padrão (sem duplicar ao reabrir);
- respeito à chave estrangeira;
- cadastro, edição, exclusão e persistência após reabrir o banco;
- todas as validações (campos vazios, valores inválidos, negativos e com mais de duas casas);
- filtros por tipo, categoria, período e texto;
- cálculos de saldo, totais mensais, despesas por categoria e evolução do saldo;
- conversão e formatação de valores em Real.

Cada teste usa um banco temporário próprio e não altera os dados reais do aplicativo.

## Screenshots

> As imagens abaixo foram geradas com dados de exemplo.

| Receitas | Histórico com filtros |
|---|---|
| ![Receitas](docs/screenshots/receitas.png) | ![Histórico](docs/screenshots/historico.png) |

| Relatórios | Edição de movimentação |
|---|---|
| ![Relatórios](docs/screenshots/relatorios.png) | ![Formulário](docs/screenshots/formulario.png) |

## Melhorias futuras

- Cadastro e edição de categorias personalizadas pelo usuário
- Exportação do histórico e dos relatórios para CSV ou PDF
- Metas de gastos mensais por categoria, com alertas
- Movimentações recorrentes (ex.: aluguel e salário todo mês)
- Backup e restauração do banco de dados
- Empacotamento como instalador para Windows (`jpackage`)
- Tema claro opcional

## Autor

Desenvolvido por **Adriano Henning Junior**, estudante de Engenharia de Software.
