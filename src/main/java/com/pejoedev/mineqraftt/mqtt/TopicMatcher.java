package com.pejoedev.mineqraftt.mqtt;

/** MQTT topic filter matching, supporting the '+' (one level) and '#' (all remaining levels) wildcards. */
public final class TopicMatcher {
	private TopicMatcher() {}

	public static boolean matches(String filter, String topic) {
		if (filter.equals(topic)) return true;
		// Topics starting with '$' (e.g. $SYS) are never matched by wildcards at the first level.
		if (topic.startsWith("$") && (filter.startsWith("+") || filter.startsWith("#"))) return false;

		String[] f = filter.split("/", -1);
		String[] t = topic.split("/", -1);
		for (int i = 0; i < f.length; i++) {
			if (f[i].equals("#")) return true; // also matches the parent level, e.g. "a/#" matches "a"
			if (i >= t.length) return false;
			if (!f[i].equals("+") && !f[i].equals(t[i])) return false;
		}
		return f.length == t.length;
	}
}
