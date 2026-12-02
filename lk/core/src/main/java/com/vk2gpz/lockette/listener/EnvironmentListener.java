//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.listener;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.protection.ProtectionFinder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.world.StructureGrowEvent;

import java.util.Iterator;
import java.util.List;

/**
 * Explosions, growing trees, and mobs that break blocks (zombies breaking doors, withers, ravagers...).
 */
public final class EnvironmentListener implements Listener {
	private final Lockette plugin;

	public EnvironmentListener(Lockette plugin) {
		this.plugin = plugin;
	}

	private Lockette lk() {
		return this.plugin;
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onEntityExplode(EntityExplodeEvent event) {
		spare(event.blockList());
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBlockExplode(BlockExplodeEvent event) {
		spare(event.blockList());
	}

	/**
	 * Takes locked blocks (and, with explosion-protection-all, every container) out of an explosion.
	 */
	private void spare(List<Block> blocks) {
		Lockette lk = lk();
		ProtectionFinder finder = lk.getFinder();
		boolean all = lk.getLocketteConfig().isExplosionProtectionAll();
		Iterator<Block> it = blocks.iterator();
		while (it.hasNext()) {
			Block b = it.next();
			if ((all && lk.getMaterials().isContainer(b)) || finder.isProtected(b)) {
				it.remove();
			}
		}
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onStructureGrow(StructureGrowEvent event) {
		ProtectionFinder finder = lk().getFinder();
		for (BlockState state : event.getBlocks()) {
			if (finder.isProtected(state.getBlock())) {
				event.setCancelled(true);
				return;
			}
		}
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onEntityChangeBlock(EntityChangeBlockEvent event) {
		if (event.getEntity() instanceof Player || event.getEntity() instanceof FallingBlock) {
			return;
		}
		if (lk().getFinder().isProtected(event.getBlock())) {
			event.setCancelled(true);
		}
	}
}
