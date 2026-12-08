package de.felix.skywars.listener;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.GameState;
import de.felix.skywars.arena.GameType;
import de.felix.skywars.game.Game;
import de.felix.skywars.game.GameManager;
import de.felix.skywars.game.SWPlayer;
import de.felix.skywars.gui.KitGUI;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class GameListener implements Listener {

    private final SkyWarsPlugin plugin;

    public GameListener(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Game game = plugin.getGameManager().getGame(victim);
        if (game == null || game.getState() != GameState.RUNNING) {
            return;
        }
        Player killer = victim.getKiller();
        game.handleDeath(victim, killer);
        if (killer != null) {
            event.setDeathMessage(plugin.getMessages().raw("game.death", victim.getName(), killer.getName()));
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Game game = plugin.getGameManager().getGame(player);
        if (game == null) {
            return;
        }
        Location spectator = game.getArena().getSpectatorSpawn();
        if (spectator != null) {
            event.setRespawnLocation(spectator);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Game current = plugin.getGameManager().getGame(player);
            if (current != null) {
                SWPlayer swp = current.getSWPlayer(player);
                if (swp != null && !swp.isAlive()) {
                    current.sendToSpectator(player);
                }
            }
        }, 2L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (plugin.getGameManager().isPlaying(event.getPlayer())) {
            plugin.getGameManager().leave(event.getPlayer(), false);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getSettings().isAutoJoin()) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("skywars.use")) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || plugin.getGameManager().isPlaying(player)) {
                return;
            }
            GameManager.JoinResult result = plugin.getGameManager().joinBest(player);
            if (result == GameManager.JoinResult.NO_ARENA) {
                plugin.getMessages().send(player, "general.no-arena");
            }
        }, 20L);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Game game = plugin.getGameManager().getGame(victim);
        if (game == null) {
            return;
        }
        if (game.getState() != GameState.RUNNING) {
            event.setCancelled(true);
            return;
        }
        SWPlayer swp = game.getSWPlayer(victim);
        if (swp == null || swp.isSpectator()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        Player damager = resolveDamager(event.getDamager());
        if (damager == null) {
            return;
        }
        Game game = plugin.getGameManager().getGame(damager);
        if (game == null) {
            return;
        }
        SWPlayer damagerSwp = game.getSWPlayer(damager);
        if (damagerSwp == null || damagerSwp.isSpectator() || game.getState() != GameState.RUNNING) {
            event.setCancelled(true);
            return;
        }
        if (event.getEntity() instanceof Player victim) {
            Game victimGame = plugin.getGameManager().getGame(victim);
            if (victimGame == game) {
                SWPlayer victimSwp = game.getSWPlayer(victim);
                if (victimSwp != null && victimSwp.getTeam() == damagerSwp.getTeam()
                        && game.getArena().getType() == GameType.DUO) {
                    event.setCancelled(true);
                }
            }
        }
    }

    private Player resolveDamager(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Game game = plugin.getGameManager().getGame(player);
        if (game == null) {
            return;
        }
        SWPlayer swp = game.getSWPlayer(player);
        if (swp == null || swp.isSpectator() || game.getState() != GameState.RUNNING
                || !plugin.getSettings().isAllowBlockBreak()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Game game = plugin.getGameManager().getGame(player);
        if (game == null) {
            return;
        }
        SWPlayer swp = game.getSWPlayer(player);
        if (swp == null || swp.isSpectator() || game.getState() != GameState.RUNNING
                || !plugin.getSettings().isAllowBlockPlace()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Game game = plugin.getGameManager().getGame(player);
        if (game == null) {
            return;
        }
        SWPlayer swp = game.getSWPlayer(player);
        if (game.getState() != GameState.RUNNING || swp == null || swp.isSpectator()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Game game = plugin.getGameManager().getGame(event.getPlayer());
        if (game == null) {
            return;
        }
        SWPlayer swp = game.getSWPlayer(event.getPlayer());
        if (game.getState() != GameState.RUNNING || swp == null || swp.isSpectator()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Game game = plugin.getGameManager().getGame(event.getPlayer());
        if (game == null) {
            return;
        }
        SWPlayer swp = game.getSWPlayer(event.getPlayer());
        if (swp == null) {
            if (game.getState() != GameState.RUNNING) {
                event.setCancelled(true);
            }
            return;
        }

        if (game.getState() != GameState.RUNNING && !swp.isSpectator()) {
            if (handleLobbyItem(event, game)) {
                return;
            }
        }

        if (game.getState() != GameState.RUNNING || swp.isSpectator()) {
            event.setCancelled(true);
        }
    }

    private boolean handleLobbyItem(PlayerInteractEvent event, Game game) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return false;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return false;
        }
        ItemStack item = event.getItem();
        if (item == null) {
            return false;
        }
        Player player = event.getPlayer();
        switch (item.getType()) {
            case BARRIER -> {
                event.setCancelled(true);
                plugin.getGameManager().leave(player, true);
                return true;
            }
            case CHEST -> {
                if (!plugin.getSettings().isAllowKits()) {
                    return false;
                }
                event.setCancelled(true);
                new KitGUI(plugin, game, player).open(player);
                return true;
            }
            case WRITTEN_BOOK, WRITABLE_BOOK -> {
                event.setCancelled(true);
                player.openBook(item);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location location = player.getLocation();
        Game game = plugin.getGameManager().getGame(player);
        if (game == null) {
            return;
        }
        int threshold = game.getArena().getVoidY() != 0
                ? game.getArena().getVoidY()
                : plugin.getSettings().getVoidY();
        if (location.getY() >= threshold) {
            return;
        }
        SWPlayer swp = game.getSWPlayer(player);
        if (swp == null) {
            return;
        }
        if (swp.isAlive() && game.getState() == GameState.RUNNING && player.getHealth() > 0) {
            player.setHealth(0);
        } else if (swp.isSpectator()) {
            Location spectator = game.getArena().getSpectatorSpawn();
            if (spectator != null) {
                player.teleport(spectator);
            }
        }
    }
}
