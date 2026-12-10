# MineQrafTT

Minecraft over MQTT: wireless redstone, redstone and inventory logging, package mail between worlds, recorded chat
and a chat bridge. Fabric mod for Minecraft 26.4.

In game, craft the **MineQrafTT Guide** (Book + Paper) for an explanation of everything.
Every block and item has a crafting recipe and shows up in the recipe book. The only exception is the Reality Shard.

## Addresses

- **Postal Note** (3 Paper + Ink Sac → 3): an MQTT topic to send to and receive on. Sign it in a **Signer** with a
  renamed **Name Tag**: the tag's name becomes the address, and the player who placed the Signer becomes the sender.
  `#` and `+` are removed, because you can't send to a wildcard. Unsigned notes do nothing.
- **Sealed Postal Note** (Postal Note + Honeycomb; seal before signing): works like a Postal Note, but a PO Box with
  one only accepts packages whose sender is the player who signed it.
- **Void Address** (Paper + Eye of Ender + Ink Sac): receive only. It keeps wildcards, so a Name Tag named
  `these/indented/#` works. Unsigned, it listens to `#` (everything).

## Blocks

| Block | Slots | What it does |
|---|---|---|
| Transmitter | Postal Notes, message item | When its redstone turns on or off, uses up one note and sends the message item with the new level. The message item is never used up. |
| Receiver | address, filter item | Outputs the level it receives and holds it until the next message. A message without a level gives a 2-tick pulse. With a filter item, it only reacts to that item (same enchantments and name). |
| Logger | Postal Note | Sends every change in redstone level. The note is not used up. |
| Inventory Scanner | Postal Note | On a rising redstone edge, sends the contents of every container touching it. The note is not used up. |
| Signer | Name Tag, note, output | On a rising redstone edge, signs the notes with the Name Tag's name. |
| Package Depot | package, Postal Note | On a rising redstone edge, sends a Shulker Box, Bundle or Subtitle to a PO Box. Comparator: 7 while waiting, 15 once delivered. |
| PO Box | address, 5 mail slots | Receives packages. If powered when one arrives, one note is destroyed. Comparator: how full the mail slots are. |
| Voice Recorder | Paper or blank Subtitle, output | On a rising redstone edge, records the newest chat message said within 16 blocks. |
| Speaker | address, Subtitle | On a rising redstone edge, says one Subtitle in chat. With an address, it also says every `{"chat": ...}` message sent there. |
| Bulletin Board | address | Shows the last text sent to its address on all four sides. |
| Fax Machine | address, original, paper, 2 outputs | On a rising redstone edge, faxes a book, written book or recorded Subtitle to its address (the note isn't used up). Received faxes print onto Paper; a copy of a copy can't be faxed. |
| Writing Station | address, book, ink sac, feather, book and quill | Crafts a Book and Quill and writes every received message into it. Gives power 1 downwards while writing (locks a hopper below); once full (100 pages) it powers the sides with 15 instead, and a hopper can take the book. |
| Duplicator | original, blank, output | On a rising redstone edge, turns an original and a blank into 2 copies: Subtitle + Paper, renamed Name Tag + plain Name Tag, or signed note + unsigned note. |

- **Hoppers** can fill input slots and empty output slots, but they can't fill message and filter slots.
- **Side lights:** the sides of every block light up while it is powered. The side lights of networked blocks
  blink amber while the MQTT connection is down.
- **Reality Shards:** items from mods that the receiving side doesn't have arrive as Reality Shards, which show the
  original item id.

## Configuration

`config/mineqraftt.json`, or the Mod Menu config screen:

| Key | Default | |
|---|---|---|
| `brokerUrl` | `tcp://test.mosquitto.org:1883` | `ssl://host:port` for TLS |
| `username`, `password` | empty | optional |
| `topicPrefix` | empty | put in front of every topic, e.g. `myworld/` |

On a dedicated server, the server's config file is the one that counts.

## Testing: `/mqtt`

Needs operator rights (cheats on in singleplayer). Topics get the `topicPrefix`, just like note addresses.
Put topics with `/`, `#` or `+` in quotes.

| Command | |
|---|---|
| `/mqtt status` | connection, broker, username, prefix, and how many topics are subscribed |
| `/mqtt subscribe "farm/#"` | shows every message on the topic in chat for 10 seconds |
| `/mqtt publish "farm/door" {"message":"on","power":15}` | sends the rest of the line as the message |

## Message format

Every message is a JSON object. `sender` holds the name and UUID of whoever signed the note.

```jsonc
// Transmitter, on turning on and off ("power": 0). "message" is the message item, or null if the slot is empty.
// Receivers react to any message that has a "message" field (and passes their filter).
{"message": {"id": "minecraft:oak_planks", "count": 1}, "power": 15, "sender": {"name": "Steve", "uuid": "..."}}

// Logger
{"redstone": 7, "sender": {...}}

// Inventory Scanner: one entry per side that has a container
{"inventory": {"up": {"block": "minecraft:chest", "items": [{"slot": 0, "item": {"id": "minecraft:dirt", "count": 12}}]}}, "sender": {...}}

// Package Depot -> PO Box. "package" uses Minecraft's item format, components included.
{"package": {"id": "minecraft:shulker_box", "count": 1, "components": {...}}, "id": "<package uuid>", "sender": {...}}
// PO Box -> Package Depot, on the same topic: "I have room"
{"ack": "<package uuid>", "box": "<box uuid>"}
// Package Depot -> PO Box: only the first box that answered gets the package
{"granted": "<package uuid>", "box": "<box uuid>"}
```

From your own code:

- **Receiver:** `{"message": "on", "power": 15}` holds that level, `"power": 0` turns it off, and
  `{"message": "anything"}` without a power gives a 2-tick pulse. A Receiver with a filter needs `"message"` to be
  that item's JSON, or its name or id as text (`"oak_planks"`).
- **Speaker:** `{"chat": "Hello!", "name": "Bot"}`, at most 5 per second per Speaker.
- **Bulletin Board:** `{"text": "Hello!"}`. It also shows a `"chat"` or text `"message"` field, or else the whole message.
- **Fax Machine:** `{"fax": "Some text"}` prints a written book titled "Fax".
- **Writing Station:** any text in `"text"`, `"chat"` or `"message"` (or else the whole message) is appended, split into
  pages of up to 256 characters.
- **PO Box:** `scripts/send_package.py` delivers a package. Run it without arguments for a window.
- **Sealed PO Box:** it only accepts a package whose `sender.uuid` is its signer's UUID. This keeps mail apart, but
  it isn't security: anyone on the broker can write any sender.

## Building

Needs JDK 25 or newer: `./gradlew build`. The MQTT client (Eclipse Paho) is bundled inside the mod jar.
