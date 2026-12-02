package com.personalfinance.service;

/** Violação de regra de negócio, com mensagem para o usuário. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
