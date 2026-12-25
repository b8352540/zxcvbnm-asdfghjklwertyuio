package me.terreno;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.time.Duration;

/** Durante o expurgo os terrenos deixam de proteger. A barra vermelha fica ate o /expurgo fim. */
final class Expurgo implements Listener {

    private final Dados dados;
    private final BossBar barra = BossBar.bossBar(
            Component.text("EXPURGO - os terrenos não protegem mais!", NamedTextColor.RED, TextDecoration.BOLD),
            1f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);

    Expurgo(Dados dados) {
        this.dados = dados;
    }

    void iniciar() {
        dados.expurgo(true);
        Title titulo = Title.title(
                Component.text("EXPURGO", NamedTextColor.DARK_RED, TextDecoration.BOLD),
                Component.text("Os terrenos não protegem mais!", NamedTextColor.RED),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(5), Duration.ofSeconds(1)));
        Bukkit.broadcast(Component.text("O EXPURGO COMEÇOU! Baús e construções estão liberados.", NamedTextColor.RED,
                TextDecoration.BOLD));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showBossBar(barra);
            p.showTitle(titulo);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1f, 0.7f);
        }
    }

    void terminar() {
        dados.expurgo(false);
        esconder();
        Bukkit.broadcast(Component.text("O expurgo acabou! Os terrenos voltaram a proteger.", NamedTextColor.GREEN));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1f);
        }
    }

    /** Se o servidor reiniciou durante um expurgo, a barra volta. */
    void restaurar() {
        if (dados.expurgo()) Bukkit.getOnlinePlayers().forEach(p -> p.showBossBar(barra));
    }

    void esconder() {
        Bukkit.getOnlinePlayers().forEach(p -> p.hideBossBar(barra));
    }

    @EventHandler
    public void aoEntrar(PlayerJoinEvent event) {
        if (dados.expurgo()) event.getPlayer().showBossBar(barra);
    }
}
