package se.nymberg.vattenpass

import android.content.Context
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import se.nymberg.vattenpass.databinding.ActivityMainBinding
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: VattenpassPrefs
    private lateinit var sensorManager: SensorManager
    private var sensor: Sensor? = null
    private var usingGravity = false

    private val gravity = FloatArray(3)
    private var frozen = false
    private var edgeMode = false

    /** En status-TextView per taktäckning, i samma ordning som ROOFINGS. */
    private val roofStatus = ArrayList<TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = VattenpassPrefs(this)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)?.also { usingGravity = true }
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        buildRoofingRows()

        binding.freezeButton.setOnClickListener {
            frozen = !frozen
            binding.freezeButton.setText(if (frozen) R.string.unfreeze else R.string.freeze)
        }
        binding.zeroButton.setOnClickListener { zeroToCurrent() }
        binding.zeroButton.setOnLongClickListener {
            prefs.clear()
            toast(getString(R.string.zero_reset))
            true
        }

        binding.modeFlat.isChecked = true
        updateModeHint()
        binding.modeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                edgeMode = checkedId == binding.modeEdge.id
                binding.bubble.visibility = if (edgeMode) android.view.View.GONE else android.view.View.VISIBLE
                updateModeHint()
            }
        }
    }

    private fun updateModeHint() {
        binding.modeHint.setText(if (edgeMode) R.string.mode_edge_hint else R.string.mode_flat_hint)
    }

    override fun onResume() {
        super.onResume()
        sensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (usingGravity) {
            gravity[0] = event.values[0]
            gravity[1] = event.values[1]
            gravity[2] = event.values[2]
        } else {
            // Lågpassfiltrera bort rörelse ur accelerometern.
            val a = 0.8f
            gravity[0] = a * gravity[0] + (1 - a) * event.values[0]
            gravity[1] = a * gravity[1] + (1 - a) * event.values[1]
            gravity[2] = a * gravity[2] + (1 - a) * event.values[2]
        }
        if (!frozen) update()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun update() {
        val gx = gravity[0]
        val gy = gravity[1]
        val gz = gravity[2]
        val norm = sqrt(gx * gx + gy * gy + gz * gz)
        if (norm < 1e-3f) return

        // Platt-läge: ytans lutning via telefonens rygg (acos gz).
        // Kant-läge: lutningen på telefonens långsida (asin gy) — för att lägga
        // en rak kortsida längs lutningen när ryggen inte kan ligga platt.
        val tilt = if (edgeMode) {
            Math.toDegrees(asin((abs(gy) / norm).coerceIn(0f, 1f).toDouble())).toFloat()
        } else {
            val rawTilt = Math.toDegrees(acos((gz / norm).coerceIn(-1f, 1f).toDouble())).toFloat()
            (rawTilt - prefs.offTilt).coerceAtLeast(0f)
        }

        // Bubblans läge: mot den höga sidan. Skärm-x höger, skärm-y ned.
        val nx = -gx / norm - prefs.offNx
        val ny = gy / norm - prefs.offNy

        binding.angle.text = getString(R.string.angle_deg, tilt)
        binding.angleSub.text = subText(tilt)
        binding.bubble.setLevel(nx, ny, tilt)
        updateRoofing(tilt)
    }

    private fun subText(tiltDeg: Float): String {
        val rad = Math.toRadians(tiltDeg.toDouble())
        val percent = (tan(rad) * 100).toFloat()
        return if (tiltDeg < 0.05f) {
            getString(R.string.sub_level)
        } else {
            val ratio = if (tan(rad) > 1e-4) 1.0 / tan(rad) else 0.0
            getString(R.string.sub_grade, percent, ratio.toFloat())
        }
    }

    private fun zeroToCurrent() {
        val gx = gravity[0]; val gy = gravity[1]; val gz = gravity[2]
        val norm = sqrt(gx * gx + gy * gy + gz * gz)
        if (norm < 1e-3f) return
        prefs.offTilt = Math.toDegrees(acos((gz / norm).coerceIn(-1f, 1f).toDouble())).toFloat()
        prefs.offNx = -gx / norm
        prefs.offNy = gy / norm
        toast(getString(R.string.zeroed))
    }

    // --- Tak-panel ---

    private fun buildRoofingRows() {
        val pad = (12 * resources.displayMetrics.density).roundToInt()
        for (r in ROOFINGS) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, pad, 0, pad)
                gravity = Gravity.CENTER_VERTICAL
            }
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val name = TextView(this).apply {
                text = r.name
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge)
            }
            val note = TextView(this).apply {
                text = getString(R.string.min_pitch, r.minDeg) + " · " + r.note
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodySmall)
                setTextColor(Color.parseColor("#5A5A50"))
            }
            texts.addView(name)
            texts.addView(note)
            val status = TextView(this).apply {
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelLarge)
            }
            row.addView(texts)
            row.addView(status)
            binding.roofingContainer.addView(row)
            roofStatus.add(status)
        }
    }

    private fun updateRoofing(tilt: Float) {
        for (i in ROOFINGS.indices) {
            val r = ROOFINGS[i]
            val ok = tilt >= r.minDeg
            roofStatus[i].apply {
                text = if (ok) getString(R.string.suitable) else getString(R.string.needs_more, r.minDeg)
                setTextColor(if (ok) Color.parseColor("#5E7D5A") else Color.parseColor("#9B968A"))
            }
        }
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
