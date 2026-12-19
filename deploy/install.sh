#!/usr/bin/env bash
# Install the Idea Catcher API on a Debian or Ubuntu VPS and start it.
#
# Paste this whole file into a root shell, or run:
#   sudo bash deploy/install.sh
#
# The script clones https://github.com/JordanTPhysics/IdeaCatcher.git
# unless a different git URL is passed as the first argument.
#
# A clean retry that removes the previous Idea Catcher service, checkout,
# env file, database, and role, then installs again:
#   sudo IDEACATCHER_RESET=1 bash deploy/install.sh
#
# Later runs pull the saved repo, rebuild, and restart without wiping data:
#   sudo bash /opt/ideacatcher/src/deploy/install.sh
#
# This does not remove other software already on the machine. If something
# else is listening on port 8080, stop that program first.

set -euo pipefail

DEFAULT_REPO_URL="https://github.com/JordanTPhysics/IdeaCatcher.git"
DEFAULT_BRANCH="main"

# Re-exec from a saved copy only when this is a real file. A pasted heredoc
# or a curl pipe has no script file, and must keep running in this process.
if [[ "${IDEACATCHER_REEXEC:-}" != "1" && -f "${0:-}" && "${0}" != "bash" && "${0}" != "-bash" && "${0}" != "/bin/bash" && "${0}" != "/usr/bin/bash" ]]; then
    install -m 700 "$0" /tmp/ideacatcher-install.sh
    export IDEACATCHER_REEXEC=1
    exec bash /tmp/ideacatcher-install.sh "$@"
fi

if [[ "$(id -u)" -ne 0 ]]; then
    echo "Run this script as root: sudo bash install.sh" >&2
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
RESET="${IDEACATCHER_RESET:-0}"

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

sql_literal() {
    printf "%s" "$1" | sed "s/'/''/g"
}

write_env_file() {
    local jwt_secret db_password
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
}

if [[ -z "$REPO_URL" && -f "$SOURCE_FILE" ]]; then
    REPO_URL=$(read_conf REPO_URL)
    if [[ -z "$BRANCH" ]]; then
        BRANCH=$(read_conf BRANCH)
    fi
fi

if [[ -z "$REPO_URL" ]]; then
    REPO_URL="$DEFAULT_REPO_URL"
fi
if [[ -z "$BRANCH" ]]; then
    BRANCH="$DEFAULT_BRANCH"
fi

