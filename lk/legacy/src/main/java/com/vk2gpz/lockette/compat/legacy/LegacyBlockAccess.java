//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.compat.legacy;

import com.vk2gpz.lockette.compat.BlockAccess;
import com.vk2gpz.lockette.store.SignStore;
import org.bukkit.Effect;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.DoubleChest;
import org.bukkit.block.Sign;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.material.TrapDoor;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * {@link BlockAccess} for 1.8 - 1.12, with block data values.
 * <ul>
 *   <li>wall sign: 2 north, 3 south, 4 west, 5 east (the way it faces)</li>
 *   <li>door: 0x8 set on the upper half; 0x4 = open, on the lower half</li>
 *   <li>trapdoor, fence gate: 0x4 = open</li>
 * </ul>
 */
@SuppressWarnings("deprecation")
public final class LegacyBlockAccess implements BlockAccess {
	private static final Method GET_HAND = findGetHand();

	private static Method findGetHand() {
		try {
			return PlayerInteractEvent.class.getMethod("getHand"); // 1.9+
		} catch (NoSuchMethodException e) {
			return null;
		}
	}

	public LegacyBlockAccess() {
	}

	@NotNull
	@Override
	public String getName() {
		return "the 1.8 - 1.12 block access";
	}

	private static boolean isDoor(Material m) {
		String name = m.name();
		return (name.endsWith("_DOOR") && !name.contains("TRAP")) || name.equals("IRON_DOOR_BLOCK");
	}

	@Nullable
	@Override
	public BlockFace getWallSignFacing(@NotNull Block sign) {
		if (sign.getType() != Material.WALL_SIGN) {
			return null;
		}
		switch (sign.getData() & 0x7) {
			case 2:
				return BlockFace.NORTH;
			case 3:
				return BlockFace.SOUTH;
			case 4:
				return BlockFace.WEST;
			case 5:
				return BlockFace.EAST;
			default:
				return null;
		}
	}

	@Override
	public boolean setWallSign(@NotNull Block block, @NotNull BlockFace facing, @NotNull String[] lines) {
		byte data;
		switch (facing) {
			case NORTH:
				data = 2;
				break;
			case SOUTH:
				data = 3;
				break;
			case WEST:
				data = 4;
				break;
			case EAST:
				data = 5;
				break;
			default:
				return false;
		}
		block.setTypeIdAndData(Material.WALL_SIGN.getId(), data, false);
		BlockState state = block.getState();
		if (!(state instanceof Sign)) {
			return false;
		}
		Sign sign = (Sign) state;
		for (int i = 0; i < 4 && i < lines.length; i++) {
			sign.setLine(i, lines[i] == null ? "" : lines[i]);
		}
		return sign.update(true, false);
	}

	@Override
	public boolean isUpperHalf(@NotNull Block door) {
		return isDoor(door.getType()) && (door.getData() & 0x8) != 0;
	}

	/**
	 * @return the block that holds the open bit (the lower half of a door).
	 */
	private Block openBitBlock(Block block) {
		if (isUpperHalf(block)) {
			Block below = block.getRelative(BlockFace.DOWN);
			if (below.getType() == block.getType()) {
				return below;
			}
		}
		return block;
	}

	@Override
	public boolean isOpen(@NotNull Block block) {
		return (openBitBlock(block).getData() & 0x4) != 0;
	}

	@Override
	public void setOpen(@NotNull Block block, boolean open) {
		Block target = openBitBlock(block);
		byte data = target.getData();
		byte changed = (byte) (open ? (data | 0x4) : (data & ~0x4));
		if (changed != data) {
			target.setData(changed, false);
		}
	}

	@Nullable
	@Override
	public Block getTrapDoorAttachedBlock(@NotNull Block trapdoor) {
		String name = trapdoor.getType().name();
		if (!name.equals("TRAP_DOOR") && !name.endsWith("TRAPDOOR")) {
			return null;
		}
		BlockFace face = new TrapDoor(trapdoor.getType(), trapdoor.getData()).getAttachedFace();
		return (face == null) ? null : trapdoor.getRelative(face);
	}

	@Nullable
	@Override
	public Block getConnectedChest(@NotNull Block chest) {
		for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
			Block n = chest.getRelative(face);
			if (n.getType() == chest.getType()) {
				return n; // chests of the same kind next to each other always join before 1.13
			}
		}
		return null;
	}

	@Override
	public boolean isOffHand(@NotNull PlayerInteractEvent event) {
		if (GET_HAND == null) {
			return false;
		}
		try {
			Object hand = GET_HAND.invoke(event);
			return hand != null && hand.toString().equals("OFF_HAND");
		} catch (Exception e) {
			return false;
		}
	}

	@Override
	public void playToggleSound(@NotNull Block block, boolean open) {
		try {
			block.getWorld().playEffect(block.getLocation(), Effect.DOOR_TOGGLE, 0);
		} catch (Throwable ignore) {
			// no such effect on this version
		}
	}

	@Nullable
	@Override
	public Block getInventoryBlock(@NotNull Inventory inventory) {
		InventoryHolder holder = inventory.getHolder();
		if (holder instanceof DoubleChest) {
			holder = ((DoubleChest) holder).getLeftSide();
		}
		return (holder instanceof BlockState) ? ((BlockState) holder).getBlock() : null;
	}

	@Nullable
	@Override
	public SignStore createSignStore(@NotNull Plugin plugin) {
		return null;
	}
}
