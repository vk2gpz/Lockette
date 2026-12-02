//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * /lockette debug [on|off] [key,key...] - shows or switches the debug output (all keys if none are given).
 */
final class Debug extends SubCommand {
	Debug(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "debug";
	}

	@Override
	String getPermission() {
		return "lockette.admin.debug";
	}

	@Override
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		if (args.length < 2) {
			sender.sendMessage(ChatColor.GOLD + "[Lockette] debug keys: " + Lockette.DEBUG_KEYS + ", on: " + Lockette.getDebugged());
			return;
		}
		boolean on;
		if (args[1].equalsIgnoreCase("on")) {
			on = true;
		} else if (args[1].equalsIgnoreCase("off")) {
			on = false;
		} else {
			sender.sendMessage(ChatColor.RED + "[Lockette] /lockette debug [on|off] [key,key...]");
			return;
		}
		List<String> keys = (args.length < 3) ? Lockette.DEBUG_KEYS : Arrays.asList(args[2].split(","));
		for (String key : keys) {
			if (Lockette.DEBUG_KEYS.contains(key)) {
				Lockette.setDebugged(key, on);
			} else {
				sender.sendMessage(ChatColor.RED + "[Lockette] unknown debug key: " + key);
			}
		}
		sender.sendMessage(ChatColor.GOLD + "[Lockette] debug on: " + Lockette.getDebugged());
	}

	@NotNull
	@Override
	List<String> tabComplete(@NotNull CommandSender sender, @NotNull String[] args) {
		List<String> completions = new ArrayList<>();
		if (args.length == 2) {
			StringUtil.copyPartialMatches(args[1], Arrays.asList("on", "off"), completions);
		} else if (args.length == 3) {
			StringUtil.copyPartialMatches(args[2], Lockette.DEBUG_KEYS, completions);
		}
		return completions;
	}
}
