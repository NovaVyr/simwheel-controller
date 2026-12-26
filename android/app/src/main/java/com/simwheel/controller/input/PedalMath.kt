package com.simwheel.controller.input

/**
 * Matematika pedal (murni Kotlin, tanpa Android, jadi bisa diuji unit test).
 *
 * Koordinat "raw": 0.0 = dasar track, 1.0 = tepi atas track, > 1.0 = jari sudah melewati tepi atas
 * (di atas bezel, layar masih melaporkan sentuhan), < 0.0 = di bawah track.
 *
 * 100% pedal TERCAPAI pada 82% tinggi track ([MAX_AT_FRACTION]); 18% teratas adalah zona "overtravel"
 * agar jempol tidak perlu menyentuh bezel untuk mendapat gas/rem penuh.
 */
object PedalMath {
    /** 100% tercapai pada 82% tinggi visual track. */
    const val MAX_AT_FRACTION = 0.82f

    /** Sticky Edge-Lock baru lepas saat jari turun di bawah garis ini (histeresis 6% tinggi track). */
    const val LOCK_RELEASE_FRACTION = 0.76f

    /** Posisi sentuh (px dari ATAS track) -> raw. Tidak di-clamp: nilai > 1 / < 0 dipakai logika edge-lock. */
    fun rawFraction(yFromTopPx: Float, trackHeightPx: Float): Float =
        1f - yFromTopPx / trackHeightPx

    /** raw -> nilai pedal linear 0..1 (tanpa kunci): 82% tinggi track = 100%. */
    fun linearValue(raw: Float): Float = (raw / MAX_AT_FRACTION).coerceIn(0f, 1f)
}

/**
 * Sticky Edge-Lock (histeresis) untuk SATU pedal / SATU gestur jari.
 *
 *  - Jari melewati garis 82% (atau mulai menyentuh di atasnya)  -> TERKUNCI di 100%.
 *  - Selama jari masih menempel (walau sampai ke ujung bezel atas) nilai tetap 100%.
 *  - Kunci baru lepas jika jari turun di bawah 76%; di antara 76% dan 82% nilai tetap 100% (tidak berkedip).
 *  - Saat jari DIANGKAT: panggil [reset]; pedal langsung lepas (spring-return), tanpa penahanan tambahan.
 *
 * Objek ini dibuat sekali (remember) dan dipakai ulang: tidak ada alokasi di dalam loop sentuh.
 */
class PedalEdgeLock {
    var locked: Boolean = false
        private set

    fun update(raw: Float): Float {
        if (locked) {
            if (raw < PedalMath.LOCK_RELEASE_FRACTION) locked = false
        } else if (raw >= PedalMath.MAX_AT_FRACTION) {
            locked = true
        }
        return if (locked) 1f else PedalMath.linearValue(raw)
    }

    fun reset() {
        locked = false
    }
}

/**
 * Pendeteksi lintasan ambang haptic 25% / 50% / 75% / 100% (level 1..4) dengan histeresis
 * agar tidak "bzzt" berulang saat jari bergetar tepat di ambang.
 * Mengembalikan level BARU hanya saat nilai NAIK melewati ambang; turun dan tidak berubah = 0.
 * Jika satu event melompati beberapa ambang, hanya level tertinggi yang dikembalikan.
 */
class PedalLevelDetector {
    var level: Int = 0
        private set

    fun update(value: Float): Int {
        var l = level
        while (l < THRESHOLDS.size && value >= THRESHOLDS[l]) l++
        while (l > 0 && value < THRESHOLDS[l - 1] - HYSTERESIS) l--
        val reached = if (l > level) l else 0
        level = l
        return reached
    }

    fun reset() {
        level = 0
    }

    private companion object {
        // Ambang untuk mencapai level 1..4. Level 4 = 100% (kunci edge-lock memberi 1.0 persis).
        val THRESHOLDS = floatArrayOf(0.25f, 0.50f, 0.75f, 0.999f)
        const val HYSTERESIS = 0.04f
    }
}
