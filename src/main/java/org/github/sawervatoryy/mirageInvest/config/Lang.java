package org.github.sawervatoryy.mirageInvest.config;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.github.sawervatoryy.mirageInvest.util.Text;

import java.util.List;
import java.util.Map;

/** Messages from lang.yml. */
public final class Lang {
    private final YamlConfiguration yaml;

    Lang(YamlConfiguration yaml) {
        this.yaml = yaml;
    }

    public void send(CommandSender to, String key) {
        send(to, key, Map.of());
    }

    public void send(CommandSender to, String key, Map<String, String> vars) {
        String message = yaml.getString("messages." + key, key);
        to.sendMessage(Text.color(yaml.getString("prefix", "") + Text.apply(message, vars)));
    }

    public String raw(String key) {
        return yaml.getString("messages." + key, key);
    }

    public List<String> lines(String key) {
        return yaml.getStringList("messages." + key);
    }
}
