package com.orderflow.patterns.singleton;

import java.math.BigDecimal;

/**
 * Padrao Singleton (GoF classico, implementado manualmente).
 *
 * Esta classe guarda configuracoes globais e imutaveis de negocio da
 * OrderFlow API (ex.: valor minimo de pedido, prefixo de numero de
 * pedido). Ela e implementada como um Singleton classico -- com
 * construtor privado e instancia unica obtida via getInstance() -- em
 * vez de um Bean gerenciado pelo Spring, de proposito, para fins
 * didaticos: demonstrar como o padrao funciona "na mao", sem o
 * container de IoC.
 *
 * IMPORTANTE (ver README para mais detalhes):
 * Esta NAO e a forma recomendada de se obter comportamento singleton
 * em uma aplicacao Spring real. O Spring ja gerencia todos os seus
 * Beans (Services, Repositories, Components, etc.) como singletons
 * por padrao (escopo "singleton"), resolvendo o mesmo problema de
 * forma mais testavel e integrada ao ciclo de vida do container.
 *
 * Diferenca principal:
 * - Singleton GoF: a propria classe controla e garante sua unica
 *   instancia (getInstance()). O acoplamento e direto e estatico,
 *   dificultando testes (mock) e a inversao de controle.
 * - Singleton do Spring (@Component/@Service com escopo padrao):
 *   o container gerencia o ciclo de vida e garante uma unica instancia
 *   por contexto de aplicacao, mas a classe em si e uma classe comum,
 *   testavel e substituivel via injecao de dependencia.
 */
public final class ApplicationConfiguration {

    private static volatile ApplicationConfiguration instance;

    private final BigDecimal minimumOrderValue;
    private final String orderNumberPrefix;

    private ApplicationConfiguration() {
        this.minimumOrderValue = new BigDecimal("1.00");
        this.orderNumberPrefix = "ORD-";
    }

    public static ApplicationConfiguration getInstance() {
        if (instance == null) {
            synchronized (ApplicationConfiguration.class) {
                if (instance == null) {
                    instance = new ApplicationConfiguration();
                }
            }
        }
        return instance;
    }

    public BigDecimal getMinimumOrderValue() {
        return minimumOrderValue;
    }

    public String getOrderNumberPrefix() {
        return orderNumberPrefix;
    }
}
