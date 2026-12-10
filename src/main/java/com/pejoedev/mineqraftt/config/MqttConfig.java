package com.pejoedev.mineqraftt.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.pejoedev.mineqraftt.MineQrafTT;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * MQTT connection settings, stored in config/mineqraftt.json.
 * On a dedicated server, edit that file; in singleplayer the Mod Menu config screen edits it.
 */
public final class MqttConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(MineQrafTT.MOD_ID + ".json");

	private static MqttConfig instance = new MqttConfig();

	/** Broker URL: tcp://host:port for plain MQTT, ssl://host:port for TLS. */
	public String brokerUrl = "tcp://test.mosquitto.org:1883";
	/** Optional; leave empty for brokers without authentication. */
	public String username = "";
	/** Optional; only used when a username is set. */
	public String password = "";
	/** Prepended to every topic, e.g. "myworld/". Empty means topics are used as-is. */
	public String topicPrefix = "";

	public static MqttConfig get() {
		return instance;
	}

	public MqttConfig copy() {
		MqttConfig c = new MqttConfig();
		c.brokerUrl = brokerUrl;
		c.username = username;
		c.password = password;
		c.topicPrefix = topicPrefix;
		return c;
	}

	public static void load() {
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH)) {
				MqttConfig loaded = GSON.fromJson(reader, MqttConfig.class);
				if (loaded != null) {
					instance = loaded.sanitized();
				}
			} catch (Exception e) {
				MineQrafTT.LOGGER.error("Could not read {}, using defaults", PATH, e);
			}
		}
		save(instance); // writes the file on first run and adds any missing fields
	}

	public static void save(MqttConfig config) {
		instance = config.sanitized();
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			MineQrafTT.LOGGER.error("Could not write {}", PATH, e);
		}
	}

	private MqttConfig sanitized() {
		MqttConfig c = copy();
		if (c.brokerUrl == null || c.brokerUrl.isBlank()) c.brokerUrl = new MqttConfig().brokerUrl;
		c.brokerUrl = c.brokerUrl.trim();
		if (c.username == null) c.username = "";
		if (c.password == null) c.password = "";
		if (c.topicPrefix == null) c.topicPrefix = "";
		return c;
	}
}
