package org.github.sawervatoryy.mirageInvest.model;

/** Global progress of an investment. */
public record InvestmentState(int level, int progress) {
    public static final InvestmentState EMPTY = new InvestmentState(0, 0);
}
