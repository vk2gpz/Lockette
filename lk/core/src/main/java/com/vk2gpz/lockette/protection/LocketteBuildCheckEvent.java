//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.jetbrains.annotations.NotNull;

/**
 * A pretend block placement that Lockette fires to ask region / claim plugins (WorldGuard, GriefPrevention,
 * Towny...) whether a player may build at a block before locking it. Nothing is placed. Plugins that log or react
 * to placements can recognize and skip it by this class.
 */
public class LocketteBuildCheckEvent extends BlockPlaceEvent {
	@SuppressWarnings("deprecation")
	public LocketteBuildCheckEvent(@NotNull Block block, @NotNull Player player) {
		super(block, block.getState(), block, player.getItemInHand(), player, true);
	}
}
