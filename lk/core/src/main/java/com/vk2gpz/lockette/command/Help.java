//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/**
 * /lockette help
 */
final class Help extends SubCommand {
	Help(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "help";
	}

	@Override
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		this.plugin.getMessages().sendHelp(sender);
	}
}
