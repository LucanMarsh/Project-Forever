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
- **Enchanted books:** villagers never offer them. Librarians offer their other trades instead.
- **First deaths:** if Lucan's first death is a creeper, Leif gets a suspicious stew. If Leif's first death is a baby zombie,
  Lucan gets one. Both players get a hidden achievement.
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

## Run the server on AWS

`aws/server.sh` runs the server on an EC2 machine from your Mac. You need the [AWS CLI](https://aws.amazon.com/cli/),
version 2.32 or newer, and the mod built (see [Build and test](#build-and-test)).

The script uses its own AWS sign-in, a profile named `minecraft`, so it stays separate from any other account on your
Mac. It opens your browser when you need to sign in. A sign-in lasts up to 12 hours. It only runs in
the AWS account set as `ACCOUNT` in the script.

Create the machine once. It shows the AWS account and asks before creating anything:

```bash
./aws/server.sh create
```

Install the server with both Minecraft player names. It asks you to accept the
[Minecraft EULA](https://aka.ms/MinecraftEULA), then prints the address to join:

```bash
./aws/server.sh install YourName FriendName
```

Only those two players can join, and the first one is the operator. It also installs Fabric API, Lithium, FerriteCore and Chunky.

| Command | What it does |
|---|---|
| `./aws/server.sh start` | Starts the machine and prints the address |
| `./aws/server.sh stop` | Saves the world and stops the machine |
| `./aws/server.sh ip` | Prints the address |
| `./aws/server.sh backup` | Copies the world and settings to `~/minecraft-backups` |
| `./aws/server.sh ssh` | Opens a terminal on the machine |

- **It turns itself off** after about 15 minutes with nobody connected. Run `start` before you play.
- **The address changes** each time the machine starts, so send your friend the new one.
- **Cost:** a stopped machine isn't charged for running time, but its 20 GB disk still is.
- **Updating the mod:** rebuild, then run `install` again. It backs up the world first and keeps the last 3 backups on the
  machine. Both of you need the new jar too.
- **Region and size:** `us-west-2` and `m8a.large`. Set `AWS_REGION` or `INSTANCE_TYPE` to change them. Use the same
  `AWS_REGION` for every command, and an Intel or AMD type with at least 8 GB of memory.

To type a server command, open a terminal with `./aws/server.sh ssh`. This one asks for the day count, then shows the reply
in the server log:

```bash
echo "days" | sudo tee /run/minecraft.stdin
sudo journalctl -u minecraft -n 5
```

## Settings

`/opt/minecraft/config/projectforever.json` on the server, created on first start. After changing it, run
`sudo systemctl restart minecraft`.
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
  "maxFireworks": 10,
  "lucan": "Player0",
  "leif": "Player1"
}
```

`lucan` and `leif` are your Minecraft names, for the first death achievements. Update them if either of you changes name.

To move an armour type to another stage, edit the lists in `src/main/resources/data/projectforever/tags/item/` and rebuild.

## Build and test

Needs Java 25.

```bash
./gradlew build                # makes build/libs/project-forever-1.0.0.jar
./gradlew runGameTest          # rules, on a test server
./gradlew runClientGameTest    # opens the game and takes screenshots
```
