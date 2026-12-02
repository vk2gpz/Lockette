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
import org.jetbrains.annotations.NotNull;

/**
 * /lockette version
 */
final class Version extends SubCommand {
	Version(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "version";
	}

	@Override
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		sender.sendMessage(ChatColor.RED + "Lockette version " + this.plugin.getDescription().getVersion() + " loaded. ("
				+ this.plugin.getBlockAccess().getName() + ")");
	}
}
