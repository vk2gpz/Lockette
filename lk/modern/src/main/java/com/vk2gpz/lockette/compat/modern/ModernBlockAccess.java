//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.compat.modern;

import com.vk2gpz.lockette.compat.BlockAccess;
import com.vk2gpz.lockette.compat.BlockKind;
import com.vk2gpz.lockette.store.SignStore;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Openable;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.data.type.Chest;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.data.type.Gate;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Set;

/**
 * {@link BlockAccess} for 1.13+, with BlockData. Built against the 1.14 API; nothing here may need more than 1.13,
 * except {@link PdcSignStore}, which is only loaded on 1.14+.
 */
public final class ModernBlockAccess implements BlockAccess {
	private static final String PDC_STORE = "com.vk2gpz.lockette.compat.modern.PdcSignStore";
	// newer than the 1.14 API this is built against, so looked up when present
	private static final Class<?> HANGING_SIGN = findClass("org.bukkit.block.data.type.HangingSign"); // 1.20+
	private static final Class<?> WALL_HANGING_SIGN = findClass("org.bukkit.block.data.type.WallHangingSign"); // 1.20+
	private static final Method CREATE_BLOCK_STATE = findMethod(BlockData.class, "createBlockState"); // recent versions only

	@Nullable
	private static Class<?> findClass(String name) {
		try {
			return Class.forName(name);
		} catch (Throwable e) {
			return null;
		}
	}

	@Nullable
	private static Method findMethod(Class<?> type, String name) {
		try {
			return type.getMethod(name);
		} catch (Throwable e) {
			return null;
		}
	}
	private static final boolean HAS_PDC = exists("org.bukkit.persistence.PersistentDataHolder") && exists("org.bukkit.block.TileState");

	private static boolean exists(String name) {
		try {
			Class.forName(name);
			return true;
		} catch (ClassNotFoundException e) {
			return false;
		}
	}

	public ModernBlockAccess() {
	}

	@NotNull
	@Override
	public String getName() {
		return "the 1.13+ block access";
	}

	@Nullable
	@Override
	public BlockFace getWallSignFacing(@NotNull Block sign) {
		BlockData data = sign.getBlockData();
		return (data instanceof WallSign) ? ((WallSign) data).getFacing() : null;
	}

	@Override
	public boolean setWallSign(@NotNull Block block, @NotNull BlockFace facing, @NotNull String[] lines) {
		String name = block.getType().name();
		Material wall;
		if (name.endsWith("WALL_SIGN")) {
			wall = block.getType();
		} else if (name.equals("SIGN")) {
			wall = Material.matchMaterial("WALL_SIGN"); // 1.13
		} else if (name.endsWith("_SIGN")) {
			wall = Material.matchMaterial(name.substring(0, name.length() - "_SIGN".length()) + "_WALL_SIGN");
		} else {
			return false;
		}
		if (wall == null) {
			return false;
		}
		BlockData data = Bukkit.createBlockData(wall);
		if (!(data instanceof WallSign)) {
			return false;
		}
		((WallSign) data).setFacing(facing);
		BlockData old = block.getBlockData();
		if (old instanceof Waterlogged && data instanceof Waterlogged) {
			((Waterlogged) data).setWaterlogged(((Waterlogged) old).isWaterlogged());
		}
		DyeColor color = null;
		BlockState oldState = block.getState();
		if (oldState instanceof Sign) {
			try {
				color = ((Sign) oldState).getColor(); // 1.14+
			} catch (Throwable ignore) {
			}
		}

		block.setBlockData(data, false);
		BlockState state = block.getState();
		if (!(state instanceof Sign)) {
			return false;
		}
		Sign sign = (Sign) state;
		for (int i = 0; i < 4 && i < lines.length; i++) {
			sign.setLine(i, lines[i] == null ? "" : lines[i]);
		}
		if (color != null) {
			try {
				sign.setColor(color);
			} catch (Throwable ignore) {
			}
		}
		return sign.update(true, false);
	}

	@Override
	public boolean isUpperHalf(@NotNull Block door) {
		BlockData data = door.getBlockData();
		return data instanceof Door && ((Door) data).getHalf() == Bisected.Half.TOP;
	}

	@Override
	public boolean isOpen(@NotNull Block block) {
		BlockData data = block.getBlockData();
		return data instanceof Openable && ((Openable) data).isOpen();
	}

	@Override
	public void setOpen(@NotNull Block block, boolean open) {
		BlockData data = block.getBlockData();
		if (!(data instanceof Openable)) {
			return;
		}
		if (data instanceof Door) {
			// both halves keep their own open state
			Block lower = (((Door) data).getHalf() == Bisected.Half.TOP) ? block.getRelative(BlockFace.DOWN) : block;
			for (Block half : new Block[]{lower, lower.getRelative(BlockFace.UP)}) {
				BlockData d = half.getBlockData();
				if (d instanceof Door && ((Door) d).isOpen() != open) {
					((Door) d).setOpen(open);
					half.setBlockData(d, false);
				}
			}
			return;
		}
		if (((Openable) data).isOpen() != open) {
			((Openable) data).setOpen(open);
			block.setBlockData(data, false);
		}
	}

