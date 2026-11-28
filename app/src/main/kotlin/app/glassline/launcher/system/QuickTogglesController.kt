package app.glassline.launcher.system

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class QuickTogglesState(
    val wifiEnabled: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val flashlightOn: Boolean = false,
    val flashlightAvailable: Boolean = false,
)

class QuickTogglesController(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val cameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val backFlashCameraId: String? = findBackFlashCameraId()

    // Avoid reading _state from readInitialState() while _state itself is being initialized.
    // AppContainer creates this controller during Application.onCreate(), so the old pattern
    // caused a startup NullPointerException before MainActivity could launch.
    private val _state = MutableStateFlow(
        QuickTogglesState(flashlightAvailable = backFlashCameraId != null),
    )
    val state: StateFlow<QuickTogglesState> = _state.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == backFlashCameraId) {
                _state.value = _state.value.copy(flashlightOn = enabled)
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == backFlashCameraId) {
                _state.value = _state.value.copy(flashlightOn = false)
            }
        }
    }

    init {
        if (backFlashCameraId != null) {
            runCatching {
                cameraManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            }
        }
        refresh()
    }

    fun refresh() {
        _state.value = readInitialState()
    }

    private fun readInitialState(): QuickTogglesState {
        val wifi = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
        val bt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            false
        } else {
            runCatching { bluetoothManager?.adapter?.isEnabled == true }.getOrDefault(false)
        }
        return QuickTogglesState(
            wifiEnabled = wifi,
            bluetoothEnabled = bt,
            flashlightOn = false,
            flashlightAvailable = backFlashCameraId != null,
        )
    }

    fun toggleFlashlight(): Boolean {
        val id = backFlashCameraId ?: return false
        val next = !_state.value.flashlightOn
        return runCatching {
            cameraManager?.setTorchMode(id, next)
            _state.value = _state.value.copy(flashlightOn = next)
            true
        }.getOrDefault(false)
    }

    fun toggleOrOpenWifi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val intent = Intent(Settings.Panel.ACTION_WIFI).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                val wm = wifiManager ?: return
                wm.isWifiEnabled = !wm.isWifiEnabled
                refresh()
            }
        }
    }

    fun openBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun findBackFlashCameraId(): String? {
        val cm = cameraManager ?: return null
        return runCatching {
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                hasFlash && facingBack
            }
        }.getOrNull()
    }

    fun dispose() {
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
    }
}
