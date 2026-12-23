#!/bin/bash
# Runs the Minecraft server on EC2 from your Mac. Needs the AWS CLI. Asks you to sign in when needed.
#   ./aws/server.sh create                    make the machine (once)
#   ./aws/server.sh install <you> <friend>    install, or update after a rebuild
#   ./aws/server.sh address                   use the domain, and start when someone tries to join (once)
#   ./aws/server.sh costs                     email last month's costs on the 2nd of each month (once)
#   ./aws/server.sh start | stop | ip
#   ./aws/server.sh backup                    copy the world to ~/minecraft-backups
#   ./aws/server.sh ssh [command]
set -euo pipefail
cd "$(dirname "$0")/.."

# Always uses its own sign-in, so it never picks up another AWS account set up on this Mac.
unset AWS_ACCESS_KEY_ID AWS_SECRET_ACCESS_KEY AWS_SESSION_TOKEN
export AWS_PROFILE=minecraft AWS_REGION=${AWS_REGION:-us-west-2} AWS_PAGER=""
# Needs an Intel or AMD type (create uses an x86_64 image) with at least 8 GB, since Minecraft gets 5 GB.
INSTANCE_TYPE=${INSTANCE_TYPE:-m8a.large}
ACCOUNT='' DOMAIN='' EMAIL=''
# Sets ACCOUNT, DOMAIN and EMAIL. Not in Git, so they stay private.
[[ ! -f aws/settings.env ]] || source aws/settings.env
NAME=minecraft-server
KEY=~/.ssh/$NAME.pem

die() { echo "$*" >&2; exit 1; }

# Signs in if needed, and refuses to run in any AWS account but the one that holds the server.
sign_in() {
  local account
  [[ $ACCOUNT =~ ^[0-9]{12}$ ]] || die "Copy aws/settings.example.env to aws/settings.env and fill it in."
  aws sts get-caller-identity &> /dev/null || aws login
  account=$(aws sts get-caller-identity --query Account --output text)
  [[ $account == "$ACCOUNT" ]] || die "Signed in to AWS account $account, but the server belongs in $ACCOUNT. Run: aws login --profile $AWS_PROFILE"
}

instance_field() {
  aws ec2 describe-instances --query "Reservations[].Instances[].[$1]" --output text \
    --filters "Name=tag:Name,Values=$NAME" "Name=instance-state-name,Values=pending,running,stopping,stopped"
}

instance_id() {
  local id
  id=$(instance_field InstanceId)
  [[ $id == i-* && $id != *$'\n'* ]] || die "Expected one machine named $NAME in $AWS_REGION, found: ${id:-none}"
  echo "$id"
}

address() {
  local ip
  ip=$(instance_field PublicIpAddress)
  [[ $ip == *.* ]] || die "The server is not running. Start it with: ./aws/server.sh start"
  echo "$ip"
}

# Allows SSH from the network you are on now, and from nowhere else.
allow_my_ip() {
  local group old
  group=$(aws ec2 describe-security-groups --filters "Name=group-name,Values=$NAME" --query 'SecurityGroups[0].GroupId' --output text)
  old=$(aws ec2 describe-security-group-rules --filters "Name=group-id,Values=$group" \
    --query 'SecurityGroupRules[?FromPort==`22` && !IsEgress].SecurityGroupRuleId' --output text)
  # shellcheck disable=SC2086 # one argument per rule
  [[ -z $old ]] || aws ec2 revoke-security-group-ingress --group-id "$group" --security-group-rule-ids $old > /dev/null
  aws ec2 authorize-security-group-ingress --group-id "$group" --protocol tcp --port 22 \
    --cidr "$(curl -4 -fsS https://checkip.amazonaws.com)/32" > /dev/null
}

SSH_OPTIONS=(-i "$KEY" -o StrictHostKeyChecking=accept-new -o HostKeyAlias="$NAME" -o ConnectTimeout=15)

