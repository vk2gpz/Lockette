//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.compat;

/**
 * What a block is, as far as Lockette cares, as the server itself reports it (see {@link BlockAccess#getKind}).
 * Knowing this from the game rather than from the block's name means new blocks of a known kind (a new wood, a
 * new metal, a new container) are handled without changes to Lockette.
 */
public enum BlockKind {
	/**
	 * A sign on a wall: what lock signs are.
	 */
	WALL_SIGN,
	/**
	 * A sign on the ground.
	 */
	STANDING_SIGN,
	/**
	 * A hanging sign (on a wall or under a block): never a lock sign.
	 */
	HANGING_SIGN,
	DOOR,
	TRAPDOOR,
	FENCE_GATE,
	/**
	 * A chest that can join another into a double chest.
	 */
	CHEST,
	/**
	 * Any other block with an inventory of its own.
	 */
	INVENTORY,
	/**
	 * Anything else.
	 */
	OTHER
}
