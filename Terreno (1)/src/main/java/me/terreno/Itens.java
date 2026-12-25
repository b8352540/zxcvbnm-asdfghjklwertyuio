package me.terreno;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;

final class Itens {

    enum Tipo { PA, INVASORA, RELIQUIA }

    private final NamespacedKey chave;
    final NamespacedKey receita;

    Itens(Plugin plugin) {
        this.chave = new NamespacedKey(plugin, "tipo");
        this.receita = new NamespacedKey(plugin, "picareta_invasora");
    }

    // ---------------------------------------------------------------- criacao

    ItemStack pa() {
        return criar(Material.GOLDEN_SHOVEL, "Pá de Terreno", NamedTextColor.YELLOW, Tipo.PA,
                "Botão direito em 2 blocos: cria o terreno",
                "Agachar + botão direito: cancela a seleção");
    }

    ItemStack invasora() {
        return criar(Material.NETHERITE_PICKAXE, "Picareta Invasora", NamedTextColor.RED, Tipo.INVASORA,
                "No inventário: você ignora a proteção dos terrenos",
                "Quebra quando você sai do terreno invadido");
    }

    ItemStack reliquia() {
        return criar(Material.NETHERITE_PICKAXE, "Relíquia Invasora", NamedTextColor.DARK_PURPLE, Tipo.RELIQUIA,
                "No inventário: você ignora a proteção dos terrenos",
                "Permanente: nunca quebra");
    }

    private ItemStack criar(Material material, String nome, NamedTextColor cor, Tipo tipo, String... descricao) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(nome, cor).decoration(TextDecoration.ITALIC, false));
        meta.lore(Arrays.stream(descricao)
                .map(l -> (Component) Component.text(l, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false))
                .toList());
        meta.setEnchantmentGlintOverride(true);
        meta.setUnbreakable(true);
        if (tipo != Tipo.PA) { // as duas picaretas usam a textura do resource pack
            meta.setItemModel(NamespacedKey.fromString("terreno:picareta_invasora"));
        }
        meta.getPersistentDataContainer().set(chave, PersistentDataType.STRING, tipo.name());
        item.setItemMeta(meta);
        return item;
    }

    // ---------------------------------------------------------------- receita

    void registrarReceita() {
        Bukkit.removeRecipe(receita);
        ShapedRecipe r = new ShapedRecipe(receita, invasora());
        r.shape("NNN", " D ", " D "); // barras de netherite no lugar do minerio, diamante no lugar do graveto
        r.setIngredient('N', Material.NETHERITE_INGOT);
        r.setIngredient('D', Material.DIAMOND);
        Bukkit.addRecipe(r);
        Bukkit.getOnlinePlayers().forEach(p -> p.discoverRecipe(receita));
    }

    void removerReceita() {
        Bukkit.removeRecipe(receita);
    }

    // ---------------------------------------------------------------- leitura

    Tipo tipo(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String valor = item.getItemMeta().getPersistentDataContainer().get(chave, PersistentDataType.STRING);
        if (valor == null) return null;
        try {
            return Tipo.valueOf(valor);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    boolean temReliquia(Player p) {
        for (ItemStack item : p.getInventory().getContents()) {
            if (tipo(item) == Tipo.RELIQUIA) return true;
        }
        return false;
    }

    /** Picareta invasora ou relíquia em qualquer lugar do inventario. */
    boolean temInvasor(Player p) {
        for (ItemStack item : p.getInventory().getContents()) {
            Tipo t = tipo(item);
            if (t == Tipo.INVASORA || t == Tipo.RELIQUIA) return true;
        }
        return false;
    }

    /** Gasta uma picareta invasora (nao a relíquia). */
    boolean consumirInvasora(Player p) {
        PlayerInventory inv = p.getInventory();
        ItemStack[] conteudo = inv.getContents();
        for (int i = 0; i < conteudo.length; i++) {
            if (tipo(conteudo[i]) != Tipo.INVASORA) continue;
            if (conteudo[i].getAmount() > 1) {
                conteudo[i].setAmount(conteudo[i].getAmount() - 1);
                inv.setItem(i, conteudo[i]);
            } else {
                inv.setItem(i, null);
            }
            return true;
        }
        return false;
    }
}
