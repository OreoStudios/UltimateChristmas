package fr.elias.ultimateChristmas.modules.cosmetics.infra;

import fr.elias.ultimateChristmas.core.item.Keys;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;

/** Generated wardrobe items belong exclusively in a player's head slot. */
public final class WardrobeGuard implements Listener {
    private final Consumer<Player> onDeath;

    public WardrobeGuard(Consumer<Player> onDeath) {
        this.onDeath = onDeath;
    }

    public static String id(ItemStack item) {
        return item == null || !item.hasItemMeta() ? null
                : Keys.getString(item.getItemMeta().getPersistentDataContainer(), Keys.cosmeticId());
    }

    public static boolean generated(ItemStack item) { return id(item) != null; }

    /** Remove old leaked items, not ordinary helmets or shop items with the same name. */
    public static void purge(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getStorageContents().length; i++) {
            if (generated(inv.getItem(i))) inv.setItem(i, null);
        }
        if (generated(inv.getItemInOffHand())) inv.setItemInOffHand(null);
        if (generated(inv.getChestplate())) inv.setChestplate(null);
        if (generated(inv.getLeggings())) inv.setLeggings(null);
        if (generated(inv.getBoots())) inv.setBoots(null);
        if (generated(player.getItemOnCursor())) player.setItemOnCursor(null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void click(InventoryClickEvent e) {
        // UltimateChristmas menu clicks have already been cancelled and routed
        // by MenuManager at HIGH; never interfere with its action callbacks.
        if (generated(e.getCurrentItem()) || generated(e.getCursor())
                || (e.getWhoClicked() instanceof Player p
                    && ((e.getHotbarButton() >= 0
                        && generated(p.getInventory().getItem(e.getHotbarButton())))
                        || (e.getClick() == org.bukkit.event.inventory.ClickType.SWAP_OFFHAND
                            && generated(p.getInventory().getItemInOffHand()))))) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void drag(InventoryDragEvent e) {
        if (generated(e.getOldCursor())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void drop(PlayerDropItemEvent e) {
        if (generated(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void spawn(ItemSpawnEvent e) {
        if (generated(e.getEntity().getItemStack())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void pickup(EntityPickupItemEvent e) {
        if (generated(e.getItem().getItemStack())) {
            e.setCancelled(true);
            e.getItem().remove();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void move(InventoryMoveItemEvent e) {
        if (generated(e.getItem())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void place(BlockPlaceEvent e) {
        if (generated(e.getItemInHand())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void interact(PlayerInteractEvent e) {
        if (generated(e.getItem())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void interactEntity(PlayerInteractEntityEvent e) {
        if (generated(e.getPlayer().getInventory().getItem(e.getHand()))) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void swap(PlayerSwapHandItemsEvent e) {
        if (generated(e.getMainHandItem()) || generated(e.getOffHandItem())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void death(PlayerDeathEvent e) {
        e.getDrops().removeIf(WardrobeGuard::generated);
        if (!e.getKeepInventory()) onDeath.accept(e.getEntity());
        else purge(e.getEntity());
    }

    @EventHandler
    public void join(PlayerJoinEvent e) { purge(e.getPlayer()); }
}
