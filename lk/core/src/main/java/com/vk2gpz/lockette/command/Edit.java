//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.LocketteConfig;
import com.vk2gpz.lockette.PlayerState;
import com.vk2gpz.lockette.protection.AccessResolver;
import com.vk2gpz.lockette.protection.Protection;
import com.vk2gpz.lockette.protection.SignTags;
import com.vk2gpz.lockette.store.LineRecord;
import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * /lockette &lt;line&gt; [text] (or /lockette edit &lt;line&gt; [text]) - edits a line of the Lockette sign selected by
 * right clicking it. Lines are numbered 1 - 4; line 1 (the tag) cannot be changed, and on a [Private] sign
 * line 2 may only be changed to recolor the owner's own name.
 */
final class Edit extends SubCommand {
	private static final List<String> LINES = Arrays.asList("2", "3", "4");

	Edit(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "edit";
	}

	private static boolean isLineNumber(String s) {
		return s != null && s.length() == 1 && s.charAt(0) >= '1' && s.charAt(0) <= '4';
	}

	@Override
	boolean matches(@NotNull String[] args) {
		return isLineNumber(args[0]) || super.matches(args);
	}

	@NotNull
	@Override
	List<String> tabComplete(@NotNull CommandSender sender, @NotNull String[] args) {
		List<String> completions = new ArrayList<>();
		if (args.length == 2 && args[0].equalsIgnoreCase(getName())) {
			StringUtil.copyPartialMatches(args[1], LINES, completions);
		}
		return completions;
	}

	@Override
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage("[Lockette] Only players can use this command.");
			return;
		}
		String[] a = args[0].equalsIgnoreCase(getName()) ? Arrays.copyOfRange(args, 1, args.length) : args;
		Lockette lk = this.plugin;
		if (a.length < 1 || !isLineNumber(a[0])) {
			lk.getMessages().send((Player) sender, "msg-help-command1");
			return;
		}
		StringBuilder text = new StringBuilder();
		for (int i = 1; i < a.length; i++) {
			if (i > 1) {
				text.append(' ');
			}
			text.append(a[i]);
		}
		edit(lk, (Player) sender, Integer.parseInt(a[0]) - 1, text.toString());
	}

	private void edit(Lockette lk, Player player, int line, String text) {
		LocketteConfig config = lk.getLocketteConfig();
		Block block = PlayerState.getSelected(player);
		BlockState state = (block == null || !lk.getMaterials().isWallSign(block)) ? null : block.getState();
		SignTags.Tag tag = (state instanceof Sign) ? lk.getSignTags().tagOf((Sign) state) : null;
		if (tag == null) {
			lk.getMessages().send(player, "msg-error-edit");
			return;
		}
		Sign sign = (Sign) state;
		boolean privateSign = tag == SignTags.Tag.PRIVATE;

		AccessResolver r = lk.getResolver();
		boolean owner;
		if (privateSign) {
			owner = r.isOwnerOfSign(block, player);
		} else {
			Block attached = lk.getFinder().getAttachedBlock(block);
			Protection p = (attached == null) ? null : lk.getFinder().find(attached);
			owner = p != null && r.isOwner(p, player);
		}
		if (!owner && !config.isDebugMode()) {
			lk.getMessages().send(player, "msg-error-edit");
			return;
		}

		String value = config.isColorTags()
				? ChatColor.translateAlternateColorCodes('&', text)
				: text.replaceAll("&([0-9A-Fa-fK-Ok-oRr])", "");
		String clean = SignTags.clean(value);
		if (!config.isDebugMode()) {
			if (line == 0) {
				return; // the tag stays
			}
			if (line == 1 && privateSign && !clean.equalsIgnoreCase(player.getName())) {
				return; // the owner line can only be recolored
			}
		}

		// the sign may have changed since it was read for the owner check
		state = block.getState();
		if (!(state instanceof Sign)) {
			return;
		}
		sign = (Sign) state;
		sign.setLine(line, value);
		if (line >= 1) {
			UUID uuid = null;
			if (!clean.isEmpty() && !SignTags.isBracketed(clean)) {
				uuid = (line == 1 && privateSign && clean.equalsIgnoreCase(player.getName()))
						? player.getUniqueId() : lk.getPlayerLookup().find(clean);
			}
			lk.getSignStore().write(sign, line, (uuid == null) ? null : new LineRecord(clean, uuid));
		}
		lk.getSignStore().update(sign, false);
		lk.getOwnerCache().clear();
		lk.getMessages().send(player, "msg-owner-edit");
	}
}
