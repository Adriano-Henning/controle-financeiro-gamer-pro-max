package com.personalfinance.database;

/**
 * Erro de acesso ao banco de dados.
 *
 * <p>Envolve as {@link java.sql.SQLException} (checadas) em uma exceção não checada,
 * para que as camadas de serviço e de interface não precisem declarar {@code throws}
 * em todos os métodos. A mensagem é escrita para ser exibida ao usuário; a causa original
 * fica preservada para o log e para os detalhes do diálogo de erro.</p>
 */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
