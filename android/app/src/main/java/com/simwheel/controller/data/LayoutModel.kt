package com.simwheel.controller.data

import kotlin.math.roundToInt

/**
 * Elemen kokpit yang bisa dipindah, diubah ukurannya, dan disembunyikan lewat Layout Customizer.
 *
 * Urutan enum = urutan gambar (elemen yang lebih akhir digambar di atas). Elemen inti (pedal, paddle,
 * HUD, steering bar, PAUSE) sengaja `optional = false`: kalau semuanya bisa disembunyikan, pengguna
 * bisa terkunci tanpa jalan masuk ke Layout Customizer.
 */
enum class LayoutElementId(
    val displayLabel: String,
    val optional: Boolean,
    val minWidth: Float,
    val minHeight: Float,
) {
    BRAKE("Brake", false, 0.05f, 0.30f),
    GAS("Gas", false, 0.05f, 0.30f),
    PADDLE_DOWN("Shift down", false, 0.03f, 0.25f),
    PADDLE_UP("Shift up", false, 0.03f, 0.25f),
    HUD("Top bar", false, 0.30f, 0.05f),
    STEERING("Steering", false, 0.20f, 0.06f),
    TELEMETRY("Connection", true, 0.20f, 0.10f),
    DRS("DRS (Y)", true, 0.05f, 0.06f),
    ERS("ERS (A)", true, 0.05f, 0.06f),
    CAM("Camera (X)", true, 0.05f, 0.06f),
    PAUSE("Pause", false, 0.06f, 0.07f),
    HANDBRAKE("Handbrake (B)", true, 0.06f, 0.07f),
    STEER_LEFT("Steer left", true, 0.08f, 0.06f),
    STEER_RIGHT("Steer right", true, 0.08f, 0.06f),
    STICK("Stick", true, 0.12f, 0.16f),
}

/** Empat preset siap pakai. */
enum class LayoutPreset(val label: String) {
    GT("GT"),
    F1("F1"),
    RALLY("Rally"),
    CASUAL("Casual"),
}

/**
 * Posisi elemen dalam koordinat ternormalisasi 0.0f..1.0f terhadap area kokpit
 * (area setelah inset 28dp kiri/kanan dan 14dp atas/bawah).
 */
data class LayoutRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

data class LayoutItem(
    val id: LayoutElementId,
    val rect: LayoutRect,
    val visible: Boolean = true,
)

/**
 * Konfigurasi layout yang disimpan sebagai JSON di DataStore.
 * [gyroRightStick] = opsi Casual Gamepad: kemiringan gyro menggerakkan Right Stick (kamera).
 */
data class LayoutConfig(
    val preset: LayoutPreset = LayoutPreset.GT,
    val gyroRightStick: Boolean = false,
    val items: List<LayoutItem> = emptyList(),
) {
    fun item(id: LayoutElementId): LayoutItem? = items.firstOrNull { it.id == id }

    fun isVisible(id: LayoutElementId): Boolean = item(id)?.visible == true

    /** Mengganti posisi/ukuran satu elemen tanpa mengubah elemen lain. */
    fun withRect(id: LayoutElementId, rect: LayoutRect): LayoutConfig = copy(
        items = items.map { item ->
            if (item.id == id) item.copy(rect = rect) else item
        },
    )

    /** Hanya elemen opsional yang boleh disembunyikan (elemen inti selalu ada). */
    fun toggleVisibility(id: LayoutElementId): LayoutConfig = copy(
        items = items.map { item ->
            if (item.id == id && item.id.optional) item.copy(visible = !item.visible) else item
        },
    )
}

/**
 * Matematika layout murni (tanpa Android) supaya bisa diuji unit test.
 * Snap-to-grid memakai 40 x 40 divisi (= langkah 2.5%) di kedua sumbu, sehingga
 * posisi kiri/kanan mudah dibuat simetris.
 */
object LayoutMath {
    const val GRID_DIVISIONS = 40
    const val GRID_STEP = 1f / GRID_DIVISIONS

