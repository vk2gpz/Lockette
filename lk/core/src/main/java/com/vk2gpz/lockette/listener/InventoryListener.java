//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.listener;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.protection.AccessResolver;
import com.vk2gpz.lockette.protection.Protection;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.inventory.Inventory;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/**
 * Hoppers, droppers and hopper minecarts (enable-hopper-blocking): items only move between containers of the same
 * owner, or that are not locked (or list [Everyone]).
 */
public final class InventoryListener implements Listener {
	private final Lockette plugin;

	public InventoryListener(Lockette plugin) {
		this.plugin = plugin;
	}

	private Lockette lk() {
		return this.plugin;
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onMoveItem(InventoryMoveItemEvent event) {
		Lockette lk = lk();
		if (!lk.getLocketteConfig().isHopperBlocking()) {
			return;
		}
		UUID from = owner(lk, event.getSource());
		UUID to = owner(lk, event.getDestination());
		if (!Objects.equals(from, to)) {
			event.setCancelled(true);
		}
	}

	/**
	 * @return the owner of a locked container, or null for anything else (not a block, not locked, [Everyone]).
	 */
	private static UUID owner(Lockette lk, Inventory inventory) {
		Block block = lk.getBlockAccess().getInventoryBlock(inventory);
		if (block == null || !lk.getMaterials().isContainer(block)) {
			return null;
		}
		return lk.getOwnerCache().get(block, b -> {
			Protection p = lk.getFinder().find(b);
			if (p == null) {
				return null;
			}
			AccessResolver r = lk.getResolver();
			if (r.isEveryone(p)) {
				return null;
			}
			UUID uuid = r.getOwner(p);
			// an owner whose UUID is unknown still owns it: stand in a UUID made from the name
			return (uuid != null) ? uuid
					: UUID.nameUUIDFromBytes(("Lockette:" + r.getOwnerName(p).toLowerCase()).getBytes(StandardCharsets.UTF_8));
		});
	}
}
