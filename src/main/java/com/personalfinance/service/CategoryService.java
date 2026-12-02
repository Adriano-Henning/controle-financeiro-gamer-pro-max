package com.personalfinance.service;

import com.personalfinance.model.Category;
import com.personalfinance.model.TransactionType;
import com.personalfinance.repository.CategoryRepository;

import java.util.ArrayList;
import java.util.List;

/** Regras de consulta das categorias usadas nos formulários e filtros. */
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> findByType(TransactionType type) {
        return categoryRepository.findByType(type);
    }

    /** Todas as categorias: primeiro as de receita, depois as de despesa, cada grupo na ordem de exibição. */
    public List<Category> findAll() {
        List<Category> categories = new ArrayList<>();
        for (TransactionType type : TransactionType.values()) {
            categories.addAll(categoryRepository.findByType(type));
        }
        return categories;
    }
}
