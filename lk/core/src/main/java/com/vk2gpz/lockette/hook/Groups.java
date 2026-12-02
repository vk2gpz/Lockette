//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.hook;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Group membership for [group] lines on signs: Vault's permission groups when Vault and a permission plugin
 * are present, and the permission {@code lockette.group.<name>} in any case.
 */
public final class Groups {
	private static volatile boolean vaultChecked;
	private static volatile VaultGroups vault;

	private Groups() {
	}

	public static boolean inGroup(@NotNull Player player, @NotNull String group) {
		if (group.isEmpty()) {
			return false;
		}
		if (player.hasPermission("lockette.group." + group.toLowerCase())) {
			return true;
		}
		VaultGroups v = getVault();
		return v != null && v.inGroup(player, group);
	}

	private static VaultGroups getVault() {
		if (!vaultChecked) {
			if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
				vaultChecked = true;
				return null;
			}
			try {
				VaultGroups v = new VaultGroups();
				if (v.isReady()) {
					vault = v;
					vaultChecked = true;
				}
				// else: the permission plugin may register its provider later; look again next time
			} catch (Throwable t) {
				vaultChecked = true;
			}
		}
		return vault;
	}

	/**
	 * Looks for the Vault permission provider again, e.g. after a reload.
	 */
	public static void reset() {
		vault = null;
		vaultChecked = false;
	}
}