if [[ ! "$REPO_URL" =~ ^(https://|ssh://|git://|git@) ]]; then
    echo "The git URL needs to start with https://, ssh://, git://, or git@" >&2
    exit 1
fi

echo "==> Installing packages"
export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y git curl ca-certificates openssl postgresql postgresql-client iproute2 unzip tar

if apt-cache show openjdk-21-jdk-headless >/dev/null 2>&1; then
    apt-get install -y openjdk-21-jdk-headless
elif apt-cache show openjdk-21-jdk >/dev/null 2>&1; then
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
swap_kb=$(awk '/SwapTotal/ {print $2}' /proc/meminfo)
if [[ "${mem_kb:-0}" -lt 2000000 && "${swap_kb:-0}" -eq 0 ]]; then
    echo "==> Adding 2 GB of swap so the Gradle build can finish on this VPS"
    if [[ ! -f /swapfile-ideacatcher ]]; then
        fallocate -l 2G /swapfile-ideacatcher || dd if=/dev/zero of=/swapfile-ideacatcher bs=1M count=2048
        chmod 600 /swapfile-ideacatcher
        mkswap /swapfile-ideacatcher
    fi
    swapon /swapfile-ideacatcher || true
fi

gradle_heap="768m"
if [[ "${mem_kb:-0}" -ge 3000000 ]]; then
    gradle_heap="1536m"
elif [[ "${mem_kb:-0}" -ge 1800000 ]]; then
    gradle_heap="1024m"
fi
if [[ "${mem_kb:-0}" -lt 1500000 ]]; then
    echo "Warning: this VPS has less than 1.5 GB of RAM. The build is capped at ${gradle_heap} and may still struggle." >&2
fi

if [[ "$RESET" == "1" ]]; then
    echo "==> Removing the previous Idea Catcher install"
    systemctl stop ideacatcher >/dev/null 2>&1 || true
    systemctl disable ideacatcher >/dev/null 2>&1 || true
    rm -f "$UNIT"
    systemctl daemon-reload >/dev/null 2>&1 || true
    rm -f "$ENV_FILE" "$SOURCE_FILE"
    rm -rf "$APP" "$SRC" /opt/ideacatcher/.gradle
    if command -v psql >/dev/null 2>&1 && systemctl is-active --quiet postgresql; then
        runuser -u postgres -- psql -v ON_ERROR_STOP=1 -d postgres -c "DROP DATABASE IF EXISTS ideacatcher;"
        runuser -u postgres -- psql -v ON_ERROR_STOP=1 -d postgres -c "DROP ROLE IF EXISTS ideacatcher;"
    fi
fi

echo "==> Fetching ${REPO_URL} (${BRANCH})"
git_repo() {
    git -c safe.directory="$SRC" -C "$SRC" "$@"
}

if [[ ! -d "$SRC/.git" ]]; then
    rm -rf "$SRC"
    git clone --branch "$BRANCH" "$REPO_URL" "$SRC"
else
    git_repo remote set-url origin "$REPO_URL"
    git_repo fetch --prune origin
    git_repo checkout -B "$BRANCH" "origin/${BRANCH}"
fi

printf 'REPO_URL=%s\nBRANCH=%s\n' "$REPO_URL" "$BRANCH" > "$SOURCE_FILE"
chmod 600 "$SOURCE_FILE"

if [[ ! -f "$ENV_FILE" ]] || grep -Eq 'replace-with-|JWT_SECRET=replace|DB_PASSWORD=replace' "$ENV_FILE"; then
    echo "==> Creating ${ENV_FILE}"
    write_env_file
fi

db_password=$(read_env DB_PASSWORD)
port=$(read_env PORT)
db_password_sql=$(sql_literal "$db_password")

echo "==> Preparing PostgreSQL"
systemctl enable --now postgresql
ready=0
for _ in $(seq 1 30); do
    if pg_isready -q; then
        ready=1
        break
    fi
    sleep 1
done
if [[ "$ready" -ne 1 ]]; then
    echo "PostgreSQL did not become ready." >&2
    systemctl status postgresql --no-pager || true
    exit 1
fi

role_sql=$(mktemp)
chmod 600 "$role_sql"
cat > "$role_sql" <<SQL
DO \$\$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ideacatcher') THEN
        CREATE ROLE ideacatcher LOGIN PASSWORD '${db_password_sql}';
    ELSE
        ALTER ROLE ideacatcher WITH LOGIN PASSWORD '${db_password_sql}';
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

# Password login for this app has to come before a catch-all ident, peer, or
# reject rule. PostgreSQL 14+ stores SCRAM hashes, so the rule uses scram-sha-256.
hba_file=$(runuser -u postgres -- psql -d postgres -tAc "SHOW hba_file" | tr -d '[:space:]')
if [[ -z "$hba_file" || ! -f "$hba_file" ]]; then
    echo "Could not find pg_hba.conf." >&2
    exit 1
fi
hba_tmp=$(mktemp)
{
    printf '%s\n' \
        "host ideacatcher ideacatcher 127.0.0.1/32 scram-sha-256" \
        "host ideacatcher ideacatcher ::1/128 scram-sha-256"
    grep -Ev '^host[[:space:]]+ideacatcher[[:space:]]+ideacatcher[[:space:]]+(127\.0\.0\.1/32|::1/128)[[:space:]]+' "$hba_file" || true
} > "$hba_tmp"
cat "$hba_tmp" > "$hba_file"
rm -f "$hba_tmp"
systemctl reload postgresql

echo "==> Checking the database login"
if ! PGPASSWORD="$db_password" PGSSLMODE=disable timeout 15 psql -h 127.0.0.1 -U ideacatcher -d ideacatcher -v ON_ERROR_STOP=1 -c "SELECT 1" >/dev/null; then
    echo "PostgreSQL rejected the ideacatcher login on 127.0.0.1. The API will not open port ${port} until this works." >&2
    exit 1
fi

echo "==> Building the server"
chown -R ideacatcher:ideacatcher "$SRC"
# Gradle 9 can try to start the daemon on JDK 25 from this file. The VPS has JDK 21.
rm -f "$SRC/gradle/gradle-daemon-jvm.properties"
sed -i 's/\r$//' "$SRC/gradlew"
chmod +x "$SRC/gradlew"
runuser -u ideacatcher -- env \
    HOME=/opt/ideacatcher \
    JAVA_HOME="$java_home" \
    PATH="${java_home}/bin:/usr/bin:/bin" \
    bash -c 'cd "$1" && ./gradlew --no-daemon :server:installDist -PserverOnly=true -Dorg.gradle.java.home="$2" -Dorg.gradle.jvmargs="-Xmx$3 -Dfile.encoding=UTF-8"' \
    bash "$SRC" "$java_home" "$gradle_heap"

if [[ ! -x "$SRC/server/build/install/server/bin/server" ]]; then
    echo "The build finished without producing ${SRC}/server/build/install/server/bin/server" >&2
    exit 1
fi

systemctl stop ideacatcher >/dev/null 2>&1 || true
if ss -ltn "sport = :${port}" | grep -q LISTEN; then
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
# The start script needs a Unix shebang and LF endings.
sed -i 's/\r$//' "$APP/bin/server"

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

if command -v ufw >/dev/null 2>&1 && ufw status 2>/dev/null | grep -q "Status: active"; then
    ufw allow "${port}/tcp" >/dev/null || true
fi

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
