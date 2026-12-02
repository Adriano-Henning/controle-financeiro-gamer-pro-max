package com.personalfinance.controller;

import com.personalfinance.service.CategoryService;
import com.personalfinance.service.ReportService;
import com.personalfinance.service.TransactionService;
import com.personalfinance.util.ModalManager;
import com.personalfinance.util.ToastNotifier;

/**
 * Tudo o que as telas precisam para funcionar, reunido em um só objeto.
 *
 * <p>É criado uma vez pelo {@link MainController} e entregue a cada página em
 * {@link PageController#init(AppContext)}, evitando que cada controller receba vários
 * parâmetros ou dependa de variáveis globais.</p>
 *
 * @param transactions regras de cadastro e busca de movimentações
 * @param categories   consulta de categorias
 * @param reports      totais e dados dos gráficos
 * @param modals       exibição de formulários, confirmações e erros
 * @param toasts       notificações rápidas de sucesso ou erro
 * @param navigator    troca de tela e aviso de que os dados mudaram
 */
public record AppContext(TransactionService transactions,
                         CategoryService categories,
                         ReportService reports,
                         ModalManager modals,
                         ToastNotifier toasts,
                         Navigator navigator) {
}
