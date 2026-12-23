#!/bin/bash
# Installs or updates the Minecraft server. Runs on the EC2 machine as root; server.sh copies it there.
# Usage: setup-server.sh <minecraft version> <fabric loader version> <mod jar> <owner name> <friend name>
set -euo pipefail

MC_VERSION=$1 LOADER_VERSION=$2 MOD_JAR=$3 OWNER=$4 FRIEND=$5
INSTALLER_VERSION=2.0.1
# AutoModpack sends the mods to players. It only has pre-releases for this Minecraft version, so its version is fixed here.
LIBRARY_MODS="fabric-api lithium ferrite-core chunky automodpack:5.0.0-rc.10"
DIR=/opt/minecraft

# Downloads a Modrinth mod for this Minecraft version and checks its hash. Takes the newest release unless given name:version.
download_mod() {
  python3 - "$1" "$MC_VERSION" "$2" <<'EOF'
import hashlib, json, pathlib, sys, urllib.parse, urllib.request

mod, game, folder = sys.argv[1:]
slug, _, wanted = mod.partition(":")

def get(url):
    request = urllib.request.Request(url, headers={"User-Agent": "minecraft-server-setup"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()

query = urllib.parse.urlencode({"loaders": '["fabric"]', "game_versions": json.dumps([game])})
versions = json.loads(get(f"https://api.modrinth.com/v2/project/{slug}/version?{query}"))
release = next((v for v in versions if (v["version_number"] == wanted if wanted else v["version_type"] == "release")), None)
if release is None:
    sys.exit(f"{slug} has no {wanted or 'release'} for Minecraft {game} yet. Nothing was changed.")
file = next((f for f in release["files"] if f["primary"]), release["files"][0])
data = get(file["url"])
if hashlib.sha512(data).hexdigest() != file["hashes"]["sha512"]:
    sys.exit(f"{slug}: the download does not match its published hash. Nothing was changed.")
(pathlib.Path(folder) / f"{slug}.jar").write_bytes(data)
print(f"  {slug} {release['version_number']}")
EOF
}

# Download everything before touching the running server.
staging=$(mktemp -d)
trap 'rm -rf "$staging"' EXIT
echo "Downloading for Minecraft $MC_VERSION:"
for mod in $LIBRARY_MODS; do download_mod "$mod" "$staging"; done
cp "$MOD_JAR" "$staging/project-forever.jar"
curl -fsSL -o "$staging/server" \
  "https://meta.fabricmc.net/v2/versions/loader/$MC_VERSION/$LOADER_VERSION/$INSTALLER_VERSION/server/jar"

dnf install -y -q java-25-amazon-corretto-headless
id minecraft &>/dev/null || useradd --system --create-home --home-dir "$DIR" minecraft
mkdir -p "$DIR/mods" "$DIR/backups" "$DIR/automodpack"

if ! grep -qs '^eula=true' "$DIR/eula.txt"; then
  read -rp "Do you accept the Minecraft EULA (https://aka.ms/MinecraftEULA)? [y/N] " answer
  [[ $answer == [yY] ]] || { echo "The server cannot run without it."; exit 1; }
  echo "eula=true" > "$DIR/eula.txt"
fi

if systemctl is-active -q minecraft; then systemctl stop minecraft; fi
if [[ -d $DIR/world ]]; then
  echo "Backing up the world first"
  tar -C "$DIR" -czf "$DIR/backups/world-$(date +%Y%m%d-%H%M%S).tgz" world
  find "$DIR/backups" -name 'world-*.tgz' | sort -r | tail -n +4 | xargs -r rm --
fi

install -m 644 "$staging"/*.jar "$DIR/mods/"
install -m 644 "$staging/server" "$DIR/fabric-server.jar"
if [[ ! -f $DIR/server.properties ]]; then
  cat > "$DIR/server.properties" <<'EOF'
motd=Project Forever
max-players=2
white-list=true
enforce-whitelist=true
view-distance=10
simulation-distance=6
EOF
fi
if [[ ! -f $DIR/automodpack/server.toml ]]; then
  # Players get every mod except Chunky, which only builds the map.
  cat > "$DIR/automodpack/server.toml" <<'EOF'
[modpack]
name = "Project Forever"
exclude = ["mods/chunky.jar"]

[groups.main]
from-server = ["mods/*.jar"]
selection = "REQUIRED"
EOF
fi
chown -R minecraft:minecraft "$DIR"

# The socket lets us type into the server console: echo "list" | sudo tee /run/minecraft.stdin
cat > /etc/systemd/system/minecraft.socket <<'EOF'
[Unit]
Description=Minecraft console input

[Socket]
ListenFIFO=/run/minecraft.stdin
SocketUser=minecraft
SocketMode=0600
RemoveOnStop=true
EOF

cat > /etc/systemd/system/minecraft.service <<'EOF'
[Unit]
Description=Minecraft server
Wants=network-online.target
Requires=minecraft.socket
After=network-online.target minecraft.socket

[Service]
User=minecraft
WorkingDirectory=/opt/minecraft
ExecStart=/usr/bin/java -Xms5G -Xmx5G -XX:+UseG1GC -jar fabric-server.jar nogui
Sockets=minecraft.socket
StandardInput=socket
StandardOutput=journal
StandardError=journal
Restart=on-failure
SuccessExitStatus=143
TimeoutStopSec=120

[Install]
WantedBy=multi-user.target
EOF

# Every minute, from 5 minutes after starting: after 5 checks in a row with nobody connected, power off. EC2 then stops billing for compute.
cat > /usr/local/bin/minecraft-idle-check <<'EOF'
#!/bin/bash
count_file=/run/minecraft-idle-count
if [[ -n $(ss -Htn state established '( sport = :25565 )') || -n $(who) ]]; then
  echo 0 > "$count_file"
  exit
fi
count=$(( $(cat "$count_file" 2>/dev/null || echo 0) + 1 ))
echo "$count" > "$count_file"
if (( count >= 5 )); then
  echo "Nobody connected for 5 checks, powering off"
  systemctl poweroff
fi
EOF
chmod 755 /usr/local/bin/minecraft-idle-check

cat > /etc/systemd/system/minecraft-idle.service <<'EOF'
[Unit]
Description=Power off when nobody is playing

[Service]
Type=oneshot
ExecStart=/usr/local/bin/minecraft-idle-check
EOF

cat > /etc/systemd/system/minecraft-idle.timer <<'EOF'
[Unit]
Description=Check for players every minute

[Timer]
OnActiveSec=5min
OnUnitActiveSec=1min
AccuracySec=1s

[Install]
WantedBy=timers.target
EOF

systemctl daemon-reload
systemctl enable -q --now minecraft.service minecraft-idle.timer
systemctl restart minecraft-idle.timer

echo "Starting the server"
run=$(systemctl show -p InvocationID --value minecraft)
for _ in $(seq 90); do
  if journalctl _SYSTEMD_INVOCATION_ID="$run" --no-pager | grep -q 'Done ('; then
    printf 'whitelist add %s\n' "$OWNER" "$FRIEND" > /run/minecraft.stdin
    echo "op $OWNER" > /run/minecraft.stdin
    sleep 5
    journalctl _SYSTEMD_INVOCATION_ID="$run" --no-pager -n 5 -o cat
    echo "Server is ready"
    exit
  fi
  sleep 2
done
journalctl -u minecraft --no-pager -n 30 -o cat
echo "The server did not finish starting. The log above shows why."
exit 1
