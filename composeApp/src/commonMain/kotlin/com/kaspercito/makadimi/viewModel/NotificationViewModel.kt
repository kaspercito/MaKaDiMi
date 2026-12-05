package com.kaspercito.makadimi.viewModel

import androidx.lifecycle.viewModelScope
import com.kaspercito.domain.data.entities.NotificationEntity
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.repository.CommonRepository
import com.kaspercito.makadimi.viewModel.base.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class NotificationViewModel(
    commonRepository: CommonRepository,
    private val dataStore: DataStoreManager,
) : BaseViewModel() {
    private var _listNotification: MutableStateFlow<List<NotificationEntity>?> =
        MutableStateFlow(null)
    val listNotification: StateFlow<List<NotificationEntity>?> = _listNotification
    private val readLock = Mutex()
    private val storedReadThrough = dataStore.getString(READ_THROUGH_KEY).map { it?.toLongOrNull() ?: 0L }
    val readThrough = storedReadThrough.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    fun markAllRead() {
        val newest = listNotification.value?.maxOfOrNull { it.id } ?: return
        viewModelScope.launch {
            readLock.withLock {
                if (newest > storedReadThrough.first()) dataStore.putString(READ_THROUGH_KEY, newest.toString())
            }
        }
    }

    init {
        viewModelScope.launch {
            commonRepository.getAllNotifications().collect { notificationEntities ->
                _listNotification.value =
                    notificationEntities
                        // MaKaDiMi: las entradas del blog del autor original (guardadas por versiones
                        // anteriores) son publicidad; aquí solo van los lanzamientos de tus artistas.
                        ?.filterNot { it.type == NotificationEntity.TYPE_BLOG }
                        ?.sortedByDescending {
                            it.time
                        }
            }
        }
    }

    private companion object {
        const val READ_THROUGH_KEY = "artistNotificationReadThrough"
    }
}
