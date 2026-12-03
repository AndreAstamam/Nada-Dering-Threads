package thread;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;

/**
 * ALARM NADA DERING (GUI + THREAD).
 *
 * Ada 2 thread di luar thread GUI:
 * 1. ThreadJam   (implements Runnable) : memperbarui label jam tiap 1 detik.
 * 2. ThreadAlarm (extends Thread)      : menunggu jam & menit yang diset,
 *                                        lalu membunyikan nada dering berulang
 *                                        sampai dihentikan dengan interrupt().
 *
 * Semua perubahan tampilan dari thread background dibungkus
 * SwingUtilities.invokeLater(...) agar aman di Swing.
 *
 * Nada dibuat langsung lewat kode (gelombang sinus), jadi tidak butuh file audio.
 */
public class AlarmNadaDering extends JFrame {

    // Komponen tampilan
    private JLabel lblJamSekarang;
    private JLabel lblStatus;
    private JSpinner spJam;
    private JSpinner spMenit;
    private JButton btnSet;
    private JButton btnBatal;

    // Thread yang sedang berjalan
    private Thread threadJam;
    private ThreadAlarm threadAlarm;

    public AlarmNadaDering() {
        super("Alarm Nada Dering (Thread)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(380, 300);
        setResizable(false);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        bangunTampilan();
        jalankanThreadJam();
    }

    private void bangunTampilan() {
        // --- ATAS: jam sekarang ---
        lblJamSekarang = new JLabel("00:00:00", SwingConstants.CENTER);
        lblJamSekarang.setFont(new Font("Arial", Font.BOLD, 40));
        lblJamSekarang.setForeground(new Color(0, 51, 102));
        lblJamSekarang.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        add(lblJamSekarang, BorderLayout.NORTH);

        // --- TENGAH: pilih jam & menit ---
        spJam = new JSpinner(new SpinnerNumberModel(7, 0, 23, 1));
        spMenit = new JSpinner(new SpinnerNumberModel(0, 0, 59, 1));
        spJam.setFont(new Font("Arial", Font.BOLD, 24));
        spMenit.setFont(new Font("Arial", Font.BOLD, 24));

        JPanel panelWaktu = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 12));
        panelWaktu.add(new JLabel("Jam:"));
        panelWaktu.add(spJam);
        panelWaktu.add(new JLabel("Menit:"));
        panelWaktu.add(spMenit);
        add(panelWaktu, BorderLayout.CENTER);

        // --- BAWAH: tombol + status ---
        btnSet = new JButton("Set Alarm");
        btnBatal = new JButton("Batalkan");
        btnBatal.setEnabled(false);

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        panelTombol.add(btnSet);
        panelTombol.add(btnBatal);

        lblStatus = new JLabel("Status: Alarm belum diset", SwingConstants.CENTER);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JPanel panelBawah = new JPanel(new GridLayout(2, 1, 0, 4));
        panelBawah.add(panelTombol);
        panelBawah.add(lblStatus);
        add(panelBawah, BorderLayout.SOUTH);