create() {
  local account vpc group
  [[ -z $(instance_field InstanceId) ]] || die "A machine named $NAME already exists in $AWS_REGION."
  account=$(aws sts get-caller-identity --query '[Account,Arn]' --output text)
  echo "Account: $account"
  echo "Creates: one $INSTANCE_TYPE machine with a 20 GB disk in $AWS_REGION, a firewall group and an SSH key"
  read -rp "Create it in this account? [y/N] " answer
  [[ $answer == [yY] ]] || exit 1

  vpc=$(aws ec2 describe-vpcs --filters Name=is-default,Values=true --query 'Vpcs[0].VpcId' --output text)
  [[ $vpc == vpc-* ]] || die "This region has no default network. Make one with: aws ec2 create-default-vpc --region $AWS_REGION"

  if [[ ! -f $KEY ]]; then
    (umask 077 && aws ec2 create-key-pair --key-name "$NAME" --key-type ed25519 --query KeyMaterial --output text > "$KEY.new")
    mv "$KEY.new" "$KEY"
    chmod 400 "$KEY"
  fi

  group=$(aws ec2 describe-security-groups --filters "Name=group-name,Values=$NAME" --query 'SecurityGroups[0].GroupId' --output text)
  if [[ $group != sg-* ]]; then
    group=$(aws ec2 create-security-group --group-name "$NAME" --description "Minecraft server" --vpc-id "$vpc" --query GroupId --output text)
    aws ec2 authorize-security-group-ingress --group-id "$group" --protocol tcp --port 25565 --cidr 0.0.0.0/0 > /dev/null
  fi

  aws ec2 run-instances --instance-type "$INSTANCE_TYPE" --key-name "$NAME" --security-group-ids "$group" \
    --image-id resolve:ssm:/aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64 \
    --instance-initiated-shutdown-behavior stop \
    --metadata-options HttpTokens=required \
    --block-device-mappings 'DeviceName=/dev/xvda,Ebs={VolumeSize=20,VolumeType=gp3,Encrypted=true,DeleteOnTermination=false}' \
    --tag-specifications "ResourceType=instance,Tags=[{Key=Name,Value=$NAME}]" "ResourceType=volume,Tags=[{Key=Name,Value=$NAME}]" \
    > /dev/null
  aws ec2 wait instance-status-ok --instance-ids "$(instance_id)"
  echo "Ready. Next: ./aws/server.sh install <you> <friend>"
}

