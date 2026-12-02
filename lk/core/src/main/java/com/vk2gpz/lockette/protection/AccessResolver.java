//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.hook.Groups;
import com.vk2gpz.lockette.store.LineRecord;
import com.vk2gpz.lockette.store.SignStore;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Decides who owns and who may use a protection.
 * <p>
 * Each name line of a sign is tied to a UUID (see {@link SignStore}). Signs written before that (older Lockette
 * versions, or names typed on a sign) only have a name: the first time such a line is checked, the name is looked
 * up among the players this server knows, and the UUID found is kept for good. So players keep their locks when
 * they change their names, and the sign is updated to show the new name.
 */
public final class AccessResolver {
	private final Lockette plugin;

	public AccessResolver(@NotNull Lockette plugin) {
		this.plugin = plugin;
	}

	@Nullable
	private static Sign state(Block block) {
		BlockState state = block.getState();
		return (state instanceof Sign) ? (Sign) state : null;
	}

	public boolean isOwner(@NotNull Protection protection, @NotNull OfflinePlayer player) {
		return isOwnerOfSign(protection.getPrivateSign(), player);
	}

	/**
	 * @return true if the player is named on line 1 of the [Private] sign at this block.
	 */
	public boolean isOwnerOfSign(@NotNull Block privateSign, @NotNull OfflinePlayer player) {
		Sign sign = state(privateSign);
		return sign != null && matches(sign, 1, player);
	}

