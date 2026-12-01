package com.personalfinance.controller;

public interface Navigator {

    void goTo(Page page);

    void notifyDataChanged();
}
