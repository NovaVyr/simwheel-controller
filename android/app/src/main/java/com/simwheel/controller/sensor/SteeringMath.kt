package com.simwheel.controller.sensor

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sign

/**
 * Matematika sudut setir (murni Kotlin, tanpa Android, jadi bisa diuji unit test).
 *
 * KONSEP: "setir" = memutar HP pada sumbu tegak lurus layar (Z perangkat). Ukurannya diambil dari vektor
 * "atas dunia" dalam koordinat PERANGKAT: (upX, upY) = (R[6], R[7]) dari getRotationMatrixFromVector.
 * Sudutnya atan2(upY, upX) dengan 4 kuadran (rentang -180..+180), BUKAN pitch/roll dari getOrientation()
 * yang mengalami gimbal-lock tepat di posisi HP tegak (posisi setir).
 *
 * KENAPA AMAN DARI FLIP / PUTARAN > 90 DERAJAT:
 *  1. Sensor melaporkan dalam koordinat perangkat, tidak peduli rotasi tampilan. Landscape biasa atau
 *     Flip 180 menghasilkan sudut mentah berbeda 180 derajat, tetapi yang dipakai adalah SELISIH terhadap
 *     titik tengah (recenter), jadi hasilnya sama.
 *  2. Memutar HP searah jarum jam (dilihat pemain) selalu menaikkan sudut, di kedua landscape.
 *  3. Selisih dibungkus ke -180..+180 (wrapPi), jadi 90, 100, 150 derajat tetap kontinu tanpa lompat tanda.
 */
object SteeringMath {

    /** Di bawah ini HP hampir datar (layar menghadap atas/bawah) dan arah setir tidak bisa ditentukan. */
    const val MIN_PLANAR_MAGNITUDE = 0.15f

    /** 45 derajat = lock penuh pada sensitivitas 1.0x. */
    const val FULL_LOCK_RAD = (Math.PI / 4.0).toFloat()

    private const val PI_F = Math.PI.toFloat()
    private const val TWO_PI_F = (2.0 * Math.PI).toFloat()

    fun isOrientationReliable(upX: Float, upY: Float): Boolean =
        hypot(upX, upY) >= MIN_PLANAR_MAGNITUDE

    /** Sudut vektor atas dunia pada bidang layar, radian -PI..PI. */
    fun planarAngle(upX: Float, upY: Float): Float = atan2(upY, upX)

    /** Bungkus ke [-PI, PI). */
    fun wrapPi(angle: Float): Float = angle - TWO_PI_F * floor((angle + PI_F) / TWO_PI_F)

    /** Sudut setir relatif terhadap titik tengah; positif = belok kanan (HP diputar searah jarum jam). */
    fun deltaFromCenter(angle: Float, center: Float): Float = wrapPi(angle - center)

    /**
     * Sudut relatif (radian) -> nilai setir -1..+1 dengan sensitivitas dan deadzone.
     * Deadzone dikurangkan lalu diskalakan ulang supaya gerak keluar dari deadzone tetap mulus (tanpa lompatan).
     */
    fun shape(angleRad: Float, sensitivity: Float, deadzonePercent: Float): Float {
        val raw = ((angleRad / FULL_LOCK_RAD) * sensitivity).coerceIn(-1f, 1f)
        val dz = (deadzonePercent / 100f).coerceIn(0f, 0.25f)
        if (abs(raw) <= dz) return 0f
        return ((abs(raw) - dz) / (1f - dz)).coerceIn(0f, 1f) * sign(raw)
    }
}
