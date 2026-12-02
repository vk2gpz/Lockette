//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.store;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@link SignStore} for 1.8 - 1.13, which have no persistent data on blocks: the record of a name line is kept in
 * the line itself, as the "insertion" of its text component (stored with the sign in the world:
 * {@code Text2: {"text":"vk2gpz","insertion":"<uuid>|vk2gpz"}}). Insertion only does something in chat (shift
 * click inserts it), so on a sign it is invisible. The record moves and vanishes with the sign.
 * <p>
 * Bukkit rebuilds the text components whenever a sign is written through its API, which drops the insertions;
 * so Lockette writes signs through {@link #update(Sign, boolean)}, which puts them back. A sign rewritten by
 * another plugin loses them, and its names are tied to players again (by name) the next time it is used.
 * <p>
 * Uses the server's internals by reflection; {@link #create(Plugin)} returns null where that does not work.
 */
public final class InsertionSignStore implements SignStore {
	private final Method getHandle;
	private final Method getTileEntity;
	private final Constructor<?> blockPosition;
	private final Class<?> tileEntitySign;
	private final Field lines;
	private final Method getChatModifier;
	private final Method getInsertion;
	private final Method setInsertion;
	private final Method markDirty;

	/**
	 * Records written since the last {@link #update}: Bukkit's update would overwrite them.
	 */
	private final Map<String, LineRecord[]> pending = new ConcurrentHashMap<>();

	/**
	 * @return the store, or null if this server's internals are not as expected.
	 */
	@Nullable
	public static InsertionSignStore create(@NotNull Plugin plugin) {
		try {
			return new InsertionSignStore();
		} catch (Throwable t) {
			plugin.getLogger().warning("Cannot keep owners in the sign text on this server version (" + t + ").");
			return null;
		}
	}

	private InsertionSignStore() throws ReflectiveOperationException {
		String craft = Bukkit.getServer().getClass().getPackage().getName(); // org.bukkit.craftbukkit.v1_8_R3
		String version = craft.substring(craft.lastIndexOf('.') + 1);
		if (!version.startsWith("v1_")) {
			throw new ClassNotFoundException("unversioned server package " + craft);
		}
		String nms = "net.minecraft.server." + version + ".";
		Class<?> craftWorld = Class.forName(craft + ".CraftWorld");
		this.getHandle = craftWorld.getMethod("getHandle");
		Class<?> pos = Class.forName(nms + "BlockPosition");
		this.blockPosition = pos.getConstructor(int.class, int.class, int.class);
		this.getTileEntity = this.getHandle.getReturnType().getMethod("getTileEntity", pos);
		this.tileEntitySign = Class.forName(nms + "TileEntitySign");
		Class<?> component = Class.forName(nms + "IChatBaseComponent");
		Field found = null;
		for (Field f : this.tileEntitySign.getDeclaredFields()) {
			if (f.getType().isArray() && f.getType().getComponentType() == component) {
				found = f;
				break;
			}
		}
		if (found == null) {
			throw new NoSuchFieldException("TileEntitySign lines");
		}
		found.setAccessible(true);
		this.lines = found;
		this.getChatModifier = component.getMethod("getChatModifier");
		Class<?> modifier = this.getChatModifier.getReturnType();
		this.setInsertion = modifier.getMethod("setInsertion", String.class);
		this.getInsertion = findGetInsertion(modifier, this.setInsertion);
		this.markDirty = Class.forName(nms + "TileEntity").getMethod("update");
	}

	/**
	 * The getter is obfuscated (1.8: j()), and the letter differs between versions: it is the method that returns
	 * what setInsertion set, checked on a fresh style.
	 */
	private static Method findGetInsertion(Class<?> modifier, Method setInsertion) throws ReflectiveOperationException {
		try {
			return modifier.getMethod("getInsertion");
		} catch (NoSuchMethodException ignore) {
			// obfuscated
		}
		String probe = "lockette-probe";
		for (Method m : modifier.getMethods()) {
			if (m.getParameterCount() != 0 || m.getReturnType() != String.class || m.getName().equals("toString")) {
				continue;
			}
			Object style = modifier.getConstructor().newInstance();
			setInsertion.invoke(style, probe);
			if (probe.equals(m.invoke(style))) {
				return m;
			}
		}
		throw new NoSuchMethodException(modifier.getName() + " insertion getter");
	}

	private static String key(Block b) {
		return b.getWorld().getName() + "/" + b.getX() + "/" + b.getY() + "/" + b.getZ();
	}

	/**
	 * @return the components of the sign's lines in the world (not a copy), or null if it is not a sign.
	 */
	@Nullable
	private Object[] components(Block block) throws ReflectiveOperationException {
		Object world = this.getHandle.invoke(block.getWorld());
		Object te = this.getTileEntity.invoke(world, this.blockPosition.newInstance(block.getX(), block.getY(), block.getZ()));
		if (te == null || !this.tileEntitySign.isInstance(te)) {
			return null;
		}
		return (Object[]) this.lines.get(te);
	}

	@Nullable
	private LineRecord readWorld(Block block, int line) {
		try {
			Object[] c = components(block);
			if (c == null || c[line] == null) {
				return null;
			}
			Object insertion = this.getInsertion.invoke(this.getChatModifier.invoke(c[line]));
			return LineRecord.deserialize(insertion == null ? null : insertion.toString());
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	/**
	 * Puts the records on the lines that (still) show their names.
	 */
	private void apply(Block block, LineRecord[] records) {
		try {
			Object world = this.getHandle.invoke(block.getWorld());
			Object te = this.getTileEntity.invoke(world, this.blockPosition.newInstance(block.getX(), block.getY(), block.getZ()));
			if (te == null || !this.tileEntitySign.isInstance(te)) {
				return;
			}
			Object[] c = (Object[]) this.lines.get(te);
			Sign sign = (Sign) block.getState();
			for (int i = 1; i < 4; i++) {
				if (c[i] == null) {
					continue;
				}
				LineRecord r = records[i];
				String value = (r != null && r.matches(sign.getLine(i))) ? r.serialize() : null;
				this.setInsertion.invoke(this.getChatModifier.invoke(c[i]), value);
			}
			this.markDirty.invoke(te);
		} catch (ReflectiveOperationException | ClassCastException e) {
			// not a sign any more
		}
	}

	@Nullable
	@Override
	public LineRecord read(@NotNull Sign sign, int line) {
		LineRecord[] p = this.pending.get(key(sign.getBlock()));
		if (p != null) {
			return p[line];
		}
		return readWorld(sign.getBlock(), line);
	}

	@Override
	public void write(@NotNull Sign sign, int line, @Nullable LineRecord record) {
		Block block = sign.getBlock();
		LineRecord[] p = this.pending.computeIfAbsent(key(block), k -> {
			LineRecord[] r = new LineRecord[4];
			for (int i = 1; i < 4; i++) {
				r[i] = readWorld(block, i);
			}
			return r;
		});
		p[line] = record;
	}

	@Override
	public boolean update(@NotNull Sign sign, boolean force) {
		Block block = sign.getBlock();
		LineRecord[] records = this.pending.remove(key(block));
		if (records == null) {
			records = new LineRecord[4];
			for (int i = 1; i < 4; i++) {
				records[i] = readWorld(block, i);
			}
		}
		boolean done = sign.update(force, false);
		apply(block, records);
		return done;
	}

	@NotNull
	@Override
	public String getDescription() {
		return "on the signs (in the sign text)";
	}

	@Override
	public void clear(@NotNull Block block) {
		this.pending.remove(key(block));
	}
}