	@Nullable
	@Override
	public Block getTrapDoorAttachedBlock(@NotNull Block trapdoor) {
		BlockData data = trapdoor.getBlockData();
		if (!(data instanceof TrapDoor)) {
			return null;
		}
		// a trapdoor faces away from the block it was placed against
		return trapdoor.getRelative(((Directional) data).getFacing().getOppositeFace());
	}

	private static BlockFace clockwise(BlockFace f) {
		switch (f) {
			case NORTH:
				return BlockFace.EAST;
			case EAST:
				return BlockFace.SOUTH;
			case SOUTH:
				return BlockFace.WEST;
			case WEST:
				return BlockFace.NORTH;
			default:
				return f;
		}
	}

	@Nullable
	@Override
	public Block getConnectedChest(@NotNull Block chest) {
		BlockData data = chest.getBlockData();
		if (!(data instanceof Chest)) {
			return null;
		}
		Chest c = (Chest) data;
		if (c.getType() == Chest.Type.SINGLE) {
			return null;
		}
		BlockFace cw = clockwise(c.getFacing());
		BlockFace first = (c.getType() == Chest.Type.LEFT) ? cw : cw.getOppositeFace();
		for (BlockFace dir : new BlockFace[]{first, first.getOppositeFace()}) {
			Block other = chest.getRelative(dir);
			BlockData od = other.getBlockData();
			// any two chests the game joined (e.g. copper chests of different oxidation), whatever their blocks
			if (od instanceof Chest
					&& ((Chest) od).getFacing() == c.getFacing() && ((Chest) od).getType() != Chest.Type.SINGLE
					&& ((Chest) od).getType() != c.getType()) {
				return other;
			}
		}
		return null;
	}

	@Override
	public boolean isOffHand(@NotNull PlayerInteractEvent event) {
		return event.getHand() == EquipmentSlot.OFF_HAND;
	}

	@Override
	public void playToggleSound(@NotNull Block block, boolean open) {
		String name = block.getType().name();
		String kind;
		if (name.endsWith("FENCE_GATE")) {
			kind = "fence_gate";
		} else if (name.endsWith("TRAPDOOR")) {
			kind = name.startsWith("IRON_") ? "iron_trapdoor" : "wooden_trapdoor";
		} else {
			kind = name.startsWith("IRON_") ? "iron_door" : "wooden_door";
		}
		Location loc = block.getLocation().add(0.5, 0.5, 0.5);
		block.getWorld().playSound(loc, "block." + kind + (open ? ".open" : ".close"), 1.0f, 1.0f);
	}

	@Nullable
	@Override
	public Block getInventoryBlock(@NotNull Inventory inventory) {
		try {
			Location loc = inventory.getLocation();
			return (loc == null || loc.getWorld() == null) ? null : loc.getBlock();
		} catch (Throwable t) {
			return null;
		}
	}

	@Nullable
	@Override
	public SignStore createSignStore(@NotNull Plugin plugin) {
		if (!HAS_PDC) {
			return null;
		}
		try {
			return (SignStore) Class.forName(PDC_STORE).getConstructor(Plugin.class).newInstance(plugin);
		} catch (Throwable t) {
			plugin.getLogger().warning("Could not keep owners in the signs' persistent data (" + t + ").");
			return null;
		}
	}

	/**
	 * Judges a block by its data and its state, as the game defines them, so new woods, metals and containers are
	 * recognized as they are added.
	 */
	@Nullable
	@Override
	public BlockKind getKind(@NotNull Material material) {
		BlockData data = material.createBlockData();
		if ((HANGING_SIGN != null && HANGING_SIGN.isInstance(data)) || (WALL_HANGING_SIGN != null && WALL_HANGING_SIGN.isInstance(data))) {
			return BlockKind.HANGING_SIGN;
		}
		if (data instanceof WallSign) {
			return BlockKind.WALL_SIGN;
		}
		if (data instanceof org.bukkit.block.data.type.Sign) {
			return BlockKind.STANDING_SIGN;
		}
		if (data instanceof Door) {
			return BlockKind.DOOR;
		}
		if (data instanceof TrapDoor) {
			return BlockKind.TRAPDOOR;
		}
		if (data instanceof Gate) {
			return BlockKind.FENCE_GATE;
		}
		if (data instanceof Chest) {
			return BlockKind.CHEST;
		}
		if (CREATE_BLOCK_STATE == null) {
			return null; // this version cannot make a block's state without placing it: the name decides
		}
		try {
			Object state = CREATE_BLOCK_STATE.invoke(data);
			return (state instanceof InventoryHolder) ? BlockKind.INVENTORY : BlockKind.OTHER;
		} catch (Exception e) {
			return null;
		}
	}

	@Nullable
	@Override
	@SuppressWarnings("deprecation")
	public Set<Material> getTagged(@NotNull String tag) {
		String text = tag.trim().toLowerCase(Locale.ROOT);
		if (text.startsWith("#")) {
			text = text.substring(1);
		}
		try {
			int colon = text.indexOf(':');
			NamespacedKey key = (colon < 0) ? NamespacedKey.minecraft(text)
					: new NamespacedKey(text.substring(0, colon), text.substring(colon + 1));
			Tag<Material> found = Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
			return (found == null) ? null : found.getValues();
		} catch (Throwable e) {
			return null; // not a valid tag name, or no tags on this version
		}
	}
}
