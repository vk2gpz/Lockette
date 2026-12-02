//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.LocketteConfig;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * /lockette quick [on|off] - turns quick protect (placing a sign locks the block) on or off for oneself;
 * without on / off it is toggled.
 */
final class Quick extends SubCommand {
	Quick(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "quick";
	}

	@Override
	String getPermission() {
		return "lockette.quick";
	}

	@Override
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage("[Lockette] Only players can use this command.");
			return;
		}
		Player player = (Player) sender;
		Lockette lk = this.plugin;
		LocketteConfig config = lk.getLocketteConfig();
		if (!config.isQuickProtect()) {
			lk.getMessages().send(player, "msg-quick-disabled");
			return;
		}
		boolean on;
		if (args.length >= 2 && args[1].equalsIgnoreCase("on")) {
			on = true;
		} else if (args.length >= 2 && args[1].equalsIgnoreCase("off")) {
			on = false;
		} else {
			on = !lk.getQuickProtectPrefs().isOn(player.getUniqueId(), config.isQuickProtectDefault());
		}
		lk.getQuickProtectPrefs().set(player.getUniqueId(), on);
		lk.getMessages().send(player, on ? "msg-quick-on" : "msg-quick-off");
	}

	@NotNull
	@Override
	List<String> tabComplete(@NotNull CommandSender sender, @NotNull String[] args) {
		List<String> completions = new ArrayList<>();
		if (args.length == 2) {
			StringUtil.copyPartialMatches(args[1], Arrays.asList("on", "off"), completions);
		}
		return completions;
	}
}
