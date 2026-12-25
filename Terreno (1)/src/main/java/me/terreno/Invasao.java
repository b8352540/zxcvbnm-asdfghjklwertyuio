package me.terreno;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/** Aviso ao entrar em terreno, quebra da picareta ao sair e regras de craft. */
final class Invasao implements Listener {

    private final Dados dados;
    private final Itens itens;

    Invasao(Dados dados, Itens itens) {
        this.dados = dados;
        this.itens = itens;
    }

    @EventHandler
    public void aoMover(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) return;
        transicao(event.getPlayer(), event.getFrom(), event.getTo());
    }

    @EventHandler
    public void aoTeleportar(PlayerTeleportEvent event) {
        transicao(event.getPlayer(), event.getFrom(), event.getTo());
    }

    private void transicao(Player p, Location de, Location para) {
        if (para == null || dados.expurgo()) return;
        Plot a = dados.plotEm(de);
        Plot b = dados.plotEm(para);
        if (Objects.equals(a, b)) return;

        if (b != null) {
            p.sendActionBar(Component.text("Terreno de " + Dados.nome(b.dono()),
                    dados.permitido(p, b) ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
        }
        // saiu de um terreno que nao e seu: a picareta invasora quebra (a relíquia nao)
        if (a != null && !dados.permitido(p, a) && !itens.temReliquia(p) && itens.consumirInvasora(p)) {
            p.playSound(p.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
            p.sendMessage(Component.text("Sua Picareta Invasora quebrou!", NamedTextColor.RED));
        }
    }

    @EventHandler
    public void aoEntrar(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipe(itens.receita);
    }

    @EventHandler
    public void aoCraftar(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (itens.tipo(item) != null) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }
}
