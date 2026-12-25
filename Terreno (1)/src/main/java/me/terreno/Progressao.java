package me.terreno;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Mais blocos de terreno por boss e por matar jogadores. */
final class Progressao implements Listener {

    private static final Set<EntityType> BOSSES = Set.of(
            EntityType.WARDEN, EntityType.ELDER_GUARDIAN, EntityType.ENDER_DRAGON, EntityType.WITHER);

    private final Plugin plugin;
    private final Dados dados;
    private final Map<UUID, Set<UUID>> participantes = new HashMap<>(); // boss -> quem bateu nele

    Progressao(Plugin plugin, Dados dados) {
        this.plugin = plugin;
        this.dados = dados;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void aoBater(EntityDamageByEntityEvent event) {
        if (!BOSSES.contains(event.getEntityType())) return;
        Player jogador = Protecao.jogador(event.getDamager());
        if (jogador != null) {
            participantes.computeIfAbsent(event.getEntity().getUniqueId(), k -> new HashSet<>())
                    .add(jogador.getUniqueId());
        }
    }

    @EventHandler
    public void aoMorrer(EntityDeathEvent event) {
        EntityType tipo = event.getEntityType();
        if (!BOSSES.contains(tipo)) return;
        Set<UUID> quem = participantes.remove(event.getEntity().getUniqueId());
        if (quem == null) quem = new HashSet<>();
        Player assassino = event.getEntity().getKiller();
        if (assassino != null) quem.add(assassino.getUniqueId());

        String nome = switch (tipo) {
            case WARDEN -> "o Warden";
            case ELDER_GUARDIAN -> "o Guardião Ancião";
            case ENDER_DRAGON -> "o Ender Dragon";
            default -> "o Wither";
        };
        int bonus = plugin.getConfig().getInt("bonus-boss");
        for (UUID id : quem) dar(id, bonus, "por enfrentar " + nome);
    }

    @EventHandler
    public void aoMatarJogador(PlayerDeathEvent event) {
        Player vitima = event.getEntity();
        Player assassino = vitima.getKiller();
        if (assassino == null || assassino.equals(vitima)) return;
        dar(assassino.getUniqueId(), plugin.getConfig().getInt("bonus-kill"), "por matar " + vitima.getName());
    }

    private void dar(UUID id, int quantidade, String motivo) {
        int total = dados.adicionarBonus(id, quantidade);
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            p.sendMessage(Component.text("+" + quantidade + " blocos de terreno " + motivo
                    + "! Total: " + total + " blocos.", NamedTextColor.GOLD));
        }
    }
}
