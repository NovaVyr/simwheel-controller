package com.simwheel.controller.data

/**
 * Empat preset layout kokpit. Semua koordinat ternormalisasi terhadap area kokpit
 * (setelah inset layar), jadi hasilnya sama di berbagai ukuran layar.
 *
 * Catatan: pedal/paddle/HUD/steering bar/PAUSE selalu terlihat agar pengguna tidak
 * kehilangan jalan masuk ke Layout Customizer. Tombol bantuan balap, handbrake,
 * tombol kemudi mode Buttons, telemetri, dan stick analog bisa di-toggle.
 */
object LayoutPresets {

    private data class Spec(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val visible: Boolean = true,
    )

    private fun spec(x: Float, y: Float, width: Float, height: Float, visible: Boolean = true) =
        Spec(x, y, width, height, visible)

    fun create(preset: LayoutPreset): LayoutConfig = when (preset) {
        LayoutPreset.GT -> gt()
        LayoutPreset.F1 -> f1()
        LayoutPreset.RALLY -> rally()
        LayoutPreset.CASUAL -> casual()
    }

    /** Setir + pedal + paddle + tombol standar (DRS/ERS/CAM/PAUSE). */
    fun gt(): LayoutConfig = build(
        preset = LayoutPreset.GT,
        specs = mapOf(
            LayoutElementId.BRAKE to spec(0f, 0f, 0.15f, 1f),
            LayoutElementId.GAS to spec(0.85f, 0f, 0.15f, 1f),
            LayoutElementId.PADDLE_DOWN to spec(0.175f, 0f, 0.10f, 1f),
            LayoutElementId.PADDLE_UP to spec(0.725f, 0f, 0.10f, 1f),
            LayoutElementId.HUD to spec(0.30f, 0f, 0.40f, 0.125f),
            LayoutElementId.STEERING to spec(0.30f, 0.25f, 0.40f, 0.20f),
            LayoutElementId.TELEMETRY to spec(0.30f, 0.135f, 0.40f, 0.10f),
            LayoutElementId.DRS to spec(0.30f, 0.70f, 0.0925f, 0.30f),
            LayoutElementId.ERS to spec(0.4025f, 0.70f, 0.0925f, 0.30f),
            LayoutElementId.CAM to spec(0.505f, 0.70f, 0.0925f, 0.30f),
            LayoutElementId.PAUSE to spec(0.6075f, 0.70f, 0.0925f, 0.30f),
            LayoutElementId.HANDBRAKE to spec(0.30f, 0.475f, 0.40f, 0.20f, visible = false),
            LayoutElementId.STEER_LEFT to spec(0.30f, 0.475f, 0.195f, 0.20f),
            LayoutElementId.STEER_RIGHT to spec(0.505f, 0.475f, 0.195f, 0.20f),
            LayoutElementId.STICK to spec(0.32f, 0.30f, 0.20f, 0.36f, visible = false),
        ),
        gyroRightStick = false,
    )

    /** Fokus paddle lebar, DRS/ERS besar, telemetri ringkas. */
    fun f1(): LayoutConfig = build(
        preset = LayoutPreset.F1,
        specs = mapOf(
            LayoutElementId.BRAKE to spec(0f, 0f, 0.125f, 1f),
            LayoutElementId.GAS to spec(0.875f, 0f, 0.125f, 1f),
            LayoutElementId.PADDLE_DOWN to spec(0.15f, 0f, 0.125f, 1f),
            LayoutElementId.PADDLE_UP to spec(0.725f, 0f, 0.125f, 1f),
            LayoutElementId.HUD to spec(0.30f, 0f, 0.40f, 0.125f),
            LayoutElementId.STEERING to spec(0.30f, 0.25f, 0.40f, 0.15f),
            LayoutElementId.TELEMETRY to spec(0.30f, 0.135f, 0.40f, 0.10f),
            LayoutElementId.DRS to spec(0.30f, 0.60f, 0.195f, 0.22f),
            LayoutElementId.ERS to spec(0.505f, 0.60f, 0.195f, 0.22f),
            LayoutElementId.CAM to spec(0.30f, 0.425f, 0.195f, 0.15f, visible = false),
            LayoutElementId.PAUSE to spec(0.30f, 0.845f, 0.40f, 0.155f),
            LayoutElementId.HANDBRAKE to spec(0.505f, 0.425f, 0.195f, 0.15f, visible = false),
            LayoutElementId.STEER_LEFT to spec(0.30f, 0.425f, 0.195f, 0.15f),
            LayoutElementId.STEER_RIGHT to spec(0.505f, 0.425f, 0.195f, 0.15f),
            LayoutElementId.STICK to spec(0.32f, 0.30f, 0.20f, 0.36f, visible = false),
        ),
        gyroRightStick = false,
    )

