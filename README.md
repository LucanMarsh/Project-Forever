# Project Forever

A Fabric mod for Minecraft 26.4.1. Armour unlocks as you and your friend spend Minecraft days together.

| Armour | Unlocks on day | Wait since the last one |
|---|---|---|
| Leather | 20 | 20 |
| Copper | 30 | 10 |
| Gold | 45 | 15 |
| Chainmail | 70 | 25 |
| Iron, turtle helmet | 110 | 40 |
| Diamond | 180 | 70 |
| Netherite | 295 | 115 |

After the 20 days without armour, each wait is about 1.6 times the one before.

- **Counting days:** time counts only while 2 players are online. A night you sleep through counts in full.
- **Always allowed:** elytra, shields, pumpkins and mob heads. Horse and wolf armour is not restricted.
- **Fireworks:** 10 per player. Rockets inside bundles and shulker boxes you carry count too. Extra rockets go back in the open chest, or on the ground.
- **Inventory tabs:** three small tabs at the top left of your survival inventory. Hover over one for details.
  - Days until the next armour. Red means paused.
  - Days played together.
  - Deaths for each player, including anyone offline.

  While the recipe book is open, only the armour tab shows, above the book.
- **`/days`:** shows progress. Operators can correct it with `/days set <days>`.

![Tabs beside the inventory](docs/tracker.png)

![Unlock popup](docs/unlock.png)

## Install on both computers

1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.4.1 from <https://fabricmc.net/use/installer/>.
2. Put these in your Minecraft `mods` folder:
   - `build/libs/project-forever-1.0.0.jar`
   - Fabric API `0.170.1+26.4.1` from <https://modrinth.com/mod/fabric-api>

Both of you need the mod to see the tabs. Joining without it has not been tested.

## Install on Lightsail

Use an Ubuntu instance with at least 4 GB of memory. In its **Networking** tab, attach a static IP and open TCP port 25565.

Copy the two jars from above to the server's home folder, then run this on the server:

```bash
sudo apt update && sudo apt install -y openjdk-25-jre-headless
sudo useradd --system --create-home --home-dir /opt/minecraft minecraft
sudo -u minecraft mkdir -p /opt/minecraft/mods
sudo install -o minecraft -g minecraft -m 644 project-forever-*.jar fabric-api-*.jar /opt/minecraft/mods/
sudo -u minecraft curl -fLo /opt/minecraft/fabric-server.jar \
  https://meta.fabricmc.net/v2/versions/loader/26.4.1/0.20.1/2.0.1/server/jar
```

Read the [Minecraft EULA](https://aka.ms/MinecraftEULA). If you accept it:

```bash
echo "eula=true" | sudo -u minecraft tee /opt/minecraft/eula.txt
```

Start it once by hand to set who can join. This opens the server console:

```bash
sudo -u minecraft sh -c 'cd /opt/minecraft && java -Xmx3G -jar fabric-server.jar nogui'
```

When the log says `Done`, type these with your own player names. `op` lets you use `/days set`. `stop` saves and closes:

```
whitelist on
whitelist add YourName
whitelist add FriendName
op YourName
stop
```

Create the service so the server starts on boot and saves the world when it stops:

```bash
sudo tee /etc/systemd/system/minecraft.service > /dev/null <<'EOF'
[Unit]
Description=Minecraft server
After=network-online.target
Wants=network-online.target

[Service]
User=minecraft
WorkingDirectory=/opt/minecraft
ExecStart=/usr/bin/java -Xms1G -Xmx3G -jar fabric-server.jar nogui
Restart=on-failure
SuccessExitStatus=143
TimeoutStopSec=120

[Install]
WantedBy=multi-user.target
EOF
sudo systemctl enable --now minecraft
journalctl -u minecraft -f
```

The server is ready when the log says `Done`. Join with the instance's static IP.

## Settings

`config/projectforever.json` in the server folder, created on first start. Restart after changing it.
Each armour must unlock later than the one before it, or the server will not start.

```json
{
  "playersRequired": 2,
  "unlockDays": {
    "leather": 20,
    "copper": 30,
    "gold": 45,
    "chainmail": 70,
    "iron": 110,
    "diamond": 180,
    "netherite": 295
  },
  "maxFireworks": 10
}
```

To move an armour type to another stage, edit the lists in `src/main/resources/data/projectforever/tags/item/` and rebuild.

## Build and test

Needs Java 25.

```bash
./gradlew build                # makes build/libs/project-forever-1.0.0.jar
./gradlew runGameTest          # rules, on a test server
./gradlew runClientGameTest    # opens the game and takes screenshots
```
