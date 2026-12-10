package com.pejoedev.mineqraftt.mqtt;

/** Something that wants MQTT messages delivered on the server thread. */
public interface MqttListener {
	void onMqttMessage(String topic, String payload);
}
