package app.glassline.launcher.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

data class ParallaxTilt(
    val x: Float = 0f,
    val y: Float = 0f,
)

class MotionSensorController(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _tilt = MutableStateFlow(ParallaxTilt())
    val tilt: StateFlow<ParallaxTilt> = _tilt.asStateFlow()

    private val _shakeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val shakeEvents: SharedFlow<Unit> = _shakeEvents.asSharedFlow()

    private var active = false
    private var lastShakeTimestampMs = 0L
    private var lastTiltEmitMs = 0L

    fun start() {
        if (active) return
        active = true
        rotationSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        accelSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        if (!active) return
        active = false
        sensorManager?.unregisterListener(this)
        _tilt.value = ParallaxTilt()
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                val now = System.currentTimeMillis()
                if (now - lastTiltEmitMs < 24L) return
                val rawX = event.values.getOrNull(1) ?: 0f
                val rawY = event.values.getOrNull(0) ?: 0f
                val clampedX = (rawX * 2.2f).coerceIn(-1f, 1f)
                val clampedY = (rawY * 2.2f).coerceIn(-1f, 1f)
                val prev = _tilt.value
                val nextX = prev.x * 0.78f + clampedX * 0.22f
                val nextY = prev.y * 0.78f + clampedY * 0.22f
                // Ignore micro-jitter when resting still so Compose does zero work
                if (kotlin.math.abs(nextX - prev.x) < 0.008f && kotlin.math.abs(nextY - prev.y) < 0.008f) {
                    return
                }
                lastTiltEmitMs = now
                _tilt.value = ParallaxTilt(x = nextX, y = nextY)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                if (gForce > 2.35f && now - lastShakeTimestampMs > 1_400L) {
                    lastShakeTimestampMs = now
                    _shakeEvents.tryEmit(Unit)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
