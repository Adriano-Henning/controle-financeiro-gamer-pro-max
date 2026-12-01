package com.personalfinance.controller;

import com.personalfinance.service.CategoryService;
import com.personalfinance.service.ReportService;
import com.personalfinance.service.TransactionService;
import com.personalfinance.util.ModalManager;
import com.personalfinance.util.ToastNotifier;

public record AppContext(TransactionService transactions,
                         CategoryService categories,
                         ReportService reports,
                         ModalManager modals,
                         ToastNotifier toasts,
                         Navigator navigator) {
}
