package com.personalfinance;

import javafx.application.Application;

/**
 * Ponto de entrada do programa.
 *
 * <p>Fica separado de {@link PersonalFinanceApp} de propósito: quando a classe principal
 * estende {@code Application}, o Java exige que o JavaFX esteja no module path e o
 * programa não abre a partir de um JAR ou classpath comum. Delegar o lançamento a uma
 * classe simples evita esse erro.</p>
 */
public class Main {

    public static void main(String[] args) {
        Application.launch(PersonalFinanceApp.class, args);
    }
}