    /** Paddle shift lebih lebar + tombol handbrake besar dan mudah dijangkau. */
    fun rally(): LayoutConfig = build(
        preset = LayoutPreset.RALLY,
        specs = mapOf(
            LayoutElementId.BRAKE to spec(0f, 0f, 0.10f, 1f),
            LayoutElementId.GAS to spec(0.90f, 0f, 0.10f, 1f),
            LayoutElementId.PADDLE_DOWN to spec(0.125f, 0f, 0.15f, 1f),
            LayoutElementId.PADDLE_UP to spec(0.725f, 0f, 0.15f, 1f),
            LayoutElementId.HUD to spec(0.30f, 0f, 0.40f, 0.125f),
            LayoutElementId.STEERING to spec(0.30f, 0.25f, 0.40f, 0.16f),
            LayoutElementId.TELEMETRY to spec(0.30f, 0.135f, 0.40f, 0.10f),
            LayoutElementId.DRS to spec(0.30f, 0.435f, 0.125f, 0.165f, visible = false),
            LayoutElementId.ERS to spec(0.4375f, 0.435f, 0.125f, 0.165f, visible = false),
            LayoutElementId.CAM to spec(0.575f, 0.435f, 0.125f, 0.165f, visible = false),
            LayoutElementId.PAUSE to spec(0.56f, 0.625f, 0.14f, 0.375f),
            LayoutElementId.HANDBRAKE to spec(0.30f, 0.625f, 0.25f, 0.375f),
            LayoutElementId.STEER_LEFT to spec(0.30f, 0.435f, 0.195f, 0.165f),
            LayoutElementId.STEER_RIGHT to spec(0.505f, 0.435f, 0.195f, 0.165f),
            LayoutElementId.STICK to spec(0.32f, 0.30f, 0.20f, 0.36f, visible = false),
        ),
        gyroRightStick = false,
    )

    /** Stick analog virtual + opsi gyro -> Right Stick untuk kamera game kasual. */
    fun casual(): LayoutConfig = build(
        preset = LayoutPreset.CASUAL,
        specs = mapOf(
            LayoutElementId.BRAKE to spec(0.825f, 0.025f, 0.075f, 0.95f),
            LayoutElementId.GAS to spec(0.925f, 0.025f, 0.075f, 0.95f),
            LayoutElementId.PADDLE_DOWN to spec(0.20f, 0.025f, 0.075f, 0.95f),
            LayoutElementId.PADDLE_UP to spec(0.725f, 0.025f, 0.075f, 0.95f),
            LayoutElementId.HUD to spec(0.30f, 0f, 0.40f, 0.125f),
            LayoutElementId.STEERING to spec(0.30f, 0.25f, 0.40f, 0.20f),
            LayoutElementId.TELEMETRY to spec(0.30f, 0.135f, 0.40f, 0.10f),
            LayoutElementId.DRS to spec(0.30f, 0.475f, 0.125f, 0.20f, visible = false),
            LayoutElementId.ERS to spec(0.4375f, 0.475f, 0.125f, 0.20f, visible = false),
            LayoutElementId.CAM to spec(0.575f, 0.475f, 0.125f, 0.20f, visible = false),
            LayoutElementId.PAUSE to spec(0.30f, 0.70f, 0.195f, 0.30f),
            LayoutElementId.HANDBRAKE to spec(0.505f, 0.70f, 0.195f, 0.30f),
            LayoutElementId.STEER_LEFT to spec(0.30f, 0.475f, 0.195f, 0.20f),
            LayoutElementId.STEER_RIGHT to spec(0.505f, 0.475f, 0.195f, 0.20f),
            LayoutElementId.STICK to spec(0.02f, 0.55f, 0.17f, 0.38f),
        ),
        gyroRightStick = true,
    )

    private fun build(
        preset: LayoutPreset,
        specs: Map<LayoutElementId, Spec>,
        gyroRightStick: Boolean,
    ): LayoutConfig {
        val items = LayoutElementId.entries.map { id ->
            val s = specs[id] ?: hiddenDefault(id)
            LayoutItem(
                id = id,
                rect = LayoutMath.normalize(
                    LayoutRect(s.x, s.y, s.width, s.height),
                    id.minWidth,
                    id.minHeight,
                ),
                visible = s.visible,
            )
        }
        return LayoutConfig(preset = preset, gyroRightStick = gyroRightStick, items = items)
    }

    /** Posisi cadangan untuk elemen yang tidak disebut preset (tetap tersembunyi). */
    private fun hiddenDefault(id: LayoutElementId): Spec = when (id) {
        LayoutElementId.TELEMETRY -> spec(0.30f, 0.30f, 0.40f, 0.35f, visible = false)
        LayoutElementId.DRS -> spec(0.30f, 0.70f, 0.09f, 0.12f, visible = false)
        LayoutElementId.ERS -> spec(0.40f, 0.70f, 0.09f, 0.12f, visible = false)
        LayoutElementId.CAM -> spec(0.50f, 0.70f, 0.09f, 0.12f, visible = false)
        LayoutElementId.HANDBRAKE -> spec(0.40f, 0.82f, 0.18f, 0.14f, visible = false)
        LayoutElementId.STEER_LEFT -> spec(0.30f, 0.70f, 0.195f, 0.13f, visible = false)
        LayoutElementId.STEER_RIGHT -> spec(0.505f, 0.70f, 0.195f, 0.13f, visible = false)
        LayoutElementId.STICK -> spec(0.32f, 0.30f, 0.20f, 0.36f, visible = false)
        else -> spec(0.30f, 0.30f, 0.10f, 0.10f, visible = false)
    }
}
