#!/bin/bash
#
# ZAINVPN - Server DNSTT (VLESSoverDNS / dnstt)
# Target: VPS Linux (Ubuntu/Debian/Alma). Butuh Go untuk build dnstt.
#
# Arsitektur:
#   App ZAINVPN (dnstt client) --UDP:53 DNS query--> VPS resolver :5300
#        dnstt-server (UDP:5300) --> TCP 127.0.0.1:8000
#        xray (VLESS inbound 8000, tanpa TLS) --> internet
#
# Pemakaian:
#   bash setup-dnstt.sh install     pasang semua + generate key
#   bash setup-dnstt.sh show        tampilkan pubkey & data client
#   bash setup-dnstt.sh status      cek service
#
set -e
NS_DOMAIN="${NS_DOMAIN:-}"          # wajib: ns.domainkamu.com
VPS_IP="${VPS_IP:-}"
DNS_PORT="${DNS_PORT:-5300}"
XRAY_PORT="${XRAY_PORT:-8000}"
UUID="${UUID:-$(cat /proc/sys/kernel/random/uuid)}"
DIR="/opt/zainvpn"

[ "$EUID" -ne 0 ] && { echo "jalankan sebagai root"; exit 1; }

install_all() {
  [ -n "$NS_DOMAIN" ] || { echo "NS_DOMAIN wajib: NS_DOMAIN=ns.domainkamu.com bash $0 install"; exit 1; }
  apt-get update -y -q
  apt-get install -y -q golang-go socat curl unzip || yum install -y golang socat curl unzip

  mkdir -p "$DIR" && cd "$DIR"

  # --- dnstt ---
  if [ ! -x "$DIR/dnstt-server" ]; then
    git clone https://www.bamsoftware.com/git/dnstt.git src 2>/dev/null || true
    (cd src/dnstt-server && go build -o "$DIR/dnstt-server" ./...) || {
      echo "Gagal build dnstt (butuh Go). Coba: apt install golang"; exit 1; }
  fi

  # --- key ---
  if [ ! -f "$DIR/server.key" ]; then
    "$DIR/dnstt-server" -gen-key -privkey-file "$DIR/server.key" -pubkey-file "$DIR/server.pub"
  fi

  # --- xray (VLESS tanpa TLS, dibungkus dnstt) ---
  if [ ! -x /usr/local/bin/xray ]; then
    bash -c "$(curl -fsSL https://github.com/XTLS/Xray-install/raw/main/install-release.sh)" @ install || true
    [ -x /usr/local/bin/xray ] || /usr/local/bin/xray || echo "Xray belum terpasang, pasang manual."
  fi
  cat > /usr/local/etc/xray/config.json <<EOF
{
  "log": {"loglevel": "warning"},
  "inbounds": [{
    "port": $XRAY_PORT,
    "listen": "127.0.0.1",
    "protocol": "vless",
    "settings": {
      "clients": [{"id": "$UUID"}],
      "decryption": "none"
    },
    "streamSettings": {"network": "tcp"}
  }],
  "outbounds": [{"protocol": "freedom"}]
}
EOF
  systemctl enable xray >/dev/null 2>&1 || true
  systemctl restart xray

  # --- service dnstt ---
  cat > /etc/systemd/system/zainvpn-dnstt.service <<EOF
[Unit]
Description=ZAINVPN dnstt server
After=network.target xray.service

[Service]
Type=simple
ExecStart=$DIR/dnstt-server -udp :$DNS_PORT -privkey-file $DIR/server.key $NS_DOMAIN 127.0.0.1:$XRAY_PORT
Restart=always
RestartSec=3

[Install]
WantedBy=multi-user.target
EOF
  systemctl daemon-reload
  systemctl enable zainvpn-dnstt >/dev/null 2>&1
  systemctl restart zainvpn-dnstt

  show_config
}

show_config() {
  echo
  echo "================ ZAINVPN - DATA CLIENT ================"
  echo " Protocol   : vless"
  echo " Address    : ${VPS_IP:-<IP_VPS>}"
  echo " Port       : 443"
  echo " UUID       : $UUID"
  echo " Network    : dnstt"
  echo " Security   : none"
  echo " NS domain  : $NS_DOMAIN"
  echo " Resolver   : 1.1.1.1:53"
  echo " Public key : $(cat "$DIR/server.pub" 2>/dev/null)"
  echo "======================================================="
  echo
  echo "Catatan: NS record '$NS_DOMAIN' harus mengarah/mendelegasi ke IP VPS."
  echo "Tambah di panel domain:  $NS_DOMAIN  NS  ${VPS_IP}"
}

case "${1:-install}" in
  install) install_all ;;
  show)    show_config ;;
  status)  systemctl status zainvpn-dnstt xray --no-pager ;;
  *) echo "usage: $0 [install|show|status]" ;;
esac