//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import com.vk2gpz.lockette.scheduler.TaskScheduler;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Each player's quick protect setting (/lockette quick), kept in plugins/Lockette/quick-protect.yml.
 * Players who never chose get quick-protect-default from config.yml.
 */
public final class QuickProtectPrefs {
	private final Plugin plugin;
	private final TaskScheduler scheduler;
	private final File file;
	private final Map<UUID, Boolean> choices = new ConcurrentHashMap<>();
	private final Object saveLock = new Object();

	public QuickProtectPrefs(@NotNull Plugin plugin, @NotNull TaskScheduler scheduler) {
		this.plugin = plugin;
		this.scheduler = scheduler;
		this.file = new File(plugin.getDataFolder(), "quick-protect.yml");
		load();
	}

	private void load() {
		if (!this.file.exists()) {
			return;
		}
		YamlConfiguration yaml = YamlConfiguration.loadConfiguration(this.file);
		ConfigurationSection sec = yaml.getConfigurationSection("players");
		if (sec == null) {
			return;
		}
		for (String key : sec.getKeys(false)) {
			try {
				this.choices.put(UUID.fromString(key), sec.getBoolean(key));
			} catch (IllegalArgumentException ignore) {
				// not a UUID
			}
		}
	}

	/**
	 * @param defaultValue the server default, for players who never chose
	 */
	public boolean isOn(@NotNull UUID player, boolean defaultValue) {
		Boolean b = this.choices.get(player);
		return (b == null) ? defaultValue : b;
	}

	public void set(@NotNull UUID player, boolean on) {
		this.choices.put(player, on);
		YamlConfiguration yaml = new YamlConfiguration();
		for (Map.Entry<UUID, Boolean> e : this.choices.entrySet()) {
			yaml.set("players." + e.getKey(), e.getValue());
		}
		String data = yaml.saveToString();
		this.scheduler.runTaskAsynchronously(() -> {
			synchronized (this.saveLock) {
				try {
					YamlConfiguration out = new YamlConfiguration();
					out.loadFromString(data);
					out.save(this.file);
				} catch (Exception e) {
					this.plugin.getLogger().log(Level.WARNING, "Could not save " + this.file.getName(), e);
				}
			}
		});
	}
}
