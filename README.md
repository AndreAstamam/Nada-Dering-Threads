# Nada Dering Threads

Aplikasi alarm sederhana berbasis **Java Swing** yang memakai **Thread**. Pengguna memilih jam dan menit, lalu aplikasi membunyikan nada dering saat waktunya tiba, sementara tampilan tetap lancar dan tidak hang.

## Screenshot

![Tampilan Aplikasi Alarm](skrinsut.png)

> File `skrinsut.png` harus berada di folder yang sama dengan `README.md` ini.

## Fitur

- Jam digital yang berjalan otomatis setiap detik.
- Pengaturan alarm lewat spinner **Jam** (0-23) dan **Menit** (0-59).
- Nada dering berupa melodi yang dibuat langsung dari kode (tanpa file audio).
- Alarm bisa dibatalkan sebelum berbunyi, dan dimatikan saat sedang berbunyi.

## Struktur Project

```
Nada-Dering-Threads/
├── src/
│   └── thread/
│       └── AlarmNadaDering.java
├── skrinsut.png
└── README.md
```

## Cara Menjalankan

1. Pastikan JDK 8 atau lebih baru sudah terpasang.
2. Buka folder project di VS Code.
3. Buka `AlarmNadaDering.java`, lalu klik tombol Run (▷) atau tekan `Ctrl+F5`.

Atau lewat terminal, dari folder `src`:

```bash
javac thread/AlarmNadaDering.java
java thread.AlarmNadaDering
```

## Cara Pakai

1. Atur **Jam** dan **Menit** dengan spinner.
2. Klik **Set Alarm**. Pilihan waktu dikunci dan alarm mulai menunggu.
3. Saat jam dan menit cocok, nada dering berbunyi berulang dan status berubah merah.
4. Klik **Matikan Alarm** untuk menghentikan nada. Sebelum berbunyi, tombol yang sama (**Batalkan**) membatalkan alarm.

Jika waktu yang diset sama dengan menit saat ini, alarm langsung berbunyi.

---

## Penjelasan Kode

Seluruh kode berada dalam satu file, `AlarmNadaDering.java`, yang berisi satu class utama dan satu inner class.

```
AlarmNadaDering extends JFrame      ← tampilan (GUI) + thread jam
└── ThreadAlarm extends Thread      ← inner class: menunggu waktu + membunyikan nada
```

### 1. Komponen GUI

| Komponen | Fungsi |
|---|---|
| `lblJamSekarang` | Menampilkan jam berjalan (format `HH:mm:ss`) |
| `spJam`, `spMenit` | `JSpinner` untuk memilih jam dan menit alarm |
| `btnSet` | Memulai alarm |
| `btnBatal` | Membatalkan alarm, atau mematikannya saat berbunyi |
| `lblStatus` | Menampilkan status alarm |

Tampilan disusun di `bangunTampilan()` dengan `BorderLayout` (jam di atas, spinner di tengah, tombol dan status di bawah) serta `FlowLayout` untuk meratakan komponen di tengah.

Tombol dihubungkan ke method dengan lambda:

```java
btnSet.addActionListener(e -> setAlarm());
btnBatal.addActionListener(e -> batalkanAlarm());
```

### 2. Thread Jam (`Runnable`)

Method `jalankanThreadJam()` membuat thread yang memperbarui label jam setiap 1 detik.

```java
while (!Thread.currentThread().isInterrupted()) {
    // ambil waktu sekarang, format menjadi HH:mm:ss
    SwingUtilities.invokeLater(() -> lblJamSekarang.setText(teks));
    Thread.sleep(1000);
}
```

- `Thread.sleep(1000)` membuat thread beristirahat 1 detik di setiap putaran.
- `setDaemon(true)` membuat thread ikut berhenti saat jendela ditutup.

### 3. Thread Alarm (`extends Thread`)

Class `ThreadAlarm` bekerja dalam dua tahap di method `run()`.

**Tahap 1: menunggu waktu cocok.** Thread memeriksa jam sekarang setiap 0,5 detik sampai jam dan menit sama dengan yang diset.

```java
while (!isInterrupted()) {
    LocalTime sekarang = LocalTime.now();
    if (sekarang.getHour() == jam && sekarang.getMinute() == menit) {
        break;
    }
    Thread.sleep(500);
}
```

**Tahap 2: berdering.** Status diubah menjadi merah, lalu method `berdering()` dijalankan dan terus berulang sampai thread di-interrupt.

### 4. Nada Dering

Nada dibuat dari gelombang sinus memakai `javax.sound.sampled`, jadi tidak membutuhkan file audio.

- Melodi disimpan dalam array frekuensi (Hz). Angka `0` berarti jeda.

```java
int[] melodi = {523, 659, 784, 1047, 0, 784, 659, 523, 0, 0};
```

- Method `buatNada(frekuensi, durasiMs, sampleRate)` menghitung data suara untuk satu nada. Di awal dan akhir nada diberi efek *fade* singkat supaya tidak terdengar bunyi "klik".
- Data suara ditulis ke `SourceDataLine` yang membuka jalur audio ke speaker.
- Jika perangkat audio tidak tersedia, program memakai `Toolkit.getDefaultToolkit().beep()` sebagai cadangan.

### 5. Menghentikan Thread

Thread dihentikan dengan `interrupt()`, bukan `stop()` (yang sudah deprecated karena berbahaya).

```java
threadAlarm.interrupt();
```

`interrupt()` hanya mengirim sinyal permintaan berhenti. Thread memeriksanya sendiri lewat:

- `isInterrupted()` di dalam perulangan, dan
- `InterruptedException` yang dilempar oleh `Thread.sleep()`.

Setelah menerima sinyal, thread keluar dari `run()` dengan rapi, sehingga jalur audio ikut ditutup dengan benar.

### 6. Update GUI dari Thread Lain

Komponen Swing hanya boleh diubah dari thread GUI (Event Dispatch Thread). Karena itu setiap perubahan tampilan dari thread background dibungkus:

```java
SwingUtilities.invokeLater(() -> lblStatus.setText("..."));
```

### 7. Alur Program

```
Jalankan program
   │
   ├─ Thread-Jam: memperbarui jam tiap detik
   │
   ▼
Klik "Set Alarm"  →  Thread-Alarm dimulai (start)
   │
   ├─ menunggu jam & menit cocok
   │
   ▼
Waktu cocok  →  status merah + nada berbunyi berulang
   │
   ▼
Klik "Matikan Alarm"  →  interrupt()  →  thread selesai  →  GUI kembali ke awal
```

## Konsep Thread yang Dipakai

| Konsep | Penerapan |
|---|---|
| `extends Thread` | `ThreadAlarm` |
| `implements Runnable` | Tugas thread jam |
| `start()` | Menjalankan thread di jalur baru (bukan `run()`) |
| `Thread.sleep()` | Jeda antar pemeriksaan waktu |
| `interrupt()` dan `isInterrupted()` | Menghentikan thread dengan aman |
| `setDaemon(true)` | Thread berhenti saat program ditutup |
| `SwingUtilities.invokeLater()` | Memperbarui GUI dari thread background |