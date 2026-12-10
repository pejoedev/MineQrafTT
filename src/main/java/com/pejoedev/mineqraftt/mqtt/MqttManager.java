package com.pejoedev.mineqraftt.mqtt;

import com.pejoedev.mineqraftt.MineQrafTT;
import com.pejoedev.mineqraftt.config.MqttConfig;
import org.eclipse.paho.client.mqttv3.IMqttActionListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Owns the single MQTT connection of the running (integrated or dedicated) server.
 * <p>
 * Threading: all Paho calls happen on one background thread, so the game never blocks on the network.
 * Incoming messages are queued and handed to receivers on the server thread in {@link #tick()}.
 */
public final class MqttManager {
	private static final int RETRY_SECONDS = 10;
	private static final int MAX_MESSAGES_PER_TICK = 1000;

	private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "MineQrafTT MQTT");
		t.setDaemon(true);
		return t;
	});

	// Only touched on the executor thread.
	private static MqttAsyncClient client;
	private static int generation;
	private static boolean running;
	private static volatile boolean connected;

	// Topic filter -> number of receivers using it. Written on the server thread, read on the executor.
	private static final Map<String, Integer> SUBSCRIPTIONS = new ConcurrentHashMap<>();
	// Only touched on the server thread.
	private static final Map<MqttListener, String> LISTENERS = new IdentityHashMap<>();
	private static final Queue<Incoming> INBOX = new ConcurrentLinkedQueue<>();

	private record Incoming(String topic, String payload) {}

	private MqttManager() {}

	/** Called when a server starts. */
	public static void start() {
		EXECUTOR.execute(() -> {
			running = true;
			closeClient();
			connect(++generation);
		});
	}

	/** Called when the server stops. */
	public static void stop() {
		LISTENERS.clear();
		SUBSCRIPTIONS.clear();
		INBOX.clear();
		EXECUTOR.execute(() -> {
			running = false;
			generation++;
			closeClient();
		});
	}

	/** Reconnects with the current config, keeping all subscriptions. Only does something while a server is running. */
	public static void restart() {
		EXECUTOR.execute(() -> {
			if (!running) return;
			closeClient();
			connect(++generation);
		});
	}

	/** Whether the broker connection is up right now. Blocks check this before using up items. */
	public static boolean isConnected() {
		return connected;
	}

	/** Number of distinct topic filters currently subscribed to. */
	public static int subscriptionCount() {
		return SUBSCRIPTIONS.size();
	}

	public static String applyPrefix(String topic) {
		return MqttConfig.get().topicPrefix + topic;
	}

	// ---------------------------------------------------------------- publish

	/** Publishes to a topic, adding the configured prefix. */
	public static void publish(String topic, String payload) {
		publishRaw(applyPrefix(topic), payload);
	}

	/** Publishes to a topic exactly as given, e.g. one a message was just received on (which already has the prefix). */
	public static void publishRaw(String fullTopic, String payload) {
		byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
		EXECUTOR.execute(() -> {
			if (client == null || !client.isConnected()) {
				MineQrafTT.LOGGER.warn("MQTT not connected; dropped message to '{}'", fullTopic);
				return;
			}
			try {
				client.publish(fullTopic, bytes, 0, false);
				MineQrafTT.LOGGER.debug("Published '{}' to '{}'", payload, fullTopic);
			} catch (Exception e) {
				MineQrafTT.LOGGER.warn("Could not publish to '{}': {}", fullTopic, e.getMessage());
			}
		});
	}

	// ---------------------------------------------------------------- subscribe (server thread)

	/** Registers (or re-registers) a listener for a topic filter. The prefix is added here. */
	public static void register(MqttListener listener, String topicFilter) {
		unregister(listener);
		String filter = applyPrefix(topicFilter);
		LISTENERS.put(listener, filter);
		if (SUBSCRIPTIONS.merge(filter, 1, Integer::sum) == 1) {
			EXECUTOR.execute(() -> subscribe(filter));
		}
	}

	public static void unregister(MqttListener listener) {
		String filter = LISTENERS.remove(listener);
		if (filter == null) return;
		Integer left = SUBSCRIPTIONS.computeIfPresent(filter, (k, n) -> n > 1 ? n - 1 : null);
		if (left == null) {
			EXECUTOR.execute(() -> unsubscribe(filter));
		}
	}

	/** Delivers queued messages. Called at the end of every server tick. */
	public static void tick() {
		if (INBOX.isEmpty()) return;
		List<Map.Entry<MqttListener, String>> snapshot = new ArrayList<>(LISTENERS.entrySet());
		for (int i = 0; i < MAX_MESSAGES_PER_TICK; i++) {
			Incoming msg = INBOX.poll();
			if (msg == null) break;
			for (Map.Entry<MqttListener, String> entry : snapshot) {
				if (TopicMatcher.matches(entry.getValue(), msg.topic())) {
					entry.getKey().onMqttMessage(msg.topic(), msg.payload());
				}
			}
		}
	}

	// ---------------------------------------------------------------- executor-only internals

	private static void connect(int gen) {
		MqttConfig config = MqttConfig.get();
		try {
			client = new MqttAsyncClient(config.brokerUrl, "mineqraftt-" + UUID.randomUUID().toString().substring(0, 8), new MemoryPersistence());
		} catch (Exception e) {
			MineQrafTT.LOGGER.error("Invalid MQTT broker URL '{}': {}", config.brokerUrl, e.getMessage());
			client = null;
			return;
		}

		MqttConnectOptions options = new MqttConnectOptions();
		options.setAutomaticReconnect(true);
		options.setCleanSession(true);
		options.setConnectionTimeout(10);
		options.setKeepAliveInterval(30);
		options.setMaxInflight(1000);
		if (!config.username.isEmpty()) {
			options.setUserName(config.username);
			options.setPassword(config.password.toCharArray());
		}

		MqttAsyncClient thisClient = client;
		client.setCallback(new MqttCallbackExtended() {
			@Override
			public void connectComplete(boolean reconnect, String serverURI) {
				MineQrafTT.LOGGER.info("MQTT {} to {}", reconnect ? "reconnected" : "connected", serverURI);
				connected = true;
				// Clean sessions forget subscriptions, so (re)subscribe everything.
				EXECUTOR.execute(() -> {
					if (client == thisClient) SUBSCRIPTIONS.keySet().forEach(MqttManager::subscribe);
				});
			}

			@Override
			public void connectionLost(Throwable cause) {
				connected = false;
				MineQrafTT.LOGGER.warn("MQTT connection lost ({}); reconnecting automatically", cause.getMessage());
			}

			@Override
			public void messageArrived(String topic, MqttMessage message) {
				INBOX.add(new Incoming(topic, new String(message.getPayload(), StandardCharsets.UTF_8)));
			}

			@Override
			public void deliveryComplete(IMqttDeliveryToken token) {}
		});

		MineQrafTT.LOGGER.info("Connecting to MQTT broker {}", config.brokerUrl);
		try {
			client.connect(options, null, new IMqttActionListener() {
				@Override
				public void onSuccess(IMqttToken token) {}

				@Override
				public void onFailure(IMqttToken token, Throwable e) {
					// Paho only auto-reconnects after a first successful connect, so retry the first one ourselves.
					MineQrafTT.LOGGER.warn("Could not connect to MQTT broker {} ({}); retrying in {}s", config.brokerUrl, e.getMessage(), RETRY_SECONDS);
					EXECUTOR.schedule(() -> {
						if (generation == gen) {
							closeClient();
							connect(gen);
						}
					}, RETRY_SECONDS, TimeUnit.SECONDS);
				}
			});
		} catch (Exception e) {
			MineQrafTT.LOGGER.error("MQTT connect failed: {}", e.getMessage());
		}
	}

	private static void subscribe(String filter) {
		if (client == null || !client.isConnected()) return; // done on connectComplete instead
		try {
			client.subscribe(filter, 0);
		} catch (Exception e) {
			MineQrafTT.LOGGER.warn("Could not subscribe to '{}': {}", filter, e.getMessage());
		}
	}

	private static void unsubscribe(String filter) {
		if (client == null || !client.isConnected() || SUBSCRIPTIONS.containsKey(filter)) return;
		try {
			client.unsubscribe(filter);
		} catch (Exception e) {
			MineQrafTT.LOGGER.warn("Could not unsubscribe from '{}': {}", filter, e.getMessage());
		}
	}

	private static void closeClient() {
		if (client == null) return;
		MqttAsyncClient old = client;
		client = null;
		connected = false;
		try {
			if (old.isConnected()) old.disconnectForcibly(1000, 1000);
		} catch (Exception ignored) {
		}
		try {
			old.close(true);
		} catch (Exception ignored) {
		}
	}
}
