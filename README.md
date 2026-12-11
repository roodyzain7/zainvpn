# ZAINVPN

Aplikasi tunnel pribadi: **VLESS + DNSTT**, dengan nama **ZAINVPN**.

Struktur:

```
zainvpn/
├── zainvpn.sh              # daemon local (server/client/test) untuk uji di sandbox/Termux
├── server/setup-dnstt.sh   # installer server VPS (dnstt-server + Xray VLESS)
└── client/config.json      # template config untuk halaman "Edit Config" ZAINVPN
```

## 1. Server (VPS)

```bash
# di VPS
NS_DOMAIN=ns.domainkamu.com VPS_IP=x.x.x.x bash setup-dnstt.sh install
```

Yang dipasang:
| Komponen | Port | Fungsi |
|---|---|---|
| dnstt-server | UDP 5300 | menerima query DNS sebagai transport |
| Xray VLESS | 127.0.0.1:8000 | inbound, tanpa TLS (dibungkus dnstt) |
| service `zainvpn-dnstt` | — | auto-restart systemd |

Setelah selesai, script mencetak **UUID** dan **public key dnstt**.

## 2. Domain (WAJIB)

Di panel domain:

```
ns.domainkamu.com    NS    x.x.x.x     (IP VPS)
```

Bukan A record — harus **NS**. Tanpa ini, `dnstt` di client akan gagal resolve.

## 3. Client di HP (ZAINVPN "Edit Config")

Isi persis seperti di screenshot, ganti placeholder:

| Field | Nilai |
|---|---|
| Nama profile | bebas (mis. `1796968668522`) |
| Protocol | `vless` |
| Address | IP atau domain VPS |
| Port | `443` |
| UUID | dari output server |
| Network | `dnstt` |
| Security | `none` |
| NS domain | `ns.domainkamu.com` |
| Resolver | `1.1.1.1:53` |
| Public key | dari `show_config` server |
| SNI / Host / Path | `NULL` |

Template lengkap ada di `client/config.json`.

## 4. Cek

```bash
# server
bash setup-dnstt.sh show      # UUID + pubkey
bash setup-dnstt.sh status    # status service
ss -ulnp | grep 5300
journalctl -u zainvpn-dnstt -n 50 --no-pager

# dari HP: sambungkan lalu buka ifconfig.me
```

## 5. Troubleshooting

- **Client "enabled tapi tanpa akses"** → NS domain belum propagasi (cek `dig NS ns.domainkamu.com @8.8.8.8`).
- **Server menolak** → public key di client tidak sama dengan `server.pub`.
- **Lambat** → normal, DNS tunnel memang slow; naikkan MTU client ke 512–1024, jangan lebih.
- **Port 53 bentrok** → dnstt jalan di 5300 dan dibelokkan oleh firewall/VPS support; atau langsung `-udp :53` bila tidak ada resolver lain.