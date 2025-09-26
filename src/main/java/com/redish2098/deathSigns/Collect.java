package com.redish2098;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class Collect implements CommandExecutor {
    public DeathSignsManager deathSignsManager;
    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        if(commandSender.hasPermission("deathsigns.manage")) {
            if (commandSender instanceof Player) {
                if (strings.length == 1) {
                    deathSignsManager.collect((Player) commandSender, UUID.fromString(strings[0]));
                    commandSender.sendMessage("Sign collected");
                } else {
                    commandSender.sendMessage("Too many or too little arguments");
                }
            }
            else {
                commandSender.sendMessage("Must be a player to run this command");
            }
        }

        return true;
    }
}
