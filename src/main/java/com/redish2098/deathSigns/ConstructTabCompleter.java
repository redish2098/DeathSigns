package com.redish2098;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class ConstructTabCompleter implements TabCompleter{
    @Override
    public List<String> onTabComplete(CommandSender commandSender, Command command, String s, String[] strings) {
        List<String> list = new ArrayList<>();
        if(command.getName().equals("deathsigns")){
            list.add("*all");
            for(Player p: Bukkit.getOnlinePlayers()){
                list.add(p.getName());
            }
        }
        return list;
    }
}
