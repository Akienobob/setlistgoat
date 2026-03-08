package com.bandassistant;

import com.bandassistant.infrastructure.di.ApplicationContext;
import org.junit.jupiter.api.BeforeAll;

public abstract class BaseIntegrationTest {

    protected static ApplicationContext ctx;

    @BeforeAll
    static void setup() {
        if (ctx == null) { // Инициализируем только один раз для всех тестов
            ctx = ApplicationContext.inMemory();
        }
    }
}
