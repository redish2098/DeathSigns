package com.redish2098;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.List;

public class DeathSignsManager implements Listener, CommandExecutor {

    HashMap<UUID, List<ItemStack>> signs = new HashMap<>();
    HashMap<Block, UUID> locations = new HashMap<>();
    HashMap<UUID, UUID> players = new HashMap<>();
    HashMap<UUID, Long> deathTime = new HashMap<>();
    HashMap<UUID, Integer> xpDrops = new HashMap<>();
    DeathSigns plugin;

    List<String> allowedWorlds = new ArrayList<>();
    int timeout = 0;
    int protection_timeout = 0;
    int xp_drop_percentage = 0;

    public DeathSignsManager(DeathSigns p) {
        plugin = p;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        String worldName = event.getEntity().getLocation().getWorld().getName();
        if (allowedWorlds.contains(worldName)) {
            Location loc = event.getEntity().getLocation();
            if (loc.getY() < loc.getWorld().getMinHeight()) {
                loc.setY(loc.getWorld().getMinHeight());
            }

            Block block = loc.getBlock();

            boolean found = true;
            if (loc.getBlock().getType() != Material.AIR) {
                found = false;
                for(int i = 0; i < 200; i++)
                {
                    if(!checkXYZ(loc, i).equals(new Vector(0,0,0))){
                        Location l = new Location(loc.getWorld(),0,0,0);
                        block = loc.add(checkXYZ(loc, i)).getBlock();
                        found = true;
                        break;
                    }
                }
            }


            if (found) {
                if (event.getDrops().size() > 0) {
                    Player player = event.getEntity().getPlayer();
                    UUID signID = UUID.randomUUID();
                    int xpAmount = event.getDroppedExp();
                    event.setDroppedExp(0);

                    signs.put(signID, new ArrayList<>(event.getDrops()));
                    locations.put(block, signID);
                    players.put(signID, player.getUniqueId());
                    deathTime.put(signID, System.currentTimeMillis() / 1000);
                    xpDrops.put(signID, xpAmount);
                    createSign(player.getName(), block);
                    Bukkit.getLogger().info("creating new sign location: " + block.getX() + " " + block.getY() + " " + block.getZ() + " and id: " + signID);

                    event.getDrops().clear();
                }
            }
        }
    }