	/**
	 * @return true if the player is the owner, a listed user, or covered by [Everyone], [Operators] or a [group].
	 */
	public boolean isUser(@NotNull Protection protection, @NotNull OfflinePlayer player) {
		SignTags tags = this.plugin.getSignTags();
		Player online = player.getPlayer();
		for (Block block : protection.getSigns()) {
			Sign sign = state(block);
			if (sign == null) {
				continue;
			}
			for (int i = 1; i <= 3; i++) {
				String text = SignTags.clean(sign.getLine(i));
				if (text.isEmpty()) {
					continue;
				}
				if (SignTags.isBracketed(text)) {
					if (tags.isEveryone(text)) {
						return true;
					}
					if (tags.isOperators(text)) {
						if (player.isOp()) {
							return true;
						}
						continue;
					}
					if (!tags.isTimer(text) && online != null && Groups.inGroup(online, text.substring(1, text.length() - 1))) {
						return true;
					}
					continue;
				}
				if (matches(sign, i, player)) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * @return true if [Everyone] is on any of the signs.
	 */
	public boolean isEveryone(@NotNull Protection protection) {
		SignTags tags = this.plugin.getSignTags();
		for (Block block : protection.getSigns()) {
			Sign sign = state(block);
			if (sign == null) {
				continue;
			}
			for (int i = 1; i <= 3; i++) {
				if (tags.isEveryone(sign.getLine(i))) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * @return the owner's name as written on the [Private] sign.
	 */
	@NotNull
	public String getOwnerName(@NotNull Protection protection) {
		Sign sign = state(protection.getPrivateSign());
		return (sign == null) ? "" : SignTags.clean(sign.getLine(1));
	}

	@Nullable
	public UUID getOwner(@NotNull Protection protection) {
		Sign sign = state(protection.getPrivateSign());
		return (sign == null) ? null : resolve(sign, 1, null);
	}

	/**
	 * @return lines 1 - 3 of every sign, colors removed, empty lines left out.
	 */
	@NotNull
	public List<String> getUserLines(@NotNull Protection protection) {
		List<String> list = new ArrayList<>();
		for (Block block : protection.getSigns()) {
			Sign sign = state(block);
			if (sign == null) {
				continue;
			}
			for (int i = 1; i <= 3; i++) {
				String text = SignTags.clean(sign.getLine(i));
				if (!text.isEmpty()) {
					list.add(text);
				}
			}
		}
		return list;
	}

	/**
	 * @return true if line {@code line} of the sign names this player.
	 */
	private boolean matches(Sign sign, int line, OfflinePlayer player) {
		UUID uuid = resolve(sign, line, player);
		if (uuid == null || !uuid.equals(player.getUniqueId())) {
			return false;
		}
		// the player has a new name since the sign was written: show it
		String current = player.getName();
		LineRecord record = this.plugin.getSignStore().read(sign, line);
		if (current != null && record != null && !current.equalsIgnoreCase(record.getName())) {
			sign.setLine(line, current);
			this.plugin.getSignStore().write(sign, line, new LineRecord(current, uuid));
			this.plugin.getSignStore().update(sign, false);
		}
		return true;
	}

	/**
	 * Finds the UUID behind a name line, and remembers it on the sign if it was not known yet.
	 *
	 * @param candidate a player to compare the name with when nobody of that name is known (may be null)
	 */
	@Nullable
	private UUID resolve(Sign sign, int line, @Nullable OfflinePlayer candidate) {
		String text = SignTags.clean(sign.getLine(line));
		if (text.isEmpty() || SignTags.isBracketed(text)) {
			return null;
		}
		SignStore store = this.plugin.getSignStore();
		LineRecord record = store.read(sign, line);
		if (record != null && record.matches(text)) {
			return record.getUuid();
		}

		// a line without a (valid) record: an old sign, or a name typed on the sign
		String name = text;
		UUID uuid = null;
		int colon = text.indexOf(':');
		if (colon > 0) {
			// "name:uuid", written by some old versions
			try {
				uuid = UUID.fromString(text.substring(colon + 1).trim());
				name = text.substring(0, colon).trim();
			} catch (IllegalArgumentException ignore) {
			}
		}
		if (uuid == null) {
			uuid = this.plugin.getPlayerLookup().find(name);
		}
		if (uuid == null && candidate != null && candidate.getName() != null && namesMatch(name, candidate.getName())) {
			uuid = candidate.getUniqueId();
		}
		if (uuid == null) {
			return null;
		}
		if (Lockette.isDebugged("resolve")) {
			this.plugin.getLogger().info("Line " + line + " of the sign at " + sign.getLocation() + " is now tied to " + uuid + " (" + name + ")");
		}
		if (!name.equals(text)) {
			sign.setLine(line, name);
		}
		store.write(sign, line, new LineRecord(name, uuid));
		this.plugin.getSignStore().update(sign, false);
		return uuid;
	}

	private static boolean namesMatch(String written, String name) {
		if (written.equalsIgnoreCase(name)) {
			return true;
		}
		return written.length() == 15 && name.length() > 15 && name.toLowerCase().startsWith(written.toLowerCase());
	}

	/**
	 * Ties the name lines of an existing Lockette sign (e.g. one written on a server without UUIDs) to the
	 * players' UUIDs, where they are known and not tied yet. Lines already tied are left alone.
	 *
	 * @return the number of lines that are tied to a player afterwards
	 */
	public int bindUnbound(@NotNull Sign sign) {
		int tied = 0;
		for (int i = 1; i <= 3; i++) {
			if (resolve(sign, i, null) != null) {
				tied++;
			}
		}
		return tied;
	}

	/**
	 * Ties the name lines of a sign that was just written to players, as far as they are known.
	 *
	 * @param owner the owner's UUID for line 1 of a [Private] sign (null for a [More Users] sign)
	 */
	public void bindLines(@NotNull Sign sign, @Nullable UUID owner) {
		SignStore store = this.plugin.getSignStore();
		for (int i = 1; i <= 3; i++) {
			String text = SignTags.clean(sign.getLine(i));
			UUID uuid = null;
			if (!text.isEmpty() && !SignTags.isBracketed(text)) {
				uuid = (i == 1 && owner != null) ? owner : this.plugin.getPlayerLookup().find(text);
			}
			store.write(sign, i, (uuid == null) ? null : new LineRecord(text, uuid));
		}
		this.plugin.getSignStore().update(sign, false);
	}
}
