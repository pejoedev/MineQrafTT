# MineQrafTT

Minecraft over MQTT: wireless redstone, redstone logging, package mail between worlds and recorded chat.
Fabric mod for Minecraft 26.4.

## Addresses

- **Postal Note**: an MQTT topic to send to (and receive on). Craft it, then sign it in a **Signer** with a renamed
  **Name Tag**: the tag's name becomes the address, and the player who placed the Signer becomes the sender.
  `#` and `+` are removed, because you can't send to a wildcard. Unsigned notes do nothing.
- **Void Address**: receive only. It keeps wildcards, so a Name Tag named `these/indented/#` works.
  Unsigned, it listens to `#` (everything).

## Blocks

| Block | Slots | What it does |
|---|---|---|
| Transmitter | Postal Notes | When its redstone turns on or off, uses up one note and sends the new level. |
| Receiver | Postal Note or Void Address | Outputs the level it receives and holds it until the next message. A message without a level gives a 2-tick pulse. |
| Logger | Postal Note | Sends every change in redstone level. The note is not used up. |
| Signer | Name Tag, note, output | On a rising redstone edge, signs the notes with the Name Tag's name. |
| Package Depot | package, Postal Note | On a rising redstone edge, sends a Shulker Box, Bundle or Subtitle to a PO Box. |
| PO Box | address, 5 mail slots | Receives packages. If powered when one arrives, one note is destroyed. |
| Voice Recorder | Paper, output | On a rising redstone edge, records the newest chat message said within 16 blocks. |
| Speaker | Subtitle | On a rising redstone edge, says one Subtitle in chat. |

Hoppers can fill input slots and empty output slots.
Items from mods that the receiving side doesn't have arrive as **Reality Shards**, which show the original item id.

## Configuration

`config/mineqraftt.json`, or the Mod Menu config screen:

| Key | Default | |
|---|---|---|
| `brokerUrl` | `tcp://test.mosquitto.org:1883` | `ssl://host:port` for TLS |
| `username`, `password` | empty | optional |
| `topicPrefix` | empty | put in front of every topic, e.g. `myworld/` |

On a dedicated server, the server's config file is the one that counts.

## Message format

Every message is a JSON object. `sender` holds the name and UUID of whoever signed the note.

```jsonc
// Transmitter, on turning on and off ("power": 0). Receivers react to any message that has a "message" field.
{"message": "signal", "power": 15, "sender": {"name": "Steve", "uuid": "..."}}

// Logger
{"redstone": 7, "sender": {...}}

// Package Depot -> PO Box. "package" uses Minecraft's item format, components included.
{"package": {"id": "minecraft:shulker_box", "count": 1, "components": {...}}, "id": "<package uuid>", "sender": {...}}
// PO Box -> Package Depot, on the same topic: "I have room"
{"ack": "<package uuid>", "box": "<box uuid>"}
// Package Depot -> PO Box: only the first box that answered gets the package
{"granted": "<package uuid>", "box": "<box uuid>"}
```

To control a Receiver from your own code, publish to its address:
`{"message": "on", "power": 15}` holds that level, `"power": 0` turns it off,
and `{"message": "anything"}` without a power gives a 2-tick pulse.

## Building

Needs JDK 25 or newer: `./gradlew build`. The MQTT client (Eclipse Paho) is bundled inside the mod jar.
