package com.personalfinance.controller;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.model.Transaction;
import com.personalfinance.service.ValidationException;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;

/** Ações sobre movimentações compartilhadas por mais de uma tela. */
final class TransactionActions {

    private TransactionActions() {
    }

    /**
     * Pede confirmação e, se o usuário aceitar, exclui a movimentação.
     *
     * <p>A mensagem repete descrição, valor e data para o usuário ter certeza de qual registro
     * está apagando. Após excluir, mostra um toast, atualiza o saldo do menu lateral e chama
     * {@code onDeleted} para a tela recarregar seus dados.</p>
     */
    static void confirmDelete(AppContext context, Transaction transaction, Runnable onDeleted) {
        if (transaction == null) {
            return;
        }
        String typeLabel = transaction.getType().getLabel().toLowerCase();
        String message = "\"" + transaction.getDescription() + "\" no valor de "
                + CurrencyUtil.format(transaction.getAmount()) + ", em " + DateUtil.format(transaction.getDate())
                + ", será excluída permanentemente. Esta ação não pode ser desfeita.";

        context.modals().confirm("Excluir " + typeLabel + "?", message, "Excluir", () -> {
            try {
                context.transactions().delete(transaction);
                context.toasts().success(capitalize(typeLabel) + " excluída com sucesso.");
                context.navigator().notifyDataChanged();
                onDeleted.run();
            } catch (ValidationException e) {
                context.modals().showError("Não foi possível excluir", e.getMessage());
            } catch (DatabaseException e) {
                context.modals().showException("Erro ao excluir", e);
            }
        });
    }

    private static String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
