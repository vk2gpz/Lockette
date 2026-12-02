//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.logging.Level;

/**
 * Asks the protection plugins whether a player may build at a block, with a {@link LocketteBuildCheckEvent}.
 */
public final class BuildCheck {
	private static volatile boolean broken;

	private BuildCheck() {
	}

	public static boolean canBuild(@NotNull Plugin plugin, @NotNull Player player, @NotNull Block block) {
		if (broken) {
			return true;
		}
		try {
			LocketteBuildCheckEvent event = new LocketteBuildCheckEvent(block, player);
			Bukkit.getPluginManager().callEvent(event);
			return !event.isCancelled() && event.canBuild();
		} catch (LinkageError e) {
			// this server version has no such BlockPlaceEvent constructor
			broken = true;
			plugin.getLogger().log(Level.WARNING, "The build permission check does not work on this server version, and is turned off.", e);
			return true;
		}
	}
}
