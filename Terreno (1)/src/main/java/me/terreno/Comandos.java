package me.terreno;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

final class Comandos implements CommandExecutor, TabCompleter {

    private final Dados dados;
    private final Itens itens;
    private final Expurgo expurgo;

    Comandos(Dados dados, Itens itens, Expurgo expurgo) {
        this.dados = dados;
        this.itens = itens;
        this.expurgo = expurgo;
    }

    static void msg(CommandSender quem, String texto, NamedTextColor cor) {
        quem.sendMessage(Component.text(texto, cor));
    }

    private static void dar(Player p, ItemStack item) {
        p.getInventory().addItem(item).values().forEach(s -> p.getWorld().dropItem(p.getLocation(), s));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String nome = command.getName().toLowerCase(Locale.ROOT);
        if (nome.equals("expurgo")) {
            expurgoComando(sender, args);
            return true;
        }
        if (!(sender instanceof Player player)) {
            msg(sender, "Apenas jogadores podem usar este comando.", NamedTextColor.RED);
            return true;
        }
        switch (nome) {
            case "terreno" -> terreno(player, args);
            case "terrenorelic" -> {
                dar(player, itens.reliquia());
                msg(player, "Você recebeu a Relíquia Invasora.", NamedTextColor.LIGHT_PURPLE);
            }
            case "confiar" -> confianca(player, args, true);
            case "desconfiar" -> confianca(player, args, false);
            default -> { }
        }
        return true;
    }

    // ---------------------------------------------------------------- /terreno

    private void terreno(Player p, String[] args) {
        if (args.length == 0) {
            dar(p, itens.pa());
            msg(p, "Clique com o botão direito em 2 blocos para criar o terreno.", NamedTextColor.YELLOW);
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "info" -> {
                var id = p.getUniqueId();
                msg(p, "Terrenos: " + dados.quantidade(id) + " | Em uso: " + dados.usado(id) + " de "
                        + dados.quota(id) + " blocos | Livres: " + dados.disponivel(id), NamedTextColor.GREEN);
            }
            case "apagar" -> {
                Plot plot = dados.plotEm(p.getLocation());
                if (plot == null) {
                    msg(p, "Você não está dentro de um terreno.", NamedTextColor.RED);
                } else if (!plot.dono().equals(p.getUniqueId()) && !p.hasPermission("terreno.admin")) {
                    msg(p, "Esse terreno não é seu.", NamedTextColor.RED);
                } else {
                    dados.remover(plot);
                    msg(p, "Terreno apagado. " + plot.area() + " blocos devolvidos.", NamedTextColor.YELLOW);
                }
            }
            default -> msg(p, "Use: /terreno, /terreno info ou /terreno apagar", NamedTextColor.RED);
        }
    }

    // ---------------------------------------------------------------- /confiar

    private void confianca(Player p, String[] args, boolean confiar) {
        if (args.length != 1) {
            msg(p, "Use: /" + (confiar ? "confiar" : "desconfiar") + " <jogador>", NamedTextColor.RED);
            return;
        }
        OfflinePlayer alvo = Bukkit.getPlayerExact(args[0]);
        if (alvo == null) alvo = Bukkit.getOfflinePlayerIfCached(args[0]);
        if (alvo == null) {
            msg(p, "Jogador não encontrado (ele precisa já ter entrado no servidor).", NamedTextColor.RED);
            return;
        }
        if (alvo.getUniqueId().equals(p.getUniqueId())) {
            msg(p, "Você já pode mexer nos seus terrenos.", NamedTextColor.RED);
            return;
        }
        String nome = alvo.getName() == null ? args[0] : alvo.getName();
        if (confiar) {
            if (dados.confiar(p.getUniqueId(), alvo.getUniqueId())) {
                msg(p, nome + " agora pode construir nos seus terrenos.", NamedTextColor.GREEN);
            } else {
                msg(p, nome + " já era de confiança.", NamedTextColor.YELLOW);
            }
        } else {
            if (dados.desconfiar(p.getUniqueId(), alvo.getUniqueId())) {
                msg(p, nome + " não pode mais mexer nos seus terrenos.", NamedTextColor.YELLOW);
            } else {
                msg(p, nome + " não estava na sua lista de confiança.", NamedTextColor.RED);
            }
        }
    }

    // ---------------------------------------------------------------- /expurgo

    private void expurgoComando(CommandSender s, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("fim")) {
            if (!dados.expurgo()) {
                msg(s, "Não há expurgo em andamento.", NamedTextColor.RED);
                return;
            }
            expurgo.terminar();
            return;
        }
        if (dados.expurgo()) {
            msg(s, "O expurgo já está rolando. Use /expurgo fim para acabar.", NamedTextColor.RED);
            return;
        }
        expurgo.iniciar();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) return null;
        List<String> opcoes = switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "terreno" -> List.of("info", "apagar");
            case "expurgo" -> List.of("fim");
            default -> null;
        };
        if (opcoes == null) return null; // nomes de jogadores
        return opcoes.stream().filter(o -> o.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
    }
}
