# ZAINVPN — Android App

Kerangka aplikasi Android (Kotlin) untuk ZAINVPN: VLESS + DNSTT.

## Struktur

```
app/android/
├── build.gradle              # root build
├── settings.gradle
├── gradle.properties
└── app/
    ├── build.gradle          # applicationId com.zainvpn.app
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/zainvpn/app/
        │   ├── MainActivity.kt   # form: address, UUID, NS domain, pubkey
        │   └── PushService.kt    # foreground service, titik integrasi engine
        └── res/
            ├── layout/activity_main.xml
            └── values/themes.xml
```

## Yang sudah jalan

- Form isian + validasi + Simpan ke SharedPreferences
- Foreground service dengan notifikasi, `systemExempted`
- Manifest lengkap (INTERNET, FOREGROUND_SERVICE)

## Yang masih perlu ditambahkan (agar benar-benar tunnel)

Ini bukan yang bisa diselesaikan tanpa binary engine:

1. **Binary engine** — `dnstt-client` / Xray:
   - taruh di `app/src/main/jniLibs/arm64-v8a/` dengan nama `libdnstt.so`
     (ekstensi `.so` diperlukan agar bisa di-`exec` di Android)
   - atau simpan di `assets/` lalu ekstrak ke `filesDir` + `chmod 755`
2. **Eksekusi proses** di `PushService.startEngine()`
3. **VpnService + tun2socks** kalau ingin menangkap trafik seluruh aplikasi
   (sementara ini hanya membuka listener lokal)

## Build

### Lewat GitHub Actions (tanpa PC)

Push repo → tab **Actions** → workflow **Build ZAINVPN APK** berjalan sendiri →
unduh `ZAINVPN-apk` dari artifact.

### Lewat PC

```bash
cd app/android
gradle wrapper --gradle-version 8.4
./gradlew assembleDebug
# hasil: app/android/app/build/outputs/apk/debug/app-debug.apk
```

Atau buka folder `app/android` langsung di Android Studio.

## Lisensi

MIT — lihat [LICENSE](../../LICENSE).