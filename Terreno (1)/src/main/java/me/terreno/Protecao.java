package me.terreno;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Ravager;
import org.bukkit.entity.Silverfish;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.world.StructureGrowEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Impede que quem nao e dono, confiado ou invasor mexa nos terrenos. Durante o expurgo nada e protegido. */
final class Protecao implements Listener {

    private final Dados dados;
    private final Itens itens;
    private final Map<UUID, Long> ultimoAviso = new HashMap<>();

    Protecao(Dados dados, Itens itens) {
        this.dados = dados;
        this.itens = itens;
    }

    /** O jogador por tras da entidade (ele mesmo ou quem atirou o projetil). */
    static Player jogador(Entity entidade) {
        if (entidade instanceof Player p) return p;
        if (entidade instanceof Projectile proj && proj.getShooter() instanceof Player atirador) return atirador;
        return null;
    }

    private Plot protegido(Location l) {
        return dados.expurgo() ? null : dados.plotEm(l);
    }

    private UUID donoDe(Location l) {
        Plot plot = protegido(l);
        return plot == null ? null : plot.dono();
    }

    private boolean pode(Player p, Location l) {
        Plot plot = protegido(l);
        if (plot == null || dados.permitido(p, plot) || itens.temInvasor(p)) return true;
        long agora = System.currentTimeMillis();
        if (agora - ultimoAviso.getOrDefault(p.getUniqueId(), 0L) > 1000) {
            ultimoAviso.put(p.getUniqueId(), agora);
            p.sendActionBar(Component.text("Terreno de " + Dados.nome(plot.dono()) + ": você só pode andar aqui.",
                    NamedTextColor.RED));
        }
        return false;
    }

    // ---------------------------------------------------------------- jogadores

