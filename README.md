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
  Lucan gets one. Both players get a hidden achievement. If a player's first death is anything else, their chance is gone
  for good.
- **Inventory tabs:** three small tabs at the top left of your survival inventory. Hover over one for details.
  - Days until the next armour. Red means paused.
  - Days played together.
  - Deaths for each player, including anyone offline.

  While the recipe book is open, only the armour tab shows, above the book.
- **`/days`:** shows progress. Operators can correct it with `/days set <days>`.

![Tabs beside the inventory](docs/tracker.png)

![Unlock popup](docs/unlock.png)

## Join the server

You need Minecraft: Java Edition and the official Minecraft Launcher. Set this up once. After that, the server sends you
the mod and its updates.

### 1. Install Fabric

Fabric lets Minecraft load mods.

1. Open the Minecraft Launcher, play version **26.4.1** once, then close the game and the launcher.
2. Download the installer from <https://fabricmc.net/use/installer/>:
   - **Windows:** click **Download for Windows**.
   - **Mac:** click **Download installer (Universal/.JAR)**. If it won't open, follow
     [Fabric's Mac guide](https://docs.fabricmc.net/players/installing-fabric/macos). You may need to install Java first.
3. Open the installer. Choose Minecraft **26.4.1** and loader **0.20.1** or newer, keep **Create Profile** ticked, then
   click **Install**.

### 2. Add AutoModpack

AutoModpack downloads the rest of the mods from the server.

1. Download [automodpack-5.0.0-rc.10.jar](https://modrinth.com/mod/automodpack/version/5.0.0-rc.10).
2. Open your Minecraft folder:
   - **Windows:** press `Windows + R`, type `%appdata%\.minecraft`, then press Enter.
   - **Mac:** in Finder, press `Command + Shift + G`, type `~/Library/Application Support/minecraft`, then press Return.
3. Open the `mods` folder. If there isn't one, create it and name it `mods`.
4. Move the file you downloaded into it. Don't unzip it.

### 3. Join

1. Open the Minecraft Launcher, choose the **Fabric** profile next to the Play button, then click **Play**.
2. Ask Lucan for the server address. It ends in a long code, which lets AutoModpack check that it has reached the right
   server.
3. Go to **Multiplayer**, then **Add Server**. Paste the whole address, including the code.
4. Join the server. If it is off, the first try fails and turns it on. Wait a minute or two, then try again.
5. AutoModpack shows the mods it wants to download. It warns that one wasn't found on Modrinth or CurseForge. That one
   should be `project-forever.jar`, our own mod. Tick **Trust this modpack from now on** so later updates install by
   themselves, then accept the download.
6. When it finishes, close the game.
7. Open the **Fabric** profile again and join.

Open your inventory. If you see three small tabs at the top left, you're done.

### If something goes wrong

| What you see | What to do |
|---|---|
| Can't connect | The server is starting. Wait a minute or two and try again |
| "Install the AutoModpack mod to get this server's modpack!" | You opened the normal profile, or the file isn't in `mods`. Choose the **Fabric** profile and check step 2 |
| "You are not white-listed on this server!" | Ask Lucan to check your Minecraft name |
| AutoModpack asks for a fingerprint | Paste the part of the address after `#amp2=` |
| "Certificate mismatch" | Stop and ask Lucan. Don't remove the pin |
| No tabs in your inventory | Close Minecraft fully, then open the **Fabric** profile again |

## Run the server on AWS

`aws/server.sh` runs the server on an EC2 machine from your Mac. You need the [AWS CLI](https://aws.amazon.com/cli/),
version 2.32 or newer, and the mod built (see [Build and test](#build-and-test)).

The script uses its own AWS sign-in, a profile named `minecraft`, so it stays separate from any other account on your
Mac. It opens your browser when you need to sign in. A sign-in lasts up to 12 hours. It only runs in
the AWS account set in `aws/settings.env`.

Copy `aws/settings.example.env` to `aws/settings.env` and fill in your account number. Git ignores that file.

Create the machine once. It shows the AWS account and asks before creating anything:

```bash
./aws/server.sh create
```

Install the server with both Minecraft player names. It asks you to accept the
[Minecraft EULA](https://aka.ms/MinecraftEULA), then prints the address to join:

```bash
./aws/server.sh install YourName FriendName
```

Only those two players can join, and the first one is the operator. It also installs Fabric API, Lithium, FerriteCore, Chunky
and AutoModpack.

| Command | What it does |
|---|---|
| `./aws/server.sh address` | Sets up the domain and automatic start. Needed once |
| `./aws/server.sh costs` | Sets up the monthly cost email. Needed once |
| `./aws/server.sh start` | Starts the machine and prints its IP address |
| `./aws/server.sh stop` | Saves the world and stops the machine |
| `./aws/server.sh ip` | Prints the IP address |
| `./aws/server.sh backup` | Copies the world, settings and server identity to `~/minecraft-backups` |
| `./aws/server.sh ssh` | Opens a terminal on the machine |

- **Address:** the domain set as `DOMAIN` in `aws/settings.env`. The machine points it at itself each time it starts. Keep it
  private: anyone who looks it up can turn the server on, which costs money. To print the full address to give a player,
  type `amp invite <address>` as a server command.
- **It turns itself on** when Minecraft looks up that address, including from the multiplayer server list. The first try
  fails while it starts, so try again after a minute or two. `start` does the same by hand.
- **It turns itself off** about 5 minutes after the last player leaves, or about 10 minutes after starting if nobody joins.
- **Cost:** a stopped machine isn't charged for running time, but its 20 GB disk still is.
- **Monthly cost email:** on the 2nd, `EMAIL` in `aws/settings.env` gets last month's costs, split in half. It counts all EC2
  costs in the server's region and all Route 53 costs in the account, so don't use those for anything else.
- **Updating the mod:** rebuild, then run `install` again. It backs up the world first and keeps the last 3 backups on the
  machine. Your games download the new version the next time you open them.
- **Mods sent to players:** AutoModpack sends everything in the server's `mods` folder except Chunky. Its version is fixed in
  `aws/setup-server.sh`, because only pre-releases support Minecraft 26.4.1. Change it there to update it, and replace the
  file in both players' `mods` folders.
- **Server identity:** the code in the join address comes from `/opt/minecraft/automodpack/credentials`. Losing that folder
  means both players need a new address.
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
  "lucan": "",
  "leif": ""
}
```

`lucan` and `leif` are your Minecraft names, for the first death achievements. While they are blank, those are off.

To move an armour type to another stage, edit the lists in `src/main/resources/data/projectforever/tags/item/` and rebuild.

## Build and test

Needs Java 25.

```bash
./gradlew build                # makes build/libs/project-forever-1.0.0.jar
./gradlew runGameTest          # rules, on a test server
./gradlew runClientGameTest    # opens the game and takes screenshots
```
