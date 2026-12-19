#!/usr/bin/env bash
# Install the Idea Catcher API on a Debian or Ubuntu VPS and start it.
#
# First run, from a copy of this script (the repo itself is cloned for you):
#   sudo bash install.sh https://github.com/you/Ideacatcher.git
#   sudo bash install.sh https://github.com/you/Ideacatcher.git main
#
# Later runs pull that same repo, rebuild, and restart:
#   sudo bash /opt/ideacatcher/src/deploy/install.sh
#
# The git URL has to be reachable from the VPS. A public HTTPS URL works.
# A private SSH URL uses the root account's SSH key.
#
# This does not remove other software already on the machine. If something
# else is listening on port 8080, stop that program first.

set -euo pipefail

if [[ "${IDEACATCHER_REEXEC:-}" != "1" ]]; then
    if [[ ! -f "$0" ]]; then
        echo "Run this from the script file: sudo bash install.sh <git-url>" >&2
        exit 1
    fi
    install -m 700 "$0" /tmp/ideacatcher-install.sh
    export IDEACATCHER_REEXEC=1
    exec bash /tmp/ideacatcher-install.sh "$@"
fi

if [[ "$(id -u)" -ne 0 ]]; then
    echo "Run this script as root: sudo bash install.sh <git-url>" >&2
    exit 1
fi

if ! command -v apt-get >/dev/null 2>&1; then
    echo "This installer supports Debian and Ubuntu. The VPS image needs to use apt." >&2
    exit 1
fi

SRC=/opt/ideacatcher/src
APP=/opt/ideacatcher/app
ENV_FILE=/etc/ideacatcher.env
SOURCE_FILE=/opt/ideacatcher/source.conf
UNIT=/etc/systemd/system/ideacatcher.service
REPO_URL="${1:-}"
BRANCH="${2:-}"

read_conf() {
    local key="$1"
    local line
    line=$(grep -E "^${key}=" "$SOURCE_FILE" | tail -n 1 || true)
    printf '%s' "${line#*=}"
}

