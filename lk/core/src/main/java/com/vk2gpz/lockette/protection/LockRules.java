//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.LocketteConfig;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Who may lock what, and the admin overrides.
 */
public final class LockRules {
	/**
	 * Fills *** in msg-error-zone (the region plugin that said no is not known).
	 */
	public static final String ZONE_OWNER = "another plugin";

	private LockRules() {
	}

	/**
	 * @return null if the player may lock the block, else the strings key of the reason
	 * (msg-error-permission or msg-error-zone).
	 */
	@Nullable
	public static String checkCreate(@NotNull Lockette plugin, @NotNull Player player, @NotNull LockType type, @NotNull Block block) {
		LocketteConfig config = plugin.getLocketteConfig();
		if (config.isUsePermissions() && !player.hasPermission(type.getUserPermission())) {
			return "msg-error-permission";
		}
		if (config.isBuildCheck() && !BuildCheck.canBuild(plugin, player, block)) {
			return "msg-error-zone";
		}
		return null;
	}

	public static boolean canAdminBreak(@NotNull Lockette plugin, @NotNull Player player) {
		return plugin.getLocketteConfig().isAdminBreak() && player.hasPermission("lockette.admin.break");
	}

	public static boolean canAdminBypass(@NotNull Lockette plugin, @NotNull Player player) {
		return plugin.getLocketteConfig().isAdminBypass() && player.hasPermission("lockette.admin.bypass");
	}

	public static boolean canAdminSnoop(@NotNull Lockette plugin, @NotNull Player player) {
		return plugin.getLocketteConfig().isAdminSnoop() && player.hasPermission("lockette.admin.snoop");
	}
}
