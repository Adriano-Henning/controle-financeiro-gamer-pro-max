-- Estrutura do banco SQLite do aplicativo.
-- Executado a cada inicialização pelo DatabaseManager, que divide o arquivo pelos
-- ponto e vírgula e roda um comando por vez. Por isso: todos os comandos usam
-- IF NOT EXISTS (podem rodar de novo sem erro), os comentários não podem conter
-- ponto e vírgula e não deve haver nada depois do último comando.

-- Categorias de receita e de despesa. O tipo fica na categoria, e não na movimentação.
-- O mesmo nome pode existir nos dois tipos (ex.: "Outros"), mas não repetido no mesmo tipo.
CREATE TABLE IF NOT EXISTS categories (
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT    NOT NULL,
    type TEXT    NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    UNIQUE (name, type)
);

-- Movimentações financeiras.
--   amount_cents: valor em centavos (inteiro e sempre positivo), sem erros de arredondamento
--   date: data em texto ISO (yyyy-MM-dd), que ordena e compara corretamente como texto
--   created_at: momento do cadastro, preenchido automaticamente
-- ON DELETE RESTRICT impede excluir uma categoria que ainda tenha movimentações
-- (exige PRAGMA foreign_keys = ON, ativado em cada conexão).
CREATE TABLE IF NOT EXISTS transactions (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    description  TEXT    NOT NULL,
    amount_cents INTEGER NOT NULL CHECK (amount_cents > 0),
    category_id  INTEGER NOT NULL,
    date         TEXT    NOT NULL,
    created_at   TEXT    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT
);

-- Acelera os filtros por período e os relatórios mensais.
CREATE INDEX IF NOT EXISTS idx_transactions_date ON transactions (date);

-- Acelera o JOIN com categories e os filtros por categoria.
CREATE INDEX IF NOT EXISTS idx_transactions_category ON transactions (category_id);
