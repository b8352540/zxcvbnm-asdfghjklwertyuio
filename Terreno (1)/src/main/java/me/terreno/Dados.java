package me.terreno;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Terrenos, bonus, confiados e estado do expurgo, salvos em data.yml. */
final class Dados {

    private final Plugin plugin;
    private final File arquivo;
    private final List<Plot> plots = new ArrayList<>();
    private final Map<UUID, Integer> bonus = new HashMap<>();
    private final Map<UUID, Set<UUID>> confiados = new HashMap<>();
    private boolean expurgo;

    Dados(Plugin plugin) {
        this.plugin = plugin;
        this.arquivo = new File(plugin.getDataFolder(), "data.yml");
    }

    static String nome(UUID id) {
        String nome = Bukkit.getOfflinePlayer(id).getName();
        return nome == null ? "alguém" : nome;
    }

    // ---------------------------------------------------------------- arquivo

    void carregar() {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(arquivo);
        expurgo = yaml.getBoolean("expurgo");

        ConfigurationSection b = yaml.getConfigurationSection("bonus");
        if (b != null) {
            for (String k : b.getKeys(false)) bonus.put(UUID.fromString(k), b.getInt(k));
        }
        ConfigurationSection c = yaml.getConfigurationSection("confiados");
        if (c != null) {
            for (String k : c.getKeys(false)) {
                Set<UUID> set = new HashSet<>();
                for (String u : c.getStringList(k)) set.add(UUID.fromString(u));
                confiados.put(UUID.fromString(k), set);
            }
        }
        for (Map<?, ?> m : yaml.getMapList("plots")) {
            plots.add(new Plot(UUID.fromString((String) m.get("dono")), (String) m.get("mundo"),
                    numero(m, "x1"), numero(m, "x2"), numero(m, "z1"), numero(m, "z2")));
        }
    }

    private static int numero(Map<?, ?> m, String chave) {
        return ((Number) m.get(chave)).intValue();
    }

    void salvar() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("expurgo", expurgo);
        bonus.forEach((k, v) -> yaml.set("bonus." + k, v));
        confiados.forEach((k, v) -> yaml.set("confiados." + k, v.stream().map(UUID::toString).toList()));
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Plot p : plots) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("dono", p.dono().toString());
            m.put("mundo", p.mundo());
            m.put("x1", p.x1());
            m.put("x2", p.x2());
            m.put("z1", p.z1());
            m.put("z2", p.z2());
            lista.add(m);
        }
        yaml.set("plots", lista);
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(arquivo);
        } catch (IOException e) {
            plugin.getLogger().severe("Não consegui salvar data.yml: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- expurgo

    boolean expurgo() {
        return expurgo;
    }

    void expurgo(boolean valor) {
        expurgo = valor;
        salvar();
    }

    // ---------------------------------------------------------------- terrenos

    Plot plotEm(Location l) {
        for (Plot p : plots) {
            if (p.contem(l)) return p;
        }
        return null;
    }

    Plot sobrepoe(Plot novo) {
        for (Plot p : plots) {
            if (p.cruza(novo)) return p;
        }
        return null;
    }

    void adicionar(Plot plot) {
        plots.add(plot);
        salvar();
    }

    void remover(Plot plot) {
        plots.remove(plot);
        salvar();
    }

    int quantidade(UUID dono) {
        return (int) plots.stream().filter(p -> p.dono().equals(dono)).count();
    }

    long usado(UUID dono) {
        return plots.stream().filter(p -> p.dono().equals(dono)).mapToLong(Plot::area).sum();
    }

    int quota(UUID dono) {
        return plugin.getConfig().getInt("terreno-inicial") + bonus.getOrDefault(dono, 0);
    }

    long disponivel(UUID dono) {
        return quota(dono) - usado(dono);
    }

    int adicionarBonus(UUID dono, int quantidade) {
        bonus.merge(dono, quantidade, Integer::sum);
        salvar();
        return quota(dono);
    }

    // ---------------------------------------------------------------- confianca

    Set<UUID> confiados(UUID dono) {
        return Collections.unmodifiableSet(confiados.getOrDefault(dono, Set.of()));
    }

    boolean confia(UUID dono, UUID alvo) {
        return confiados.getOrDefault(dono, Set.of()).contains(alvo);
    }

    boolean confiar(UUID dono, UUID alvo) {
        boolean novo = confiados.computeIfAbsent(dono, k -> new HashSet<>()).add(alvo);
        if (novo) salvar();
        return novo;
    }

    boolean desconfiar(UUID dono, UUID alvo) {
        Set<UUID> set = confiados.get(dono);
        boolean tirou = set != null && set.remove(alvo);
        if (tirou) salvar();
        return tirou;
    }

    /** Dono, confiado ou quem tem a permissao de bypass. */
    boolean permitido(Player p, Plot plot) {
        return plot.dono().equals(p.getUniqueId()) || confia(plot.dono(), p.getUniqueId())
                || p.hasPermission("terreno.bypass");
    }
}
