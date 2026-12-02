//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * /lockette (alias /lock): edit, fix, reload, version, debug, help.
 */
public final class LocketteCommand implements TabExecutor {
	private final Lockette plugin;
	private final List<SubCommand> commands;

	public LocketteCommand(Lockette plugin) {
		this.plugin = plugin;
		this.commands = Arrays.asList(new Edit(plugin), new Fix(plugin), new Quick(plugin), new Info(plugin), new Reload(plugin), new Version(plugin),
				new Debug(plugin), new Help(plugin));
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
		if (args.length == 0) {
			this.plugin.getMessages().sendHelp(sender);
			return true;
		}
		for (SubCommand sub : this.commands) {
			if (sub.matches(args)) {
				if (sub.canPerform(sender)) {
					sub.execute(sender, args);
				} else {
					sender.sendMessage(ChatColor.RED + "[Lockette] You don't have permission to do that.");
				}
				return true;
			}
		}
		this.plugin.getMessages().sendHelp(sender);
		return true;
	}

	@Override
	public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
		if (args.length == 1) {
			List<String> names = new ArrayList<>();
			for (SubCommand sub : this.commands) {
				if (sub.canPerform(sender)) {
					names.add(sub.getName());
				}
			}
			List<String> completions = new ArrayList<>();
			StringUtil.copyPartialMatches(args[0], names, completions);
			Collections.sort(completions);
			return completions;
		}
		if (args.length > 1) {
			for (SubCommand sub : this.commands) {
				if (sub.matches(args) && sub.canPerform(sender)) {
					return sub.tabComplete(sender, args);
				}
			}
		}
		return Collections.emptyList();
	}
}
