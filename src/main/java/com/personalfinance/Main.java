package com.personalfinance;

import javafx.application.Application;

/** Ponto de entrada. Separado da Application para rodar sem o JavaFX no module path. */
public class Main {

    public static void main(String[] args) {
        Application.launch(PersonalFinanceApp.class, args);
    }
}