    fun snap(value: Float): Float {
        val clamped = value.coerceIn(0f, 1f)
        return (clamped * GRID_DIVISIONS).roundToInt() / GRID_DIVISIONS.toFloat()
    }

    /** Paksa rect tetap di dalam arena dan tidak lebih kecil dari ukuran minimum elemen. */
    fun normalize(rect: LayoutRect, minWidth: Float, minHeight: Float): LayoutRect {
        val width = rect.width.coerceIn(minWidth, 1f)
        val height = rect.height.coerceIn(minHeight, 1f)
        val x = rect.x.coerceIn(0f, (1f - width).coerceAtLeast(0f))
        val y = rect.y.coerceIn(0f, (1f - height).coerceAtLeast(0f))
        return LayoutRect(x, y, width, height)
    }

    /**
     * Geser elemen sejauh (dx, dy) dalam koordinat ternormalisasi, lalu snap ke grid.
     * Ukuran elemen tidak berubah; posisi tidak boleh keluar arena.
     */
    fun move(
        start: LayoutRect,
        dx: Float,
        dy: Float,
        minWidth: Float,
        minHeight: Float,
    ): LayoutRect {
        val base = normalize(start, minWidth, minHeight)
        val x = snap(base.x + dx).coerceIn(0f, (1f - base.width).coerceAtLeast(0f))
        val y = snap(base.y + dy).coerceIn(0f, (1f - base.height).coerceAtLeast(0f))
        return LayoutRect(x, y, base.width, base.height)
    }

    /** Ubah ukuran dari sudut kanan-bawah, snap ke grid, hormati ukuran minimum dan tepi arena. */
    fun resize(
        start: LayoutRect,
        dw: Float,
        dh: Float,
        minWidth: Float,
        minHeight: Float,
    ): LayoutRect {
        val base = normalize(start, minWidth, minHeight)
        val maxWidth = (1f - base.x).coerceAtLeast(minWidth)
        val maxHeight = (1f - base.y).coerceAtLeast(minHeight)
        val width = snap(base.width + dw).coerceIn(minWidth, maxWidth)
        val height = snap(base.height + dh).coerceIn(minHeight, maxHeight)
        return LayoutRect(base.x, base.y, width, height)
    }

    /**
     * Mode Gyro tidak menampilkan tombol Belok kiri/kanan. Jika tombol itu tepat di bawah panel setir dan tidak ada
     * elemen lain yang memakai tempatnya, panel setir melebar ke sana supaya tidak ada ruang kosong.
     */
    fun steeringRectInGyro(layout: LayoutConfig): LayoutRect {
        val bar = layout.item(LayoutElementId.STEERING)?.rect ?: return LayoutRect(0f, 0f, 0f, 0f)
        val left = layout.item(LayoutElementId.STEER_LEFT)?.rect ?: return bar
        val right = layout.item(LayoutElementId.STEER_RIGHT)?.rect ?: return bar

        val gap = minOf(left.y, right.y) - bar.bottom
        val inColumn = left.x >= bar.x - EPS && right.right <= bar.right + EPS
        if (gap < -EPS || gap > GRID_STEP * 2 || !inColumn) return bar

        val grown = bar.copy(height = maxOf(left.bottom, right.bottom) - bar.y)
        val occupied = layout.items.any {
            it.visible && it.id !in STEERING_GROUP &&
                it.rect.x < grown.right - EPS && it.rect.right > grown.x + EPS &&
                it.rect.y < grown.bottom - EPS && it.rect.bottom > grown.y + EPS
        }
        return if (occupied) bar else grown
    }

    private const val EPS = 1e-4f
    private val STEERING_GROUP =
        setOf(LayoutElementId.STEERING, LayoutElementId.STEER_LEFT, LayoutElementId.STEER_RIGHT)

    /** Posisi pixel untuk Compose: offset & size dihitung dari rect ternormalisasi. */
    fun px(value: Float, arenaPx: Float): Int = (value * arenaPx).roundToInt()
}
