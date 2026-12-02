-- Executado a cada inicialização e dividido pelos ponto e vírgula:
-- não use esse caractere em comentários nem escreva algo após o último comando.

-- O tipo (receita ou despesa) pertence à categoria.
CREATE TABLE IF NOT EXISTS categories (
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT    NOT NULL,
    type TEXT    NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    UNIQUE (name, type)
);

-- Valores em centavos e datas em texto ISO (yyyy-MM-dd).
CREATE TABLE IF NOT EXISTS transactions (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    description  TEXT    NOT NULL,
    amount_cents INTEGER NOT NULL CHECK (amount_cents > 0),
    category_id  INTEGER NOT NULL,
    date         TEXT    NOT NULL,
    created_at   TEXT    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_transactions_date ON transactions (date);

CREATE INDEX IF NOT EXISTS idx_transactions_category ON transactions (category_id);