    private Vector checkXYZ(Location center, int amount) {
        center = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ());
        if (center.add(amount, 0, 0).getBlock().getType().equals(Material.AIR)) {
            return new Vector(amount, 0, 0);
        }
        center = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ());
        if (center.add(-amount, 0, 0).getBlock().getType().equals(Material.AIR)) {
            return new Vector(-amount, 0, 0);
        }
        if(center.getWorld().getMinHeight() < center.getBlockY() && center.getWorld().getMaxHeight() > center.getBlockY()) {
            center = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ());
            if (center.add(0, amount, 0).getBlock().getType().equals(Material.AIR)) {
                return new Vector(0, amount, 0);
            }
            center = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ());
            if (center.add(0, -amount, 0).getBlock().getType().equals(Material.AIR)) {
                return new Vector(0, -amount, 0);
            }
        }
        center = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ());
        if (center.add(0, 0, amount).getBlock().getType().equals(Material.AIR)) {
            return new Vector(0, 0, amount);
        }
        center = new Location(center.getWorld(), center.getX(), center.getY(), center.getZ());
        if (center.add(0, 0, -amount).getBlock().getType().equals(Material.AIR)) {
            return new Vector(0, 0, -amount);
        }
        return new Vector(0,0,0);

    }

    public void createSign(String name, Block block) {
        block.setType(Material.OAK_SIGN);
        Sign sign = (Sign) block.getState();
        sign.setLine(0, "DeathSign");
        sign.setLine(2, name);
        sign.update();
    }

    public void removeSign(UUID signID) {
        players.remove(signID);
        signs.remove(signID);
        deathTime.remove(signID);
        xpDrops.remove(signID);
        for (Block i : locations.keySet()) {
            if (locations.get(i).equals(signID)) {
                i.setType(Material.AIR);
                locations.remove(i);
                break;
            }
        }

    }

    public void check_delete() {
        for (Block block : locations.keySet()) {
            UUID signID = locations.get(block);

            if ((System.currentTimeMillis() / 1000 - deathTime.get(signID)) > timeout) {
                removeSign(signID);
                Bukkit.getLogger().info("losing sign " + signID + ";" + block.getX() + " " + block.getY() + " " + block.getZ());
            }
        }
    }

    private String adminSignClick(UUID signID) {
        String msg = ChatColor.BLUE + "===============Death Sign===============\n" + ChatColor.WHITE;

        msg += "sign id: " + signID + "\n";
        float xpDrop = ((float) xpDrops.get(signID) / 100) * xp_drop_percentage;
        msg += "xp amount: " + xpDrop;
        List<ItemStack> items = signs.get(signID);
        for (ItemStack i : items) {
            if (i != null) {
                msg += "\n" + i.getType() + " × " + i.getAmount();
            }
        }
        return msg;
    }

    public void collect(Player player, UUID signID) {
        HashMap<Integer, ItemStack> response;
        float xpDrop = ((float) xpDrops.get(signID) / 100) * xp_drop_percentage;
        player.giveExp((int) xpDrop);
        xpDrops.remove(signID);
        xpDrops.put(signID, 0);

        List<ItemStack> items = signs.get(signID);
        List<ItemStack> newInv = new ArrayList<>();
        for (ItemStack i : items) {
            if (i != null) {
                response = player.getInventory().addItem(i);
                if (response.size() > 0) {
                    newInv.add(response.get(0));
                }
            }
        }
        if (newInv.size() == 0) {
            removeSign(signID);
        } else {
            signs.remove(signID);
            signs.put(signID, newInv);
        }
    }

    @EventHandler
    public void onSignClick(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();

        boolean admin = event.getPlayer().hasPermission("deathsigns.manage");


        if (event.getAction() == Action.LEFT_CLICK_BLOCK && block.getType() == Material.OAK_SIGN) {
            UUID signID = getUuidByBlock(block);

            if (signID != null && (player.getUniqueId().toString().equals(players.get(signID).toString()) || deathTime.get(signID) + protection_timeout < (System.currentTimeMillis() / 1000))) {
                collect(player, signID);
            }
        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK && block.getType() == Material.OAK_SIGN && admin) {
            UUID signID = getUuidByBlock(block);
            player.sendMessage(adminSignClick(signID));
            TextComponent msg = new TextComponent("[Delete]");
            msg.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/remove-sign " + signID.toString()));
            msg.setColor(ChatColor.RED);
            player.spigot().sendMessage(msg);

            msg = new TextComponent("[Collect]");
            msg.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/collect-sign " + signID.toString()));
            msg.setColor(ChatColor.GREEN);
            player.spigot().sendMessage(msg);

            String s = ChatColor.BLUE + "========================================\n";
            player.sendMessage(s);
        }
    }

    @EventHandler
    public void onBlockBreakEvent(BlockBreakEvent event){
        for (Block b : locations.keySet()) {
            if (event.getBlock().getX() == b.getLocation().getX() &&
                    event.getBlock().getY() == b.getLocation().getY() &&
                    event.getBlock().getZ() == b.getLocation().getZ()) {
                event.setCancelled(true);
                break;
            }
        }
    }

    @EventHandler
    public void onPhysicsEvent(BlockPhysicsEvent event) {
        if (breakCheck(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    public boolean breakCheck(Block block) {
        for (Block b : locations.keySet()) {
            Block target = b.getRelative(BlockFace.DOWN);
            if (target.getX() == block.getLocation().getX() &&
                    target.getY() == block.getLocation().getY() &&
                    target.getZ() == block.getLocation().getZ()) {
                return true;
            }
        }
        return false;
    }

    public UUID getUuidByBlock(Block b) {
        UUID signID = null;
        for (Block i : locations.keySet()) {
            if (b.getLocation().getX() == i.getLocation().getX() &&
                    b.getLocation().getY() == i.getLocation().getY() &&
                    b.getLocation().getZ() == i.getLocation().getZ() &&
                    b.getWorld() == i.getLocation().getWorld()) {
                signID = locations.get(i);
                break;
            }
        }

        return signID;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        if (strings.length > 0 && commandSender.hasPermission("deathsigns.manage")) {
            return onAdminCommand(commandSender, strings[0]);
        }

        List<UUID> signIDs = new ArrayList<>();
        if (commandSender instanceof Player) {
            for (UUID i : players.keySet()) {
                if (players.get(i).toString().equals(((Player) commandSender).getUniqueId().toString())) {
                    signIDs.add(i);
                }
            }

            String returnString = ChatColor.BLUE + "===============Death Signs===============\n" + ChatColor.WHITE;
            ;
            if (signIDs.size() > 0) {
                for (UUID signID : signIDs) {
                    for (Block b : locations.keySet()) {
                        if (locations.get(b) == signID) {
                            Location loc = b.getLocation();
                            String timeLeft = this.plugin.get_string_from_time(deathTime.get(signID) + timeout - System.currentTimeMillis() / 1000L);


                            returnString += loc.getWorld().getName() + ": " + loc.getX() + " " + loc.getY() + " " + loc.getZ() + " --- time left: " + timeLeft + "\n";
                        }
                    }
                }
            } else {
                returnString = "you have no death signs";
            }
            commandSender.sendMessage(returnString);
            return true;
        }
        commandSender.sendMessage("you must be a player to view your own deathsigns");
        return false;

    }

    public boolean onAdminCommand(CommandSender commandSender, String playername) {
        List<UUID> signIDs = new ArrayList<>();

        if(playername.equalsIgnoreCase("*all")) {
            signIDs = players.keySet().stream().toList();
        }
        else{
            OfflinePlayer p = (Player) Bukkit.getOfflinePlayer(playername);
            for (UUID i : players.keySet()) {
                if (players.get(i).toString().equals(p.getUniqueId().toString())) {
                    signIDs.add(i);
                }
            }
        }

        String line = ChatColor.BLUE + "===============Death Signs===============\n" + ChatColor.WHITE;
        List<Object> returnStrings = new ArrayList<Object>();
        if (signIDs.size() > 0) {
            for (UUID signID : signIDs) {
                for (Block b : locations.keySet()) {
                    if (locations.get(b) == signID) {
                        Location loc = b.getLocation();
                        String timeLeft = this.plugin.get_string_from_time(deathTime.get(signID) + timeout - System.currentTimeMillis() / 1000L);
                        line += "User: " +  Bukkit.getOfflinePlayer(players.get(signID)).getName() + ", " + loc.getWorld().getName() + ": " + loc.getX() + " " + loc.getY() + " " + loc.getZ() + ", time left: " + timeLeft + "\n";

                        TextComponent msg = new TextComponent("[Go To sign]");
                        String worldName = loc.getWorld().getName();
                        if(worldName.equals("world")){
                            worldName = "overworld";
                        }
                        else if(worldName.equals("world_the_end")){
                            worldName = "the_end";
                        }
                        else if(worldName.equals("world_nether")){
                            worldName = "the_nether";
                        }

                        msg.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/execute in minecraft:" + worldName + " run tp " + loc.getX() + " " + loc.getY() + " " + loc.getZ()));
                        msg.setColor(ChatColor.GREEN);

                        returnStrings.add(line);
                        returnStrings.add(msg);
                        line = "";
                    }
                }
            }
        } else {
            line = "no death signs";
            returnStrings.add(line);
            line = "";
        }
        for (Object i : returnStrings) {
            if (i instanceof TextComponent) {
                commandSender.spigot().sendMessage((TextComponent) i);
            } else {
                commandSender.sendMessage((String) i);
            }
        }
        return true;
    }
}

