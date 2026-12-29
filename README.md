# drFlash

<p align="center">
<img alt="Ikon drFlash" src="app/src/foss/res/mipmap-xxxhdpi/ic_launcher.png" width="128" height="128">
</p>

Aplikasi Android sumber terbuka untuk menulis image ke USB drive, misalnya untuk membuat USB
bootable saat laptop tidak bisa menyala.

> drFlash adalah **fork yang dimodifikasi** dari [EtchDroid](https://github.com/EtchDroid/EtchDroid).
> Ini bukan rilis resmi EtchDroid dan tidak didukung oleh pembuat aslinya.
> Masalah pada drFlash laporkan di repo ini, bukan ke proyek EtchDroid.

## Perangkat yang didukung

- ✅ USB flash drive
- ✅ Adaptor USB SD card
- ✅ Raspberry Pi Pico dan board RP2040/RP2350 lain dalam mode BOOTSEL
- ❌ Hard disk / SSD USB
- ❌ Dock dan hub USB
- ❌ Slot SD card internal
- ❌ Drive optik atau floppy
- ❌ Perangkat khusus Thunderbolt

## Image yang didukung

- ✅ Image GNU/Linux modern (Arch, Ubuntu, Debian, Fedora, Linux Mint, dll.), FreeBSD, BlissOS
- ✅ Image SD card Raspberry Pi (ekstrak dulu dari zip)
- ✅ Firmware UF2 untuk RP2040/RP2350
- ❌ ISO Windows resmi dari Microsoft
- ⚠️ Image Windows buatan komunitas untuk EtchDroid (hati-hati, bisa mengandung virus)
- ❌ Image DMG Apple
- ❌ Image GNU/Linux lama (sebelum 2010)

## Perubahan dari EtchDroid

Dimodifikasi oleh [DragneelXD845](https://github.com/DragneelXD845) sejak Desember 2026:

- Nama aplikasi, ikon, dan nama paket (`com.dragneel.drflash`)
- Rilis memakai varian `foss`, tanpa telemetri Sentry, Firebase, atau Google Play

## Build

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Aturan pengembangan fork ada di [FORK.md](FORK.md).

## Kredit

- [EtchDroid](https://github.com/EtchDroid/EtchDroid) dibuat oleh
  [Davide Depau](https://github.com/depau) bersama para kontributor dan penerjemahnya.
- Jika ingin mendukung pembuat aslinya: <https://etchdroid.app/donate/>

## Lisensi

[GNU GPL v3](LICENSE). Hak cipta kode asli tetap milik Davide Depau dan kontributor EtchDroid;
hak cipta perubahan fork milik DragneelXD845. Source code tersedia di repo ini.
