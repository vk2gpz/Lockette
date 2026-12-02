//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.LocketteConfig;
import com.vk2gpz.lockette.compat.BlockAccess;
import com.vk2gpz.lockette.compat.Materials;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds the signs that lock a block.
 * <p>
 * A lock is a [Private] sign (plus any [More Users] signs) hanging on one of the "holder" blocks of what it locks:
 * <ul>
 *   <li>a container: the container itself, or either half of a double chest;</li>
 *   <li>a door or fence gate: the door (either half), the block above or below it, and the same for a door
 *       right next to it (double doors);</li>
 *   <li>a trapdoor: the block it is hinged on.</li>
 * </ul>
 * Blocks next to a locked door or trapdoor (above, below, the hinge block) are protected with it, since breaking
 * them would break the door or drop the sign.
 */
public final class ProtectionFinder {
	static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
	private static final int MAX_COLUMN = 8;

	private final Lockette plugin;

	public ProtectionFinder(@NotNull Lockette plugin) {
		this.plugin = plugin;
	}

	private BlockAccess access() {
		return this.plugin.getBlockAccess();
	}

	private Materials materials() {
		return this.plugin.getMaterials();
	}

	private SignTags tags() {
		return this.plugin.getSignTags();
	}

	private LocketteConfig config() {
		return this.plugin.getLocketteConfig();
	}

	/**
	 * @return the protection of the block (a locked block, one of its signs, or a block next to a locked door), or null.
	 */
	@Nullable
	public Protection find(@NotNull Block block) {
		return find(block, null);
	}

	/**
	 * @param ignore a sign to skip, e.g. one being written right now
	 */
	@Nullable
	public Protection find(@NotNull Block block, @Nullable Block ignore) {
		if (materials().isWallSign(block)) {
			SignTags.Tag tag = tags().tagOf(block);
			if (tag == null) {
				return null;
			}
			Block attached = getAttachedBlock(block);
			Protection p = (attached == null) ? null : find(attached, ignore);
			if (p != null) {
				return p;
			}
			if (tag == SignTags.Tag.PRIVATE && !block.equals(ignore)) {
				// a [Private] sign on a block that is no longer lockable still guards itself
				return new Protection(block, Collections.<Block>emptyList(),
						Collections.singleton(attached == null ? block : attached));
			}
			return null;
		}
		Set<Block> holders = getHolders(block);
		return holders.isEmpty() ? null : collect(holders, ignore);
	}

	public boolean isProtected(@NotNull Block block) {
		return find(block) != null;
	}

	/**
	 * @return the block a wall sign hangs on, or null if it is not a wall sign.
	 */
	@Nullable
	public Block getAttachedBlock(@NotNull Block sign) {
		BlockFace facing = access().getWallSignFacing(sign);
		return (facing == null) ? null : sign.getRelative(facing.getOppositeFace());
	}

	/**
	 * @return the blocks a lock sign for this block could hang on (empty if the block cannot be protected).
	 */
	@NotNull
	public Set<Block> getHolders(@NotNull Block block) {
		Set<Block> set = new LinkedHashSet<>();
		LockType type = materials().getType(block);
		if (type != null && type.isContainer()) {
			set.add(block);
			if (type == LockType.CHEST) {
				Block other = access().getConnectedChest(block);
				if (other != null) {
					set.add(other);
				}
			}
			return set;
		}
		LocketteConfig config = config();
		if (type == LockType.DOOR) {
			if (config.isProtectDoors()) {
				addDoorHolders(block, set);
			}
			return set;
		}
		if (type == LockType.TRAPDOOR) {
			if (config.isProtectTrapDoors()) {
				Block hinge = access().getTrapDoorAttachedBlock(block);
				if (hinge != null) {
					set.add(hinge);
				}
			}
			return set;
		}

		// any other block: next to a door, the hinge of a trapdoor, or a block with a lock sign on it
		if (config.isProtectDoors()) {
			Block up = block.getRelative(BlockFace.UP);
			if (materials().isDoor(up)) {
				addDoorHolders(up, set);
				return set;
			}
			Block down = block.getRelative(BlockFace.DOWN);
			if (materials().isDoor(down)) {
				addDoorHolders(down, set);
				return set;
			}
		}
		if ((config.isProtectTrapDoors() && hasAttachedTrapDoor(block)) || hasLockSign(block)) {
			set.add(block);
		}
		return set;
	}

	private void addDoorHolders(Block door, Set<Block> set) {
		Material type = door.getType();
		List<Block> column = addColumn(door, set);
		// double doors: doors of the same kind (any copper oxidation) right next to this one
		for (Block b : column) {
			for (BlockFace face : SIDES) {
				Block n = b.getRelative(face);
				if (materials().sameKind(n.getType(), type) && !set.contains(n)) {
					addColumn(n, set);
				}
			}
		}
	}

