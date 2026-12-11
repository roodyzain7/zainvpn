# Cara Push ZAINVPN ke GitHub

Pilih salah satu jalur: **A (Termux di HP)**, **B (PC/laptop)**, atau **C (tanpa git, lewat browser)**.

---

## Langkah 0 — Siapkan repo kosong di GitHub

1. Buka https://github.com/new
2. **Repository name**: `zainvpn`
3. Visibility: **Public** (atau Private kalau mau)
4. **JANGAN** centang "Add a README file", .gitignore, atau license — biar tidak konflik
5. Klik **Create repository**

Sekarang repo kosong, sudah ada halaman yang menampilkan perintah git-nya.

---

## Jalur A — Termux (HP)

```bash
pkg install git
cd ~/storage/downloads
tar xzf zainvpn-repo.tar.gz
cd zainvpn

git init -b main
git add .
git commit -m "ZAINVPN: VLESS + DNSTT"
git remote add origin https://github.com/USERNAME/zainvpn.git
git push -u origin main
```

Saat diminta:
- **Username**: `USERNAME` GitHub-mu
- **Password**: **Personal Access Token** (bukan password akun!) — cara buatnya di bawah

---

## Jalur B — PC/laptop

Sama seperti A, tapi tanpa `pkg install` — `git` sudah ada di Linux/Mac, atau install Git for Windows (`git-scm.com`).

```bash
cd /path/ke/zainvpn
git init -b main
git add .
git commit -m "ZAINVPN: VLESS + DNSTT"
git remote add origin https://github.com/USERNAME/zainvpn.git
git push -u origin main
```

---

## Jalur C — Tanpa git, lewat browser (paling mudah)

1. Buka repo kosong `https://github.com/USERNAME/zainvpn`
2. Klik link **"uploading an existing file"**
3. Ekstrak dulu `zainvpn-repo.tar.gz` di HP/PC — tarik folder hasil ekstrak
4. Seret **semua file** dari folder `zainvpn/` ke area upload
   - `README.md`, `LICENSE`, `.gitignore`, `zainvpn.sh`, `server/setup-dnstt.sh`, `client/config.json`
   - Untuk file `.gitignore` yang tersembunyi: pakai jalur A/B, atau buat manual lewat **Add file → Create new file**
5. Isi pesan commit: `ZAINVPN: VLESS + DNSTT`
6. Klik **Commit changes**

---

## Personal Access Token (wajib untuk A & B)

GitHub **tidak menerima password akun** untuk `git push`. Pakai token:

1. Buka https://github.com/settings/tokens
2. **Generate new token** → **Generate new token (classic)**
3. Note: `zainvpn-push`
4. Expiration: 30 hari (atau sesuka)
5. Centang scope **`repo`** saja
6. **Generate token** → salin token (`ghp_...`)
7. Simpan sekali (tidak ditampilkan lagi)

Saat `git push` minta password, tempel token itu.

### Simpan token agar tidak diminta terus

```bash
git config --global credential.helper store
git push -u origin main   # masukkan sekali, tersimpan
```
Tersimpan di `~/.git-credentials` (teks biasa) — hindari di perangkat umum.

Atau pakai SSH (lebih aman):
```bash
ssh-keygen -t ed25519 -C "zainvpn"
cat ~/.ssh/id_ed25519.pub
```
Tempel isinya ke https://github.com/settings/keys → **New SSH key**.
Lalu pakai remote SSH:
```bash
git remote set-url origin git@github.com:USERNAME/zainvpn.git
git push -u origin main
```

---

## Cek berhasil

```bash
git remote -v          # harus menunjuk repo kamu
git log --oneline      # ada commit ZAINVPN
git status             # working tree clean
```

Atau buka `https://github.com/USERNAME/zainvpn` di browser — file harusnya sudah tampil.

---

## Kalau error

| Error | Arti | Solusi |
|---|---|---|
| `Authentication failed` | pakai password, bukan token | buat PAT, tempel sebagai password |
| `rejected (fetch first)` | repo GitHub sudah ada isinya | `git pull --rebase origin main` lalu push lagi |
| `remote origin already exists` | remote sudah ada | `git remote set-url origin <url>` |
| `src refspec main does not match` | belum ada commit | `git add . && git commit -m "init"` |
| `Support for password authentication was removed` | password akun lama | ganti ke PAT atau SSH |
| `Permission denied (publickey)` | SSH key belum didaftarkan | tempel public key ke Settings → SSH keys |

---

## Setelah push — langkah berikutnya

Repo sudah online. Selanjutnya untuk membuat **aplikasi `.apk` ZAINVPN**:

- Push repo → GitHub Actions (butuh `workflow` file) → APK dibuild otomatis di cloud
- Atau buka repo di PC dengan **Android Studio** → build manual

Bilang saja kalau mau saya siapkan file workflow GitHub Actions-nya. Saya juga bisa tambahkan `INSTALL.md` untuk cara pakai server dnstt-nya.