install_server() {
  [[ $# == 2 ]] || die "Usage: ./aws/server.sh install <your player name> <friend's player name>"
  local owner=$1 friend=$2 name ip minecraft loader jar
  for name in "$owner" "$friend"; do
    [[ $name =~ ^[A-Za-z0-9_]{3,16}$ ]] || die "Not a Minecraft Java player name: $name"
  done
  minecraft=$(sed -n 's/^minecraft_version=//p' gradle.properties)
  loader=$(sed -n 's/^loader_version=//p' gradle.properties)
  jar=build/libs/project-forever-$(sed -n 's/^version=//p' gradle.properties).jar
  [[ -f $jar ]] || die "$jar is missing. Build it with: ./gradlew build"
  ip=$(address)
  allow_my_ip
  scp "${SSH_OPTIONS[@]}" "$jar" "ec2-user@$ip:project-forever.jar"
  scp "${SSH_OPTIONS[@]}" aws/setup-server.sh "ec2-user@$ip:"
  ssh -t "${SSH_OPTIONS[@]}" "ec2-user@$ip" \
    "sudo bash setup-server.sh '$minecraft' '$loader' project-forever.jar '$owner' '$friend'"
  echo "Join at: $ip"
}

# Needs the domain registered in this account with Route 53, which creates its hosted zone.
set_up_address() {
  local id ip zone log_arn profile_arn
  [[ $DOMAIN == *.* ]] || die "Set DOMAIN in aws/settings.env first."
  id=$(instance_id)
  ip=$(address)
  zone=$(aws route53 list-hosted-zones-by-name --dns-name "$DOMAIN" --max-items 1 \
    --query "HostedZones[?Name=='$DOMAIN.'].Id" --output text)
  zone=${zone#/hostedzone/}
  [[ $zone == Z* ]] || die "$DOMAIN is not ready in Route 53 yet."

  aws cloudformation deploy --region us-east-1 --stack-name "$NAME" --template-file aws/address.yaml \
    --capabilities CAPABILITY_IAM --no-fail-on-empty-changeset \
    --parameter-overrides "Domain=$DOMAIN" "ZoneId=$zone" "InstanceId=$id" "ServerRegion=$AWS_REGION"
  log_arn=$(stack_output QueryLogArn)
  profile_arn=$(stack_output ServerProfileArn)

  if [[ -z $(aws route53 list-query-logging-configs --hosted-zone-id "$zone" --query 'QueryLoggingConfigs[].Id' --output text) ]]; then
    aws route53 create-query-logging-config --hosted-zone-id "$zone" --cloud-watch-logs-log-group-arn "${log_arn%:\*}" > /dev/null
  fi
  if [[ $(instance_field IamInstanceProfile.Arn) != "$profile_arn" ]]; then
    aws ec2 associate-iam-instance-profile --instance-id "$id" --iam-instance-profile "Arn=$profile_arn" > /dev/null
  fi

  allow_my_ip
  ssh "${SSH_OPTIONS[@]}" "ec2-user@$ip" "sudo bash -s '$DOMAIN' '$zone'" < aws/setup-address.sh
  echo "Join at: $DOMAIN"
}

set_up_costs() {
  [[ $EMAIL == *@*.* ]] || die "Set EMAIL in aws/settings.env first."
  aws cloudformation deploy --region us-east-1 --stack-name "$NAME-costs" --template-file aws/costs.yaml \
    --capabilities CAPABILITY_IAM --no-fail-on-empty-changeset --parameter-overrides "Email=$EMAIL" "ServerRegion=$AWS_REGION"
  echo "AWS sent an email to $EMAIL. Click the link in it to start getting the costs."
}

stack_output() {
  aws cloudformation describe-stacks --region us-east-1 --stack-name "$NAME" \
    --query "Stacks[0].Outputs[?OutputKey=='$1'].OutputValue" --output text
}

backup() {
  local ip file
  ip=$(address)
  allow_my_ip
  mkdir -p ~/minecraft-backups
  file=~/minecraft-backups/world-$(date +%Y%m%d-%H%M%S).tgz
  read -rp "This disconnects anyone playing for about a minute. Continue? [y/N] " answer
  [[ $answer == [yY] ]] || exit 1
  # shellcheck disable=SC2029 # nothing here expands on the Mac
  ssh "${SSH_OPTIONS[@]}" "ec2-user@$ip" \
    'sudo systemctl stop minecraft; sudo tar -C /opt/minecraft -cz world config automodpack/credentials; code=$?; sudo systemctl start minecraft; exit $code' > "$file.part"
  tar -tzf "$file.part" > /dev/null
  mv "$file.part" "$file"
  echo "Saved $file"
}

case ${1:-} in
  create|install|address|costs|start|stop|ip|backup|ssh) sign_in ;;
esac

case ${1:-} in
  create) create ;;
  install) shift; install_server "$@" ;;
  address) set_up_address ;;
  costs) set_up_costs ;;
  start)
    id=$(instance_id)
    aws ec2 start-instances --instance-ids "$id" > /dev/null
    aws ec2 wait instance-running --instance-ids "$id"
    echo "Join in about a minute at: $(address)" ;;
  stop) aws ec2 stop-instances --instance-ids "$(instance_id)" > /dev/null; echo "Saving the world and stopping" ;;
  ip) address ;;
  backup) backup ;;
  ssh) shift; ip=$(address); allow_my_ip; ssh "${SSH_OPTIONS[@]}" "ec2-user@$ip" "$@" ;;
  *) sed -n '2,/^set/p' "$0" | sed '$d; s/^# \{0,1\}//'; exit 1 ;;
esac
