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

/**
 * Regras de negócio das movimentações: validação, cadastro, edição, exclusão e consultas.
 *
 * <p>Toda gravação passa por aqui; a interface nunca chama o repositório diretamente.
 * Quando uma regra é violada, é lançada uma {@link ValidationException} com uma mensagem
 * pronta para ser exibida ao usuário.</p>
 */
public class TransactionService {

    /** Tamanho máximo da descrição. Também usado pelo formulário para limitar a digitação. */
    public static final int DESCRIPTION_MAX_LENGTH = 80;
    /** Maior valor aceito, para evitar números absurdos por erro de digitação. */
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;

    public TransactionService(TransactionRepository transactionRepository, CategoryRepository categoryRepository) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
    }

    /**
     * Valida e grava a movimentação: insere quando ainda não tem id e atualiza quando já tem.
     * A descrição é salva sem espaços nas pontas.
     *
     * @throws ValidationException se algum campo for inválido ou se a movimentação editada não existir mais
     */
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

    /** @throws ValidationException se nada estiver selecionado ou se a movimentação já tiver sido excluída */
    public void delete(Transaction transaction) {
        if (transaction == null || transaction.getId() == null) {
            throw new ValidationException("Selecione uma movimentação para excluir.");
        }
        if (!transactionRepository.delete(transaction.getId())) {
            throw new ValidationException("A movimentação não foi encontrada. Ela pode já ter sido excluída.");
        }
    }

    /** Busca com filtro; um filtro {@code null} é tratado como "sem filtro". */
    public List<Transaction> findByFilter(TransactionFilter filter) {
        return transactionRepository.findByFilter(Objects.requireNonNullElse(filter, TransactionFilter.empty()));
    }

    public List<Transaction> findRecent(int limit) {
        return transactionRepository.findRecent(limit);
    }

    /** Valida os campos na mesma ordem em que aparecem no formulário; a primeira falha interrompe. */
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
        // stripTrailingZeros faz "10.500" contar como 1 casa decimal; só bloqueia frações de centavo reais.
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
        // Confere no banco, para não depender apenas do objeto vindo da interface.
        if (categoryRepository.findById(category.getId()).isEmpty()) {
            throw new ValidationException("A categoria selecionada não existe.");
        }
    }

    /**
     * Aceita datas futuras (para lançamentos programados), mas no máximo um ano à frente.
     * Os limites pegam erros de digitação, como um ano com dígito a mais ou a menos.
     */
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
