package com.simwheel.controller.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Pembaca TYPE_GAME_ROTATION_VECTOR dengan zero-allocation di onSensorChanged,
 * low-pass filter, kalibrasi titik tengah instan (recenter), sensitivitas, dan deadzone.
 *
 * Seluruh perhitungan sudut ada di [SteeringMath] (lihat penjelasan di sana mengapa hasilnya konsisten
 * saat HP diputar melewati 90 derajat dan saat layar di-Flip 180 derajat). Class ini hanya
 * mengurus sensor, filter, dan titik tengah.
 */
class SteeringSensorManager(
    context: Context,
    private val onSteerUpdated: (normalized: Float, angleDegrees: Float) -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    val isAvailable: Boolean = rotationSensor != null

    // Buffer array pre-allocated agar onSensorChanged tidak membuat objek baru
    private val rotationMatrix = FloatArray(9)

    @Volatile
    private var active = false

    @Volatile
    private var hasCenter = false

    @Volatile
    private var centerAngleRad = 0f

    @Volatile
    private var filteredAngleRad = 0f

    @Volatile
    var sensitivity: Float = 1.2f

    @Volatile
    var deadzonePercent: Float = 4f

    fun start() {
        val sensor = rotationSensor ?: return
        if (active) return
        active = true
        hasCenter = false
        filteredAngleRad = 0f
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        if (!active) return
        active = false
        sensorManager.unregisterListener(this)
    }

    /** Pose HP saat ini menjadi titik lurus (0 derajat). Titik tengah baru diambil dari event sensor berikutnya. */
    fun recenter() {
        hasCenter = false
        filteredAngleRad = 0f
        onSteerUpdated(0f, 0f)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!active || event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR) return

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

        // Baris ke-3 matriks rotasi (R[6], R[7], R[8]) = vektor "atas dunia" dalam koordinat perangkat.
        val upX = rotationMatrix[6]
        val upY = rotationMatrix[7]

        // HP hampir datar: arah setir tidak bisa ditentukan, tahan nilai terakhir
        if (!SteeringMath.isOrientationReliable(upX, upY)) return

        val angle = SteeringMath.planarAngle(upX, upY)

        if (!hasCenter) {
            centerAngleRad = angle
            filteredAngleRad = 0f
            hasCenter = true
            onSteerUpdated(0f, 0f)
            return
        }

        val deltaRad = SteeringMath.deltaFromCenter(angle, centerAngleRad)

        // Low-pass filter (alpha 0.35f menyeimbangkan responsivitas & kehalusan)
        filteredAngleRad += FILTER_ALPHA * (deltaRad - filteredAngleRad)

        val normalized = SteeringMath.shape(filteredAngleRad, sensitivity, deadzonePercent)
        val angleDeg = Math.toDegrees(filteredAngleRad.toDouble()).toFloat()
        onSteerUpdated(normalized, angleDeg)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Tidak diperlukan aksi khusus
    }

    private companion object {
        const val FILTER_ALPHA = 0.35f
    }
}
