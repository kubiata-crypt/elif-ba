package org.elifba.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.elifba.core.data.Settings
import org.elifba.core.data.TextSize
import org.elifba.core.data.ThemeChoice

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as ElifBaApp).settings

    /** Ayarlar okunana kadar `null`; açılış ekranı o ana kadar durur. */
    val settings: StateFlow<Settings?> =
        repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setTheme(theme: ThemeChoice) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    fun setTextSize(size: TextSize) {
        viewModelScope.launch { repository.setTextSize(size) }
    }
}
