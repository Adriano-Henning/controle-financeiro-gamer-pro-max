package com.personalfinance.database;

/** Erro de acesso ao banco, com mensagem pronta para o usuário. */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
