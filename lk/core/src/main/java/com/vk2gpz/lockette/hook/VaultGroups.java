//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.hook;

import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Only loaded when Vault is installed.
 */
final class VaultGroups {
	private final Permission permission;

	VaultGroups() {
		RegisteredServiceProvider<Permission> rsp = Bukkit.getServicesManager().getRegistration(Permission.class);
		this.permission = (rsp == null) ? null : rsp.getProvider();
	}

	boolean isReady() {
		return this.permission != null && this.permission.hasGroupSupport();
	}

	boolean inGroup(Player player, String group) {
		try {
			return this.permission.playerInGroup(player, group);
		} catch (Throwable t) {
			return false;
		}
	}
}
