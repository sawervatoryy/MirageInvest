package org.github.sawervatoryy.mirageInvest.config;

import org.github.sawervatoryy.mirageInvest.model.Investment;

import java.util.Map;

/** Everything read from disk; swapped atomically on reload. */
public record ConfigBundle(Settings settings, Lang lang, MenuSettings menus, Map<String, Investment> investments) {
}
