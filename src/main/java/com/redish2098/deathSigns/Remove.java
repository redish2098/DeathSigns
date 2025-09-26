package com.redish2098;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.UUID;

public class Remove implements CommandExecutor{
    public DeathSignsManager deathSignsManager;
    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        if(commandSender.hasPermission("deathsigns.manage")){
            if(strings.length == 1) {
                deathSignsManager.removeSign(UUID.fromString(strings[0]));
                commandSender.sendMessage("Sign removed");
            }
            else{
                commandSender.sendMessage("Too many or too little arguments");
            }
        }

        return true;
    }
}