read_env() {
    local key="$1"
    local line
    line=$(grep -E "^${key}=" "$ENV_FILE" | tail -n 1 || true)
    if [[ -z "$line" ]]; then
        echo "Missing ${key} in ${ENV_FILE}" >&2
        exit 1
    fi
    local value="${line#*=}"
    # systemd strips one pair of surrounding quotes before the service sees the value.
    if [[ "$value" == \"*\" || "$value" == \'*\' ]]; then
        value="${value:1:${#value}-2}"
    fi
    printf '%s' "$value"
}

if [[ -z "$REPO_URL" && -f "$SOURCE_FILE" ]]; then
    REPO_URL=$(read_conf REPO_URL)
    if [[ -z "$BRANCH" ]]; then
        BRANCH=$(read_conf BRANCH)
    fi
fi

if [[ -z "$REPO_URL" ]]; then
    echo "Usage: sudo bash install.sh <git-url> [branch]" >&2
    exit 1
fi

if [[ ! "$REPO_URL" =~ ^(https://|ssh://|git://|git@) ]]; then
    echo "The git URL needs to start with https://, ssh://, git://, or git@" >&2
    exit 1
fi

echo "==> Installing packages"
export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y git curl ca-certificates openssl postgresql iproute2
if apt-cache show openjdk-21-jdk >/dev/null 2>&1; then
    apt-get install -y openjdk-21-jdk
fi

java_home=""
find_java21() {
    local candidate resolved
    shopt -s nullglob
    for candidate in /usr/lib/jvm/java-21-openjdk-*/bin/java /opt/ideacatcher/jdk/bin/java; do
        if [[ -x "$candidate" ]]; then
            resolved=$(dirname "$(dirname "$(readlink -f "$candidate")")")
            if "$resolved/bin/java" -version 2>&1 | grep -q 'version "21'; then
                java_home="$resolved"
                shopt -u nullglob
                return 0
            fi
        fi
    done
    shopt -u nullglob
    return 1
}

if ! find_java21; then
    echo "==> Installing Temurin 21"
    arch=$(dpkg --print-architecture)
    case "$arch" in
        amd64) temurin_arch=x64 ;;
        arm64) temurin_arch=aarch64 ;;
        *)
            echo "No Java 21 package is available, and ${arch} is not a supported Temurin architecture." >&2
            exit 1
            ;;
    esac
    tmp=$(mktemp -d)
    curl -fsSL \
        "https://api.adoptium.net/v3/binary/latest/21/ga/linux/${temurin_arch}/jdk/hotspot/normal/eclipse?project=jdk" \
        -o "$tmp/jdk.tar.gz"
    mkdir -p /opt/ideacatcher/jdk
    tar -xzf "$tmp/jdk.tar.gz" -C /opt/ideacatcher/jdk --strip-components=1
    rm -rf "$tmp"
    find_java21 || {
        echo "Java 21 was not found after installing Temurin." >&2
        exit 1
    }
fi
echo "==> Using Java at ${java_home}"

if ! id ideacatcher >/dev/null 2>&1; then
    useradd --system --home-dir /opt/ideacatcher --shell /usr/sbin/nologin ideacatcher
fi
mkdir -p /opt/ideacatcher
chown ideacatcher:ideacatcher /opt/ideacatcher

mem_kb=$(awk '/MemTotal/ {print $2}' /proc/meminfo)
if [[ "${mem_kb:-0}" -lt 1500000 ]]; then
    echo "Warning: this VPS has less than 1.5 GB of RAM. The build is capped at 768 MB and may still struggle." >&2
fi

echo "==> Fetching ${REPO_URL}"
git_repo() {
    git -c safe.directory="$SRC" -C "$SRC" "$@"
}

if [[ ! -d "$SRC/.git" ]]; then
    rm -rf "$SRC"
    if [[ -n "$BRANCH" ]]; then
        git clone --branch "$BRANCH" "$REPO_URL" "$SRC"
    else
        git clone "$REPO_URL" "$SRC"
    fi
else
    git_repo remote set-url origin "$REPO_URL"
    git_repo fetch --prune origin
    if [[ -z "$BRANCH" ]]; then
        BRANCH=$(git_repo rev-parse --abbrev-ref HEAD)
    fi
    git_repo checkout -B "$BRANCH" "origin/${BRANCH}"
fi

if [[ -z "$BRANCH" ]]; then
    BRANCH=$(git_repo rev-parse --abbrev-ref HEAD)
fi
printf 'REPO_URL=%s\nBRANCH=%s\n' "$REPO_URL" "$BRANCH" > "$SOURCE_FILE"
chmod 600 "$SOURCE_FILE"

if [[ ! -f "$ENV_FILE" ]]; then
    echo "==> Creating ${ENV_FILE}"
    jwt_secret=$(openssl rand -hex 32)
    db_password=$(openssl rand -hex 24)
    printf '%s\n' \
        "PORT=8080" \
        "JWT_SECRET=${jwt_secret}" \
        "JWT_ISSUER=ideacatcher" \
        "JWT_AUDIENCE=ideacatcher-app" \
        "DB_URL=jdbc:postgresql://127.0.0.1:5432/ideacatcher" \
        "DB_USER=ideacatcher" \
        "DB_PASSWORD=${db_password}" \
        > "$ENV_FILE"
    chmod 600 "$ENV_FILE"
fi

db_password=$(read_env DB_PASSWORD)
port=$(read_env PORT)

echo "==> Preparing PostgreSQL"
systemctl enable --now postgresql
role_sql=$(mktemp)
chmod 600 "$role_sql"
cat > "$role_sql" <<SQL
DO \$\$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ideacatcher') THEN
        CREATE ROLE ideacatcher LOGIN PASSWORD '${db_password}';
    ELSE
        ALTER ROLE ideacatcher WITH LOGIN PASSWORD '${db_password}';
    END IF;
END
\$\$;
SQL
runuser -u postgres -- psql -v ON_ERROR_STOP=1 -d postgres -f "$role_sql"
rm -f "$role_sql"
if ! runuser -u postgres -- psql -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = 'ideacatcher'" | grep -qx 1; then
    runuser -u postgres -- createdb --owner=ideacatcher ideacatcher
fi
runuser -u postgres -- psql -d postgres -v ON_ERROR_STOP=1 -c "ALTER DATABASE ideacatcher OWNER TO ideacatcher;"
runuser -u postgres -- psql -d ideacatcher -v ON_ERROR_STOP=1 -c "GRANT ALL ON SCHEMA public TO ideacatcher;"

# pg_isready never logs in. The first matching rule wins, so password login
# for this app has to come before a catch-all ident, peer, or reject rule.
hba_file=$(runuser -u postgres -- psql -d postgres -tAc "SHOW hba_file" | tr -d '[:space:]')
hba_rule="host ideacatcher ideacatcher 127.0.0.1/32 md5"
if [[ -z "$hba_file" || ! -f "$hba_file" ]]; then
    echo "Could not find pg_hba.conf." >&2
    exit 1
fi
if ! grep -qxF "$hba_rule" "$hba_file"; then
    hba_tmp=$(mktemp)
    { printf '%s\n' "$hba_rule"; cat "$hba_file"; } > "$hba_tmp"
    cat "$hba_tmp" > "$hba_file"
    rm -f "$hba_tmp"
    systemctl reload postgresql
fi
echo "==> Checking the database login"
if ! PGPASSWORD="$db_password" PGSSLMODE=disable timeout 15 psql -h 127.0.0.1 -U ideacatcher -d ideacatcher -v ON_ERROR_STOP=1 -c "SELECT 1" >/dev/null; then
    echo "PostgreSQL rejected the ideacatcher login on 127.0.0.1. The API will not open port ${port} until this works." >&2
    exit 1
fi

echo "==> Building the server"
chown -R ideacatcher:ideacatcher "$SRC"
sed -i 's/\r$//' "$SRC/gradlew"
chmod +x "$SRC/gradlew"
runuser -u ideacatcher -- env \
    HOME=/opt/ideacatcher \
    JAVA_HOME="$java_home" \
    PATH="${java_home}/bin:/usr/bin:/bin" \
    bash -c 'cd "$1" && ./gradlew --no-daemon :server:installDist -PserverOnly=true -Dorg.gradle.jvmargs="-Xmx768m -Dfile.encoding=UTF-8"' \
    bash "$SRC"

if [[ ! -x "$SRC/server/build/install/server/bin/server" ]]; then
    echo "The build finished without producing ${SRC}/server/build/install/server/bin/server" >&2
    exit 1
fi

systemctl stop ideacatcher >/dev/null 2>&1 || true
if ss -ltn "sport = :${port}" | grep -q LISTEN; then
    systemctl start ideacatcher >/dev/null 2>&1 || true
    echo "Port ${port} is already in use by another program. Stop it, then run this script again." >&2
    ss -ltnp "sport = :${port}" || true
    exit 1
fi

echo "==> Installing the service"
rm -rf "$APP"
mkdir -p "$APP"
cp -a "$SRC/server/build/install/server/." "$APP/"
chown -R ideacatcher:ideacatcher "$APP"
chmod +x "$APP/bin/server"

pg_isready=$(command -v pg_isready)
if [[ -z "$pg_isready" ]]; then
    echo "PostgreSQL is installed, but pg_isready is not on PATH." >&2
    exit 1
fi
cat > "$UNIT" <<EOF
[Unit]
Description=Idea Catcher API
After=network.target postgresql.service
Wants=postgresql.service

[Service]
User=ideacatcher
Group=ideacatcher
WorkingDirectory=${APP}
Environment=JAVA_HOME=${java_home}
Environment=PATH=${java_home}/bin:/usr/local/bin:/usr/bin:/bin
EnvironmentFile=${ENV_FILE}
ExecStartPre=${pg_isready} -q -h 127.0.0.1 -p 5432
ExecStart=${APP}/bin/server
Restart=on-failure
RestartSec=3
StartLimitIntervalSec=60
StartLimitBurst=20
NoNewPrivileges=true

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable ideacatcher
systemctl restart ideacatcher

echo "==> Waiting for the API"
ready=0
for _ in $(seq 1 45); do
    if curl -fsS --connect-timeout 2 --max-time 5 "http://127.0.0.1:${port}/api/health" >/dev/null; then
        ready=1
        break
    fi
    sleep 1
done

if [[ "$ready" -ne 1 ]]; then
    echo "The service did not answer on port ${port}." >&2
    systemctl status ideacatcher --no-pager || true
    journalctl -u ideacatcher -n 80 --no-pager || true
    exit 1
fi

address=$(hostname -I 2>/dev/null | awk '{print $1}' || true)
echo
echo "Idea Catcher is running."
echo "  Health check on the VPS:  curl http://127.0.0.1:${port}/api/health"
if [[ -n "${address}" ]]; then
    echo "  From your machine:        curl http://${address}:${port}/api/health"
fi
echo "  Logs:                     journalctl -u ideacatcher -f"
echo
echo "An empty database is filled with the sample account lorna@ideacatcher.app / password."
echo "Change that password or delete the account before anyone else can reach this server."
echo "Allow port ${port} in the IONOS firewall if the health check works here but not from outside."
echo "Run this script again to pull the latest commit and restart."
