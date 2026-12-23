#!/bin/bash
# Points the domain at this machine each time it starts. Runs on the EC2 machine as root; server.sh sends it there.
# Usage: setup-address.sh <domain> <hosted zone id>
set -euo pipefail

cat > /usr/local/bin/minecraft-address <<'SCRIPT'
#!/bin/bash
set -euo pipefail
metadata=http://169.254.169.254/latest
token=$(curl -fsS -m 5 -X PUT -H "X-aws-ec2-metadata-token-ttl-seconds: 60" $metadata/api/token)
ip=$(curl -fsS -m 5 -H "X-aws-ec2-metadata-token: $token" $metadata/meta-data/public-ipv4)
aws route53 change-resource-record-sets --hosted-zone-id "$2" --output text --query ChangeInfo.Status --change-batch \
  '{"Changes":[{"Action":"UPSERT","ResourceRecordSet":{"Name":"'"$1"'","Type":"A","TTL":30,"ResourceRecords":[{"Value":"'"$ip"'"}]}}]}'
echo "$1 now points at $ip"
SCRIPT
chmod 755 /usr/local/bin/minecraft-address

cat > /etc/systemd/system/minecraft-address.service <<UNIT
[Unit]
Description=Point the domain at this machine
Wants=network-online.target
After=network-online.target

[Service]
Type=oneshot
ExecStart=/usr/local/bin/minecraft-address $1 $2
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
UNIT
systemctl daemon-reload
systemctl enable -q minecraft-address

# A newly attached role can take a minute to reach the machine.
for _ in $(seq 12); do
  if /usr/local/bin/minecraft-address "$1" "$2"; then exit; fi
  sleep 10
done
echo "Could not update the domain. The error is above."
exit 1
