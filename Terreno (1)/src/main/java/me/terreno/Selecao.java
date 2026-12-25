package me.terreno;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A pa que cria terrenos. */
final class Selecao implements Listener {

    private final Dados dados;
    private final Itens itens;
    private final Map<UUID, Location> primeiro = new HashMap<>();

    Selecao(Dados dados, Itens itens) {
        this.dados = dados;
        this.itens = itens;
    }

    // LOWEST: a pa funciona mesmo clicando dentro do terreno de outra pessoa
    @EventHandler(priority = EventPriority.LOWEST)
    public void aoClicar(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (itens.tipo(event.getItem()) != Itens.Tipo.PA) return;
        Action acao = event.getAction();
        if (acao != Action.RIGHT_CLICK_BLOCK && acao != Action.RIGHT_CLICK_AIR) return;
        event.setCancelled(true); // nao cria caminho de terra

        Player p = event.getPlayer();
        UUID id = p.getUniqueId();
        if (p.isSneaking()) {
            primeiro.remove(id);
            Comandos.msg(p, "Seleção cancelada.", NamedTextColor.YELLOW);
            return;
        }
        Block bloco = event.getClickedBlock();
        if (bloco == null) return;

        if (dados.expurgo()) {
            Comandos.msg(p, "Não dá para criar terrenos durante o expurgo.", NamedTextColor.RED);
            return;
        }
        Location a = primeiro.get(id);
        if (a == null || !a.getWorld().equals(bloco.getWorld())) {
            primeiro.put(id, bloco.getLocation());
            Comandos.msg(p, "Ponto 1 marcado. Clique no ponto 2.", NamedTextColor.YELLOW);
            return;
        }

        Plot novo = new Plot(id, bloco.getWorld().getName(),
                Math.min(a.getBlockX(), bloco.getX()), Math.max(a.getBlockX(), bloco.getX()),
                Math.min(a.getBlockZ(), bloco.getZ()), Math.max(a.getBlockZ(), bloco.getZ()));

        long livre = dados.disponivel(id);
        if (novo.area() > livre) {
            Comandos.msg(p, "Esse terreno tem " + novo.area() + " blocos, mas você só tem " + livre
                    + " livres. Escolha outro ponto 2 ou use /terreno apagar em um terreno antigo.", NamedTextColor.RED);
            return;
        }
        Plot outro = dados.sobrepoe(novo);
        if (outro != null) {
            Comandos.msg(p, "Esse terreno encosta no terreno de " + Dados.nome(outro.dono()) + ".", NamedTextColor.RED);
            return;
        }
        dados.adicionar(novo);
        primeiro.remove(id);
        Comandos.msg(p, "Terreno criado! " + novo.area() + " blocos (" + (novo.x2() - novo.x1() + 1) + "x"
                + (novo.z2() - novo.z1() + 1) + "). Livres: " + dados.disponivel(id), NamedTextColor.GREEN);
    }

    @EventHandler
    public void aoSair(PlayerQuitEvent event) {
        primeiro.remove(event.getPlayer().getUniqueId());
    }
}
