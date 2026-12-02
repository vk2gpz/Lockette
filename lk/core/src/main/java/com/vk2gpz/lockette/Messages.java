//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette;

import com.vk2gpz.lockette.hook.Groups;
import com.vk2gpz.lockette.protection.SignTags;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.logging.Level;

/**
 * The texts of the strings-xx.yml files (the same files and keys as older Lockette versions).
 * <p>
 * Placeholders: *** (a player, usually the owner), @@@ (the player acting), ### (a number).
 * Messages are colored and filtered by the start of their key: msg-user-, msg-owner-, msg-admin-, msg-error-
 * and msg-help- (see the enable-messages-... options).
 */
public final class Messages {
	public static final String DEFAULT_FILE = "strings-en.yml";
	public static final String[] BUNDLED = {
			"strings-en.yml", "strings-da.yml", "strings-de.yml", "strings-es.yml", "strings-fr.yml", "strings-it.yml",
			"strings-nl.yml", "strings-no.yml", "strings-pl.yml", "strings-sl.yml", "strings-sv.yml", "strings-zh_cn.yml"
	};
	private static final String PREFIX = "[Lockette] ";
	private static final int HELP_LINES = 9;

	private final Lockette plugin;
	private YamlConfiguration strings = new YamlConfiguration();

	Messages(@NotNull Lockette plugin) {
		this.plugin = plugin;
	}

	/**
	 * Copies the bundled language files to the data folder, where they are missing.
	 */
	void saveBundled() {
		for (String name : BUNDLED) {
			if (!new File(this.plugin.getDataFolder(), name).exists() && this.plugin.getResource(name) != null) {
				this.plugin.saveResource(name, false);
			}
		}
	}

	/**
	 * Loads a strings file from the data folder; missing keys fall back to the bundled English file.
	 */
	void load(@NotNull String fileName) {
		YamlConfiguration defaults = new YamlConfiguration();
		try (InputStream in = this.plugin.getResource(DEFAULT_FILE)) {
			if (in != null) {
				defaults.loadFromString(decode(readAll(in), DEFAULT_FILE));
			}
		} catch (IOException | InvalidConfigurationException e) {
			this.plugin.getLogger().log(Level.SEVERE, "The bundled " + DEFAULT_FILE + " is broken", e);
		}

		YamlConfiguration loaded = new YamlConfiguration();
		File file = new File(this.plugin.getDataFolder(), fileName);
		if (!file.exists() && this.plugin.getResource(fileName) != null) {
			this.plugin.saveResource(fileName, false);
		}
		if (file.exists()) {
			try {
				loaded.loadFromString(decode(Files.readAllBytes(file.toPath()), fileName));
			} catch (IOException | InvalidConfigurationException e) {
				this.plugin.getLogger().warning("Could not load " + fileName + ": " + e.getMessage() + " - using English.");
				loaded = new YamlConfiguration();
			}
		} else {
			this.plugin.getLogger().warning(fileName + " was not found - using English.");
		}
		loaded.setDefaults(defaults);
		this.strings = loaded;

		String language = loaded.getString("language");
		this.plugin.getLogger().info("Loaded strings file " + fileName
				+ ((language == null || language.isEmpty()) ? "" : " (" + language + " by " + loaded.getString("author") + ")"));
	}

