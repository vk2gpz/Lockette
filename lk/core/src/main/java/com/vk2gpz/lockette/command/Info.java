//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.protection.SignTags;
import com.vk2gpz.lockette.store.LineRecord;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * /lockette info - shows the players (UUIDs) stored for the Lockette sign the player is looking at.
 */
final class Info extends SubCommand {
	private static final int RANGE = 10;

	Info(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "info";
	}

	@Override
	String getPermission() {
		return "lockette.info";
	}

	@Override
	@SuppressWarnings("deprecation")
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage("[Lockette] Only players can use this command.");
			return;
		}
		Player player = (Player) sender;
		Lockette lk = this.plugin;
		Block block = player.getTargetBlock((Set<Material>) null, RANGE);
		BlockState state = (block == null) ? null : block.getState();
		SignTags.Tag tag = (state instanceof Sign) ? lk.getSignTags().tagOf((Sign) state) : null;
		if (tag == null) {
			player.sendMessage(ChatColor.RED + "[Lockette] Look at a [Private] or [More Users] sign (within " + RANGE + " blocks).");
			return;
		}
		Sign sign = (Sign) state;
		player.sendMessage(ChatColor.GOLD + "=== Lockette sign at " + block.getWorld().getName() + " "
				+ block.getX() + ", " + block.getY() + ", " + block.getZ() + " ===");
		player.sendMessage(ChatColor.GRAY + "Line 1: " + ChatColor.WHITE + ChatColor.stripColor(sign.getLine(0))
				+ ChatColor.GRAY + " (" + (tag == SignTags.Tag.PRIVATE ? "owner on line 2" : "more users") + ")");
		for (int i = 1; i <= 3; i++) {
			String text = SignTags.clean(sign.getLine(i));
			String label = ChatColor.GRAY + "Line " + (i + 1) + ": " + ChatColor.WHITE + (text.isEmpty() ? "-" : text);
			if (text.isEmpty() || SignTags.isBracketed(text)) {
				player.sendMessage(label);
				continue;
			}
			LineRecord record = lk.getSignStore().read(sign, i);
			if (record == null) {
				player.sendMessage(label + ChatColor.YELLOW + "  no UUID stored");
			} else if (record.matches(text)) {
				player.sendMessage(label + ChatColor.GREEN + "  " + record.getUuid());
			} else {
				player.sendMessage(label + ChatColor.RED + "  " + record.getUuid() + " (stored for " + record.getName()
						+ ", not used: the line was changed)");
			}
		}
		player.sendMessage(ChatColor.GRAY + "Stored " + lk.getSignStore().getDescription() + ".");
	}
}