	/**
	 * Adds a door (both halves) or a stack of fence gates, and the blocks above and below it.
	 *
	 * @return the door blocks
	 */
	private List<Block> addColumn(Block door, Set<Block> set) {
		Material type = door.getType();
		Block bottom = door;
		for (int i = 0; i < MAX_COLUMN && materials().sameKind(bottom.getRelative(BlockFace.DOWN).getType(), type); i++) {
			bottom = bottom.getRelative(BlockFace.DOWN);
		}
		List<Block> column = new ArrayList<>(2);
		Block b = bottom;
		for (int i = 0; i < MAX_COLUMN && materials().sameKind(b.getType(), type); i++) {
			column.add(b);
			b = b.getRelative(BlockFace.UP);
		}
		set.addAll(column);
		set.add(b); // above the top
		set.add(bottom.getRelative(BlockFace.DOWN));
		return column;
	}

	/**
	 * @return true if a trapdoor is hinged on this block.
	 */
	public boolean hasAttachedTrapDoor(@NotNull Block block) {
		for (BlockFace face : SIDES) {
			Block n = block.getRelative(face);
			if (materials().isTrapDoor(n) && block.equals(access().getTrapDoorAttachedBlock(n))) {
				return true;
			}
		}
		return false;
	}

	private boolean hasLockSign(Block block) {
		for (BlockFace face : SIDES) {
			Block s = block.getRelative(face);
			if (materials().isWallSign(s) && access().getWallSignFacing(s) == face && tags().tagOf(s) != null) {
				return true;
			}
		}
		return false;
	}

	@Nullable
	private Protection collect(Set<Block> holders, @Nullable Block ignore) {
		Block privateSign = null;
		List<Block> moreUsers = new ArrayList<>();
		for (Block holder : holders) {
			for (BlockFace face : SIDES) {
				Block s = holder.getRelative(face);
				if (!materials().isWallSign(s) || s.equals(ignore) || access().getWallSignFacing(s) != face) {
					continue;
				}
				SignTags.Tag tag = tags().tagOf(s);
				if (tag == SignTags.Tag.PRIVATE) {
					if (privateSign == null) {
						privateSign = s;
					}
				} else if (tag == SignTags.Tag.MORE_USERS) {
					moreUsers.add(s);
				}
			}
		}
		return (privateSign == null) ? null : new Protection(privateSign, moreUsers, holders);
	}

	/**
	 * What a [Private] sign hanging on this block would lock.
	 *
	 * @return the lock type, or null if a sign there locks nothing (or that kind is switched off)
	 */
	@Nullable
	public LockType getTargetType(@NotNull Block attached) {
		LockType type = materials().getType(attached);
		if (type != null && type.isContainer()) {
			return type;
		}
		LocketteConfig config = config();
		if (config.isProtectTrapDoors() && hasAttachedTrapDoor(attached)) {
			return LockType.TRAPDOOR;
		}
		if (config.isProtectDoors()
				&& (materials().isDoor(attached.getRelative(BlockFace.UP)) || materials().isDoor(attached.getRelative(BlockFace.DOWN)))) {
			return LockType.DOOR;
		}
		return null;
	}

	/**
	 * @return the doors to open or close together with this one: the door itself (its lower half), a stack of
	 * fence gates, and the other half of a double door when the same sign locks it.
	 */
	@NotNull
	public List<Block> getDoorGroup(@NotNull Block block, @NotNull Protection protection) {
		List<Block> list = new ArrayList<>();
		if (materials().isTrapDoor(block)) {
			list.add(block);
			return list;
		}
		Material type = block.getType();
		Block base = access().isUpperHalf(block) ? block.getRelative(BlockFace.DOWN) : block;
		list.add(base);
		if (materials().isGate(type)) {
			for (BlockFace dir : new BlockFace[]{BlockFace.UP, BlockFace.DOWN}) {
				Block b = base.getRelative(dir);
				for (int i = 0; i < MAX_COLUMN && materials().sameKind(b.getType(), type); i++) {
					list.add(b);
					b = b.getRelative(dir);
				}
			}
		}
		for (BlockFace face : SIDES) {
			Block n = base.getRelative(face);
			if (materials().sameKind(n.getType(), type) && !access().isUpperHalf(n)) {
				Protection other = find(n);
				if (other != null && other.isSameAs(protection)) {
					list.add(n);
				}
			}
		}
		return list;
	}
}
