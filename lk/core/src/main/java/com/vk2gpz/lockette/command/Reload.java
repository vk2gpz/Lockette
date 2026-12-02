//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * /lockette reload
 */
final class Reload extends SubCommand {
	Reload(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "reload";
	}

	@Override
	String getPermission() {
		return "lockette.admin.reload";
	}

	@Override
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		Lockette lk = this.plugin;
		lk.getLogger().info("Reloading plugin configuration files.");
		lk.getLocketteConfig().reload();
		Player player = (sender instanceof Player) ? (Player) sender : null;
		lk.getMessages().send(player, lk.getLocketteConfig().getBroadcastReloadTarget(), "msg-admin-reload", null, null);
		if (player == null) {
			lk.getMessages().send(sender, "msg-admin-reload");
		}
	}
}
