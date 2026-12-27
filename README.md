# FileKu

File manager Android dengan dukungan Shizuku.

## Fitur
- Jelajah, salin, potong, ganti nama, hapus, ZIP / ekstrak
- Pemasang APK, APKS, APKM, XAPK (file OBB tidak ikut disalin)
- Editor teks: tes JSON, XML, HTML (pratinjau + error JavaScript), Lua
- Buat APK di HP: isi nama dan package, edit XML dan Java, build

## Build lewat GitHub
Buka tab **Actions**, pilih **Build APK**, lalu unduh **FileKu-apk**.

## Catatan
- Hanya untuk HP arm64, Android 8 ke atas.
- Builder memakai Java 7 (tanpa lambda) dan library Android bawaan saja.
- APK buatan FileKu ditandatangani dengan kunci di HP. Kalau FileKu dihapus, kunci ikut hilang.
- APK hasil GitHub Actions memakai kunci debug yang bisa berganti. Kalau update gagal dipasang, hapus versi lama dulu.

## Komponen pihak ketiga
Shizuku API, LuaJ, Eclipse ECJ, D8/R8, apksig, dan aapt2 dari lzhiyong/android-sdk-tools.
