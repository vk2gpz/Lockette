//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//

package com.vk2gpz.lockette.compat;

import com.vk2gpz.lockette.store.SignStore;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Everything Lockette does with blocks that differs between Minecraft versions.
 * <p>
 * Two implementations: {@code compat.legacy.LegacyBlockAccess} (1.8 - 1.12, data values) and
 * {@code compat.modern.ModernBlockAccess} (1.13+, BlockData). Which kind of block something is
 * (sign, door, chest...) is asked of the server through {@link #getKind} where it can tell, and otherwise decided
 * by name in {@link Materials}.
 */
public interface BlockAccess {
	/**
	 * @return a short name for the log.
	 */
	@NotNull
	String getName();

	/**
	 * @return the direction a wall sign faces (away from the block it hangs on), or null if not a wall sign.
	 */
	@Nullable
	BlockFace getWallSignFacing(@NotNull Block sign);

	/**
	 * Turns the block (a standing or a wall sign) into a wall sign facing the given direction, and writes the lines.
	 *
	 * @return false if it could not be done.
	 */
	boolean setWallSign(@NotNull Block block, @NotNull BlockFace facing, @NotNull String[] lines);

	/**
	 * @return true if the block is the upper half of a door.
	 */
	boolean isUpperHalf(@NotNull Block door);

	/**
	 * @return true if the door, trapdoor or fence gate is open.
	 */
	boolean isOpen(@NotNull Block block);

	/**
	 * Opens or closes a door (both halves), trapdoor or fence gate.
	 */
	void setOpen(@NotNull Block block, boolean open);

	/**
	 * @return the block a trapdoor is hinged on, or null.
	 */
	@Nullable
	Block getTrapDoorAttachedBlock(@NotNull Block trapdoor);

	/**
	 * @return the other half of a double chest, or null.
	 */
	@Nullable
	Block getConnectedChest(@NotNull Block chest);

	/**
	 * @return true if the event is the off-hand copy of an interaction (1.9+).
	 */
	boolean isOffHand(@NotNull PlayerInteractEvent event);

	/**
	 * Plays the sound of the door, trapdoor or fence gate opening or closing.
	 */
	void playToggleSound(@NotNull Block block, boolean open);

	/**
	 * @return the block whose inventory this is (any half of a double chest), or null if it is not a block's.
	 */
	@Nullable
	Block getInventoryBlock(@NotNull Inventory inventory);

	/**
	 * @return a store that keeps the owners' UUIDs on the signs themselves, or null if this version has none
	 * (then Lockette keeps them in a file).
	 */
	@Nullable
	SignStore createSignStore(@NotNull Plugin plugin);

	/**
	 * Asks the server what kind of block a material is. Called once for every material when Lockette starts.
	 *
	 * @return the kind, or null if this version cannot tell (then the material's name decides)
	 */
	@Nullable
	default BlockKind getKind(@NotNull Material material) {
		return null;
	}

	/**
	 * @param tag a block tag, such as {@code minecraft:wooden_shelves} or {@code wooden_shelves}
	 * @return the blocks in the tag, or null if there is no such tag or this version has no tags
	 */
	@Nullable
	default Set<Material> getTagged(@NotNull String tag) {
		return null;
	}
}
