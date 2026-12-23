# Folder Model Face Recognition

Letakkan file model `mobilefacenet.tflite` di folder ini dengan nama persis:

`mobilefacenet.tflite`

Sehingga path lengkapnya menjadi:

`app/src/main/assets/mobilefacenet.tflite`

## Spesifikasi Model yang Kompatibel
- Format: TensorFlow Lite / LiteRT (`.tflite`)
- Input tensor: gambar wajah RGB `112 × 112 × 3` (normalisasi `(pixel - 127.5) / 128.0`)
- Output tensor: vektor *face embedding* float (misalnya `192` atau `512` dimensi — otomatis terbaca oleh `FaceEmbeddingHelper`)

Setelah file ditambahkan, bangun ulang APK (atau klik *Build → Rebuild Project* di Android Studio).
Konfigurasi `androidResources { noCompress += "tflite" }` di `app/build.gradle.kts` sudah diaktifkan otomatis agar model dapat langsung dibaca tanpa error kompresi.
