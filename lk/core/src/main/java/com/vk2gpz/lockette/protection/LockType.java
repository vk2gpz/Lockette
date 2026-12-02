//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import org.jetbrains.annotations.NotNull;

/**
 * The kinds of blocks Lockette can lock. Each has its own permission nodes:
 * {@code lockette.user.create.<node>} and {@code lockette.admin.create.<node>}.
 */
public enum LockType {
	CHEST("chest", true),
	BARREL("barrel", true),
	SHULKERBOX("shulkerbox", true),
	FURNACE("furnace", true),
	DISPENSER("dispenser", true),
	DROPPER("dropper", true),
	HOPPER("hopper", true),
	BREWINGSTAND("brewingstand", true),
	CUSTOM("custom", true),
	TRAPDOOR("trapdoor", false),
	/**
	 * Doors and fence gates.
	 */
	DOOR("door", false);

	private final String node;
	private final boolean container;

	LockType(String node, boolean container) {
		this.node = node;
		this.container = container;
	}

	/**
	 * @return true for blocks locked by a sign on the block itself (everything but doors and trapdoors).
	 */
	public boolean isContainer() {
		return this.container;
	}

	@NotNull
	public String getUserPermission() {
		return "lockette.user.create." + this.node;
	}

	@NotNull
	public String getAdminPermission() {
		return "lockette.admin.create." + this.node;
	}
}
