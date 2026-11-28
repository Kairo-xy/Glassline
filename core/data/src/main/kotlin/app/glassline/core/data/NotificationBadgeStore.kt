package app.glassline.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationBadgeStore {
    private val _countsByPackage = MutableStateFlow<Map<String, Int>>(emptyMap())
    val countsByPackage: StateFlow<Map<String, Int>> = _countsByPackage.asStateFlow()

    fun updateCounts(newCounts: Map<String, Int>) {
        _countsByPackage.value = newCounts
    }

    fun clear() {
        _countsByPackage.value = emptyMap()
    }
}