        // --- EVENT ---
        btnSet.addActionListener(e -> setAlarm());
        btnBatal.addActionListener(e -> batalkanAlarm());
    }

    /** Thread 1 (Runnable): memperbarui jam tiap detik. */
    private void jalankanThreadJam() {
        Runnable tugasJam = new Runnable() {
            @Override
            public void run() {
                while (!Thread.currentThread().isInterrupted()) {
                    LocalTime sekarang = LocalTime.now();
                    String teks = String.format("%02d:%02d:%02d",
                            sekarang.getHour(), sekarang.getMinute(), sekarang.getSecond());
                    SwingUtilities.invokeLater(() -> lblJamSekarang.setText(teks));
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        };
        threadJam = new Thread(tugasJam, "Thread-Jam");
        threadJam.setDaemon(true); // ikut berhenti saat jendela ditutup
        threadJam.start();
    }

    /** Memulai ThreadAlarm dengan jam & menit dari spinner. */
    private void setAlarm() {
        int jam = (int) spJam.getValue();
        int menit = (int) spMenit.getValue();

        spJam.setEnabled(false);
        spMenit.setEnabled(false);
        btnSet.setEnabled(false);
        btnBatal.setEnabled(true);
        btnBatal.setText("Batalkan");
        lblStatus.setForeground(Color.BLACK);
        lblStatus.setText(String.format("Status: Alarm aktif untuk %02d:%02d", jam, menit));

        threadAlarm = new ThreadAlarm(jam, menit);
        threadAlarm.setDaemon(true);
        threadAlarm.start(); // PENTING: start(), bukan run()
    }

    /** Menghentikan ThreadAlarm (baik saat menunggu maupun saat berdering). */
    private void batalkanAlarm() {
        if (threadAlarm != null && threadAlarm.isAlive()) {
            threadAlarm.interrupt(); // minta thread berhenti dengan rapi
        }
        kembaliKeAwal("Status: Alarm dihentikan");
    }

    private void kembaliKeAwal(String pesan) {
        spJam.setEnabled(true);
        spMenit.setEnabled(true);
        btnSet.setEnabled(true);
        btnBatal.setEnabled(false);
        btnBatal.setText("Batalkan");
        lblStatus.setForeground(Color.BLACK);
        lblStatus.setText(pesan);
    }

    // =====================================================================
    // Thread 2 (extends Thread): menunggu waktu alarm lalu berdering
    // =====================================================================
    private class ThreadAlarm extends Thread {
        private final int jam;
        private final int menit;

        ThreadAlarm(int jam, int menit) {
            super("Thread-Alarm");
            this.jam = jam;
            this.menit = menit;
        }

        @Override
        public void run() {
            // Tahap 1: menunggu sampai jam & menit cocok
            while (!isInterrupted()) {
                LocalTime sekarang = LocalTime.now();
                if (sekarang.getHour() == jam && sekarang.getMinute() == menit) {
                    break;
                }
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    return; // dibatalkan sebelum waktunya
                }
            }
            if (isInterrupted()) {
                return;
            }

            // Tahap 2: berdering sampai di-interrupt
            SwingUtilities.invokeLater(() -> {
                lblStatus.setForeground(Color.RED);
                lblStatus.setText("ALARM BERBUNYI! Klik 'Matikan Alarm'");
                btnBatal.setText("Matikan Alarm");
            });
            berdering();
        }

        /** Memutar melodi berulang-ulang sampai thread di-interrupt. */
        private void berdering() {
            // Frekuensi nada (Hz); 0 = jeda
            int[] melodi = {523, 659, 784, 1047, 0, 784, 659, 523, 0, 0};
            AudioFormat format = new AudioFormat(44100f, 8, 1, true, false);

            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format);
                line.start();
                while (!isInterrupted()) {
                    for (int frekuensi : melodi) {
                        if (isInterrupted()) {
                            break;
                        }
                        byte[] data = buatNada(frekuensi, 180, 44100f);
                        line.write(data, 0, data.length);
                    }
                }
                line.flush(); // buang sisa suara yang belum diputar
            } catch (LineUnavailableException | IllegalArgumentException e) {
                // Cadangan jika perangkat audio tidak tersedia: bunyi beep sistem
                while (!isInterrupted()) {
                    Toolkit.getDefaultToolkit().beep();
                    try {
                        Thread.sleep(600);
                    } catch (InterruptedException ex) {
                        return;
                    }
                }
            }
        }

        /** Membuat data suara (gelombang sinus) untuk satu nada. */
        private byte[] buatNada(int frekuensi, int durasiMs, float sampleRate) {
            int jumlah = (int) (sampleRate * durasiMs / 1000);
            byte[] data = new byte[jumlah];
            if (frekuensi == 0) {
                return data; // jeda = semua nol
            }
            for (int i = 0; i < jumlah; i++) {
                double sudut = 2.0 * Math.PI * i * frekuensi / sampleRate;
                // fade in/out singkat supaya tidak ada bunyi "klik"
                double pudar = Math.min(1.0, Math.min(i / 300.0, (jumlah - i) / 300.0));
                data[i] = (byte) (Math.sin(sudut) * 100 * pudar);
            }
            return data;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AlarmNadaDering().setVisible(true));
    }
}