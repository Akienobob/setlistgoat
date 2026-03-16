package com.setlistgoat;

import com.setlistgoat.infrastructure.di.ApplicationContext;

public class Main {
    public static void main(String[] args) {
        System.out.println("Setlist Goat Backend Starting...");
        ApplicationContext context = ApplicationContext.create("band-assistant.db");
    }
}
