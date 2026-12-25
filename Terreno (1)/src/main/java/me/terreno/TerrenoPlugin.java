package me.terreno;

import org.bukkit.plugin.java.JavaPlugin;

public final class TerrenoPlugin extends JavaPlugin {

    private Dados dados;
    private Itens itens;
    private Expurgo expurgo;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dados = new Dados(this);
        dados.carregar();
        itens = new Itens(this);
        itens.registrarReceita();
        expurgo = new Expurgo(dados);
        expurgo.restaurar();

        Comandos comandos = new Comandos(dados, itens, expurgo);
        for (String nome : new String[]{"terreno", "confiar", "desconfiar", "terrenorelic", "expurgo"}) {
            getCommand(nome).setExecutor(comandos);
            getCommand(nome).setTabCompleter(comandos);
        }

        var pm = getServer().getPluginManager();
        pm.registerEvents(new Protecao(dados, itens), this);
        pm.registerEvents(new Selecao(dados, itens), this);
        pm.registerEvents(new Progressao(this, dados), this);
        pm.registerEvents(new Invasao(dados, itens), this);
        pm.registerEvents(expurgo, this);
    }

    @Override
    public void onDisable() {
        if (itens != null) itens.removerReceita();
        if (expurgo != null) expurgo.esconder();
        if (dados != null) dados.salvar();
    }
}
