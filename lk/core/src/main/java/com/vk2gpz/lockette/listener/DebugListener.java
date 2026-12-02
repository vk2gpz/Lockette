//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.listener;

import com.vk2gpz.lockette.Lockette;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Debug key "quick": logs how sign clicks, sign placements and sign edits finally ended, after every plugin
 * (and the server) had its say.
 */
public final class DebugListener implements Listener {
	private final Lockette plugin;

	public DebugListener(Lockette plugin) {
		this.plugin = plugin;
	}

	private static String at(Block b) {
		return b.getType() + " at " + b.getX() + "," + b.getY() + "," + b.getZ();
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onInteract(PlayerInteractEvent event) {
		if (!Lockette.isDebugged("quick") || event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
			return;
		}
		ItemStack item = event.getItem();
		if (item == null || !this.plugin.getMaterials().isSignItem(item.getType())) {
			return;
		}
		Player p = event.getPlayer();
		this.plugin.getLogger().info("[quick] click: " + p.getName() + " (sneaking " + p.isSneaking() + ", hand "
				+ (this.plugin.getBlockAccess().isOffHand(event) ? "off" : "main") + ") on the " + event.getBlockFace()
				+ " face of " + at(event.getClickedBlock()) + " -> cancelled " + event.isCancelled()
				+ ", use block " + event.useInteractedBlock() + ", use item " + event.useItemInHand());
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onPlace(BlockPlaceEvent event) {
		if (!Lockette.isDebugged("quick") || !this.plugin.getMaterials().isSignItem(event.getItemInHand().getType())) {
			return;
		}
		this.plugin.getLogger().info("[quick] place: " + event.getPlayer().getName() + " placed " + at(event.getBlockPlaced())
				+ " against " + at(event.getBlockAgainst()) + " -> cancelled " + event.isCancelled() + ", can build " + event.canBuild());
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onSignChange(SignChangeEvent event) {
		if (!Lockette.isDebugged("quick")) {
			return;
		}
		this.plugin.getLogger().info("[quick] sign text: " + event.getPlayer().getName() + " at " + at(event.getBlock())
				+ " -> cancelled " + event.isCancelled() + ", lines " + java.util.Arrays.toString(event.getLines()));
	}
}