    @EventHandler(ignoreCancelled = true)
    public void aoQuebrar(BlockBreakEvent e) {
        if (!pode(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoColocar(BlockPlaceEvent e) {
        if (!pode(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true);
    }

    // baus, portas, botoes, alavancas, placas de pressao, plantacao...
    @EventHandler(ignoreCancelled = true)
    public void aoInteragir(PlayerInteractEvent e) {
        Block b = e.getClickedBlock();
        if (b != null && !pode(e.getPlayer(), b.getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoBaldeEsvaziar(PlayerBucketEmptyEvent e) {
        if (!pode(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoBaldeEncher(PlayerBucketFillEvent e) {
        if (!pode(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoInteragirEntidade(PlayerInteractEntityEvent e) {
        if (!pode(e.getPlayer(), e.getRightClicked().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoInteragirEntidadeEm(PlayerInteractAtEntityEvent e) {
        if (!pode(e.getPlayer(), e.getRightClicked().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoMexerSuporte(PlayerArmorStandManipulateEvent e) {
        if (!pode(e.getPlayer(), e.getRightClicked().getLocation())) e.setCancelled(true);
    }

    // animais, suportes de armadura, molduras... (monstros podem ser atacados)
    @EventHandler(ignoreCancelled = true)
    public void aoBater(EntityDamageByEntityEvent e) {
        if (e.getEntity() instanceof Player || e.getEntity() instanceof Enemy) return;
        Player j = jogador(e.getDamager());
        if (j != null && !pode(j, e.getEntity().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoQuebrarQuadro(HangingBreakByEntityEvent e) {
        Player j = jogador(e.getRemover());
        if (j != null) {
            if (!pode(j, e.getEntity().getLocation())) e.setCancelled(true);
        } else if (protegido(e.getEntity().getLocation()) != null) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void aoColocarQuadro(HangingPlaceEvent e) {
        Player p = e.getPlayer();
        if (p != null && !pode(p, e.getEntity().getLocation())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoDestruirVeiculo(VehicleDestroyEvent e) {
        Player j = e.getAttacker() == null ? null : jogador(e.getAttacker());
        if (j != null && !pode(j, e.getVehicle().getLocation())) e.setCancelled(true);
    }

    // ---------------------------------------------------------------- mundo

    @EventHandler(ignoreCancelled = true)
    public void aoExplodir(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> protegido(b.getLocation()) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoExplodirBloco(BlockExplodeEvent e) {
        e.blockList().removeIf(b -> protegido(b.getLocation()) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoQueimar(BlockBurnEvent e) {
        if (protegido(e.getBlock().getLocation()) != null) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoAcender(BlockIgniteEvent e) {
        Player j = e.getPlayer();
        if (j != null) {
            if (!pode(j, e.getBlock().getLocation())) e.setCancelled(true);
        } else if (protegido(e.getBlock().getLocation()) != null) {
            e.setCancelled(true);
        }
    }

    // agua e lava vindo de fora
    @EventHandler(ignoreCancelled = true)
    public void aoFluir(BlockFromToEvent e) {
        UUID destino = donoDe(e.getToBlock().getLocation());
        if (destino != null && !destino.equals(donoDe(e.getBlock().getLocation()))) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoDispensar(BlockDispenseEvent e) {
        if (!(e.getBlock().getBlockData() instanceof Directional d)) return;
        UUID destino = donoDe(e.getBlock().getRelative(d.getFacing()).getLocation());
        if (destino != null && !destino.equals(donoDe(e.getBlock().getLocation()))) e.setCancelled(true);
    }

    // funis de fora puxando de baus do terreno
    @EventHandler(ignoreCancelled = true)
    public void aoMoverItem(InventoryMoveItemEvent e) {
        Location origem = e.getSource().getLocation();
        Location destino = e.getDestination().getLocation();
        if (origem == null || destino == null) return;
        if (!Objects.equals(donoDe(origem), donoDe(destino))) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoEmpurrar(BlockPistonExtendEvent e) {
        UUID dono = donoDe(e.getBlock().getLocation());
        boolean ok = pistaoOk(dono, e.getBlocks(), e.getDirection())
                && Objects.equals(donoDe(e.getBlock().getRelative(e.getDirection()).getLocation()), dono);
        if (!ok) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoPuxar(BlockPistonRetractEvent e) {
        UUID dono = donoDe(e.getBlock().getLocation());
        if (!pistaoOk(dono, e.getBlocks(), e.getDirection().getOppositeFace())) e.setCancelled(true);
    }

    private boolean pistaoOk(UUID dono, List<Block> blocos, BlockFace mover) {
        for (Block b : blocos) {
            if (!Objects.equals(donoDe(b.getLocation()), dono)) return false;
            if (!Objects.equals(donoDe(b.getRelative(mover).getLocation()), dono)) return false;
        }
        return true;
    }

    // endermen, wither, ravager, silverfish, zumbis quebrando porta e mobs pisando em plantacao
    @EventHandler(ignoreCancelled = true)
    public void aoMudarBloco(EntityChangeBlockEvent e) {
        if (e.getEntity() instanceof FallingBlock) return;
        Location local = e.getBlock().getLocation();
        Player j = jogador(e.getEntity());
        if (j != null) {
            if (!pode(j, local)) e.setCancelled(true);
            return;
        }
        boolean destrutivo = e.getEntity() instanceof Enderman || e.getEntity() instanceof Wither
                || e.getEntity() instanceof Ravager || e.getEntity() instanceof Silverfish
                || e.getEntity() instanceof Zombie || e.getBlock().getType() == Material.FARMLAND;
        if (destrutivo && protegido(local) != null) e.setCancelled(true);
    }

    // arvores e cogumelos crescendo para dentro de outro terreno
    @EventHandler(ignoreCancelled = true)
    public void aoCrescer(StructureGrowEvent e) {
        UUID dono = donoDe(e.getLocation());
        e.getBlocks().removeIf(s -> !Objects.equals(donoDe(s.getLocation()), dono));
    }
}
