#!/bin/sh
#
# slowdns.sh v5 - SLOWDNS tunnel manager (pure shell, request/response)
#
# Protokol (per koneksi = satu blok):
#   client kirim  : "<key> <base64-payload>"
#   server balas  : "<base64-response>"   (callback via printf | nc -l)
#
# Terbukti jalan dengan BusyBox nc pada Alpine.
#
# Mode:
#   server --listen PORT --target IP:PORT
#   client --listen PORT --server IP --port PORT
#   test        self-test localhost lengkap
#   status      cek proses
#   stop        hentikan semua
#
BASE_DIR="/var/minis/workspace/slowdns"
PID_DIR="$BASE_DIR/run"; LOG_DIR="$BASE_DIR/logs"
mkdir -p "$PID_DIR" "$LOG_DIR"

MODE=""; LISTEN=""; TARGET=""; SRV=""; SPORT="5353"; KEY="B44R"
while [ $# -gt 0 ]; do
  case "$1" in
    server|client|status|stop|test) MODE="$1" ;;
    --listen) shift; LISTEN="$1" ;;
    --target) shift; TARGET="$1" ;;
    --server) shift; SRV="$1" ;;
    --port)   shift; SPORT="$1" ;;
    --key)    shift; KEY="$1" ;;
    -h|--help) sed -n '2,20p' "$0"; exit 0 ;;
    *) echo "argumen tidak dikenal: $1"; exit 1 ;;
  esac
  shift
done
[ -n "$MODE" ] || { echo "mode wajib: server|client|test|status|stop"; exit 1; }

log()  { printf '%s [%s] %s\n' "$(date '+%F %T')" "$1" "$2" >> "$LOG_DIR/slowdns.log"; }
b64e() { printf '%s' "$1" | base64 | tr -d '\n'; }
b64d() { printf '%s' "$1" | tr -d '\n' | base64 -d 2>/dev/null; }

status_all() {
  n=0
  for f in "$PID_DIR"/*.pid; do
    [ -f "$f" ] || continue
    pid=$(cat "$f" 2>/dev/null); n=1
    if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
      printf '[RUN ] %-8s pid=%s\n' "$(basename "$f" .pid)" "$pid"
    else
      printf '[STOP] %-8s (stale %s)\n' "$(basename "$f" .pid)" "$pid"
    fi
  done
  [ "$n" = 1 ] || echo "Belum ada proses slowdns."
}

stop_all() {
  for f in "$PID_DIR"/*.pid; do
    [ -f "$f" ] || continue
    pid=$(cat "$f" 2>/dev/null)
    [ -n "$pid" ] && kill "$pid" 2>/dev/null && log INFO "stopped $pid"
    rm -f "$f"
  done
  echo "Semua proses slowdns dihentikan."
}

# ---------- SERVER: satu koneksi = satu blok request ----------
server_loop() {
  PORT="${LISTEN##*:}"
  echo "$$" > "$PID_DIR/server.pid"
  log INFO "server $PORT -> $TARGET"
  echo "[slowdns] SERVER 0.0.0.0:$PORT  ->  $TARGET"
  while :; do
    # sesi: keempat proses hidup bersamaan
    rm -f "$PID_DIR/rq" "$PID_DIR/rs"
    mkfifo "$PID_DIR/rq" "$PID_DIR/rs" 2>/dev/null
    # A) terima satu request
    ( nc -l -p "$PORT" -w 5 2>/dev/null | head -1 > "$PID_DIR/rq" ) &
    A=$!
    # B) begitu ada request, siapkan listener balasan
    ( cat "$PID_DIR/rq" >/dev/null; sleep 0.1;
      cat "$PID_DIR/rs" | nc -l -p "$PORT" -w 3 >/dev/null 2>&1 ) &
    B=$!
    wait "$A" 2>/dev/null
    line=$(cat "$PID_DIR/rq" 2>/dev/null)
    rm -f "$PID_DIR/rq"
    if [ -n "$line" ]; then
      enc=$(echo "$line" | awk '{print $2}')
      raw=$(b64d "$enc")
      if [ -n "$raw" ]; then
        resp=$(printf '%s' "$raw" | nc -w 3 $TARGET 2>/dev/null)
        log REQ "in=${#raw}B out=${#resp}B"
        b64e "$resp" > "$PID_DIR/rs"
      else
        echo "" > "$PID_DIR/rs"
      fi
    else
      echo "" > "$PID_DIR/rs"
    fi
    wait "$B" 2>/dev/null
    rm -f "$PID_DIR/rs"
  done
}

# ---------- CLIENT ----------
client_loop() {
  PORT="${LISTEN##*:}"
  echo "$$" > "$PID_DIR/client.pid"
  log INFO "client $PORT -> $SRV:$SPORT"
  echo "[slowdns] CLIENT 127.0.0.1:$PORT  ->  $SRV:$SPORT"
  while :; do
    req=$(nc -l -p "$PORT" -w 5 2>/dev/null)
    [ -n "$req" ] || continue
    enc=$(b64e "$req")
    reply=$(printf '%s %s\n' "$KEY" "$enc" | nc -w 4 "$SRV" "$SPORT" 2>/dev/null)
    [ -n "$reply" ] && b64d "$reply"
  done
}

# ---------- SELF TEST ----------
selftest() {
  echo "== SELF TEST slowdns v5 =="
  BEP=22999; SRVP=25353; CLP=21100
  ( while :; do nc -l -p $BEP -w 3 2>/dev/null | while IFS= read -r l; do echo "BACKEND<$l>"; done; done ) &
  BE=$!
  sleep 0.5
  sh "$0" server --listen $SRVP --target 127.0.0.1:$BEP >/tmp/sd_srv.log 2>&1 &
  S=$!
  sleep 0.5
  sh "$0" client --listen $CLP --server 127.0.0.1 --port $SRVP >/tmp/sd_cli.log 2>&1 &
  C=$!
  sleep 1
  for msg in pesan-pertama pesan-kedua; do
    echo "-- kirim: $msg"
    out=$(echo "$msg" | nc -w 4 127.0.0.1 $CLP)
    echo "   diterima: [$out]"
  done
  echo "--- srv log ---"; tail -5 /tmp/sd_srv.log
  echo "--- cli log ---"; tail -5 /tmp/sd_cli.log
  kill $S $C $BE 2>/dev/null
  sh "$0" stop >/dev/null 2>&1
  echo "== SELESAI =="
}

case "$MODE" in
  server) server_loop ;;
  client) client_loop ;;
  test)   selftest ;;
  status) status_all ;;
  stop)   stop_all ;;
esac