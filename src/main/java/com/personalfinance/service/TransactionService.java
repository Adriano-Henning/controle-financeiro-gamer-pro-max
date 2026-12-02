package com.personalfinance.service;

import com.personalfinance.model.Category;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionFilter;
import com.personalfinance.repository.CategoryRepository;
import com.personalfinance.repository.TransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Regras de negócio das movimentações: validação, gravação e consultas. */
public class TransactionService {

    public static final int DESCRIPTION_MAX_LENGTH = 80;
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;

    public TransactionService(TransactionRepository transactionRepository, CategoryRepository categoryRepository) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
    }

    /** Valida e insere (sem id) ou atualiza (com id) a movimentação. */
    public Transaction save(Transaction transaction) {
        validate(transaction);
        transaction.setDescription(transaction.getDescription().trim());

        if (transaction.getId() == null) {
            return transactionRepository.insert(transaction);
        }
        if (!transactionRepository.update(transaction)) {
            throw new ValidationException("A movimentação não foi encontrada. Ela pode ter sido excluída.");
        }
        return transaction;
    }

    public void delete(Transaction transaction) {
        if (transaction == null || transaction.getId() == null) {
            throw new ValidationException("Selecione uma movimentação para excluir.");
        }
        if (!transactionRepository.delete(transaction.getId())) {
            throw new ValidationException("A movimentação não foi encontrada. Ela pode já ter sido excluída.");
        }
    }

    public List<Transaction> findByFilter(TransactionFilter filter) {
        return transactionRepository.findByFilter(Objects.requireNonNullElse(filter, TransactionFilter.empty()));
    }

    public List<Transaction> findRecent(int limit) {
        return transactionRepository.findRecent(limit);
    }

    private void validate(Transaction transaction) {
        if (transaction == null) {
            throw new ValidationException("Movimentação inválida.");
        }
        validateDescription(transaction.getDescription());
        validateAmount(transaction.getAmount());
        validateCategory(transaction.getCategory());
        validateDate(transaction.getDate());
    }

    private void validateDescription(String description) {
        if (description == null || description.isBlank()) {
            throw new ValidationException("Informe a descrição.");
        }
        if (description.trim().length() > DESCRIPTION_MAX_LENGTH) {
            throw new ValidationException("A descrição deve ter no máximo " + DESCRIPTION_MAX_LENGTH + " caracteres.");
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new ValidationException("Informe o valor.");
        }
        if (amount.signum() <= 0) {
            throw new ValidationException("O valor deve ser maior que zero.");
        }
        // Bloqueia frações de centavo ("10.500" conta como uma casa decimal).
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Use no máximo duas casas decimais no valor.");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException("O valor ultrapassa o limite permitido.");
        }
    }

    private void validateCategory(Category category) {
        if (category == null) {
            throw new ValidationException("Selecione uma categoria.");
        }
        if (categoryRepository.findById(category.getId()).isEmpty()) {
            throw new ValidationException("A categoria selecionada não existe.");
        }
    }

    /** Aceita datas futuras até um ano à frente, para evitar erros de digitação. */
    private void validateDate(LocalDate date) {
        if (date == null) {
            throw new ValidationException("Informe uma data válida (dd/mm/aaaa).");
        }
        if (date.isAfter(LocalDate.now().plusYears(1))) {
            throw new ValidationException("A data não pode ser mais de um ano no futuro.");
        }
        if (date.getYear() < 1900) {
            throw new ValidationException("Informe uma data a partir do ano de 1900.");
        }
    }
}
