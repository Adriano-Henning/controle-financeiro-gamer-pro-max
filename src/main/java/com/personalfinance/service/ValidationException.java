package com.personalfinance.service;

/**
 * Violação de uma regra de negócio (campo obrigatório, valor inválido, registro inexistente).
 * A mensagem é sempre voltada ao usuário e é exibida diretamente no formulário ou em um diálogo.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