	private static byte[] readAll(InputStream in) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		int n;
		while ((n = in.read(buf)) > 0) {
			out.write(buf, 0, n);
		}
		return out.toByteArray();
	}

	/**
	 * Files from older Lockette versions are in the system's ANSI code page, not UTF-8.
	 */
	private static String decode(byte[] bytes, String fileName) {
		try {
			return StandardCharsets.UTF_8.newDecoder()
					.onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT)
					.decode(ByteBuffer.wrap(bytes)).toString();
		} catch (CharacterCodingException e) {
			String fallback = fileName.toLowerCase().contains("zh") ? "GBK" : "windows-1252";
			return new String(bytes, Charset.forName(fallback));
		}
	}

	@NotNull
	SignTags createTags() {
		return new SignTags(
				word("alternate-private-tag", "Private"),
				word("alternate-moreusers-tag", "More Users"),
				word("alternate-everyone-tag", "Everyone"),
				word("alternate-operators-tag", "Operators"),
				word("alternate-timer-tag", "Timer"));
	}

	private String word(String key, String def) {
		String s = this.strings.getString(key);
		return (s == null || s.trim().isEmpty()) ? def : s.trim();
	}

	/**
	 * @return the raw text of a key, or null.
	 */
	@Nullable
	public String get(@NotNull String key) {
		return this.strings.getString(key);
	}

	public void send(@Nullable Player player, @NotNull String key) {
		send(player, null, key, null, null);
	}

	public void send(@Nullable Player player, @NotNull String key, @Nullable String sub) {
		send(player, null, key, sub, null);
	}

	/**
	 * Sends a message to the player, or to a broadcast target.
	 *
	 * @param player    the player the message is for, and @@@
	 * @param broadcast who else gets it: [Everyone], [Operators], a [group] or a player name; null for only the player
	 * @param key       the strings key
	 * @param sub       replaces ***
	 * @param num       replaces ###
	 */
	public void send(@Nullable Player player, @Nullable String broadcast, @NotNull String key, @Nullable String sub, @Nullable String num) {
		LocketteConfig config = this.plugin.getLocketteConfig();
		String color = "";
		boolean enabled = true;
		if (key.startsWith("msg-user-")) {
			enabled = config.isMsgUser();
			color = ChatColor.YELLOW.toString();
		} else if (key.startsWith("msg-owner-")) {
			enabled = config.isMsgOwner();
			color = ChatColor.GOLD.toString();
		} else if (key.startsWith("msg-admin-")) {
			enabled = config.isMsgAdmin();
			color = ChatColor.RED.toString();
		} else if (key.startsWith("msg-error-")) {
			enabled = config.isMsgError();
			color = ChatColor.RED.toString();
		} else if (key.startsWith("msg-help-")) {
			enabled = config.isMsgHelp();
			color = ChatColor.GOLD.toString();
		}
		if (broadcast == null && !enabled) {
			return;
		}

		String message = get(key);
		if (message == null || message.isEmpty()) {
			return;
		}
		message = ChatColor.translateAlternateColorCodes('&', message);
		if (sub != null) {
			message = message.replace("***", sub + color);
		}
		if (num != null) {
			message = message.replace("###", num);
		}
		if (player != null) {
			message = message.replace("@@@", player.getName());
		}
		message = color + PREFIX + message;

		if (broadcast != null) {
			broadcast(broadcast, message);
			if (player != null && !receives(player, broadcast)) {
				player.sendMessage(message);
			}
		} else if (player != null) {
			player.sendMessage(message);
		}
	}

	/**
	 * Sends a message to a CommandSender that may be the console.
	 */
	public void send(@NotNull CommandSender sender, @NotNull String key) {
		if (sender instanceof Player) {
			send((Player) sender, key);
		} else {
			String message = get(key);
			if (message != null && !message.isEmpty()) {
				sender.sendMessage(PREFIX + ChatColor.translateAlternateColorCodes('&', message));
			}
		}
	}

	private void broadcast(String target, String message) {
		if (target.isEmpty()) {
			return;
		}
		for (Player p : Bukkit.getOnlinePlayers()) {
			if (receives(p, target)) {
				p.sendMessage(message);
			}
		}
	}

	private boolean receives(Player p, String target) {
		SignTags tags = this.plugin.getSignTags();
		if (tags.isEveryone(target)) {
			return true;
		}
		if (tags.isOperators(target)) {
			return p.isOp();
		}
		if (SignTags.isBracketed(target)) {
			return Groups.inGroup(p, target.substring(1, target.length() - 1));
		}
		return target.equalsIgnoreCase(p.getName());
	}

	/**
	 * Sends the msg-help-commandN lines.
	 */
	public void sendHelp(@NotNull CommandSender sender) {
		sender.sendMessage(ChatColor.GOLD + "=== Lockette " + this.plugin.getDescription().getVersion() + " ===");
		for (int i = 1; i <= HELP_LINES; i++) {
			String line = get("msg-help-command" + i);
			if (line != null && !line.isEmpty()) {
				sender.sendMessage(ChatColor.translateAlternateColorCodes('&', line));
			}
		}
	}
}
