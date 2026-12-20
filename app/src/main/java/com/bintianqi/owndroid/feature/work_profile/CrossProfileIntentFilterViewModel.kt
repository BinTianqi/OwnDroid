package com.bintianqi.owndroid.feature.work_profile

import android.content.IntentFilter
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bintianqi.owndroid.MyApplication
import com.bintianqi.owndroid.PrivilegeHelper
import com.bintianqi.owndroid.feature.settings.SettingsRepository
import com.bintianqi.owndroid.utils.DefaultJson
import com.bintianqi.owndroid.utils.ToastChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class CrossProfileIntentFilterViewModel(
    val application: MyApplication, val ph: PrivilegeHelper,
    val repo: CrossProfileIntentFilterRepository, val toastChannel: ToastChannel,
    val sr: SettingsRepository
) : ViewModel() {
    val filterListState = MutableStateFlow(emptyList<IntentFilterEntry>())
    val filtersChangedState = MutableStateFlow(false)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            filterListState.value = repo.getAllFilters()
            filtersChangedState.value = sr.data.cpifChanged
        }
    }

    fun addFilter(
        options: IntentFilterOptions, emptyMime: Boolean, direction: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = repo.setFilter(null, options, emptyMime, direction)
            filterListState.update {
                it + IntentFilterEntry(
                    id, options, System.currentTimeMillis(), emptyMime, direction
                )
            }
            setFilterChanged(true)
        }
    }

    fun updateFilter(
        id: Long, options: IntentFilterOptions, emptyMime: Boolean, direction: Int
    ) {
        repo.setFilter(id, options, emptyMime, direction)
        filterListState.update { list ->
            val index = list.indexOfFirst { it.id == id }
            val newList = list.toMutableList()
            newList[index] = IntentFilterEntry(
                id, options, System.currentTimeMillis(), emptyMime, direction, list[index].enabled
            )
            newList.sortedByDescending { it.time }
        }
        setFilterChanged(true)
    }

    fun setEnabled(id: Long, enabled: Boolean) {
        repo.setEnabled(id, enabled)
        filterListState.update { list ->
            val index = list.indexOfFirst { it.id == id }
            val old = list[index]
            val newList = list.toMutableList()
            newList[index] = old.copy(enabled = enabled)
            newList
        }
        setFilterChanged(true)
    }

    fun addPreset(preset: IntentFilterPreset, direction: Int) {
        addFilter(
            IntentFilterOptions(
                listOf(preset.action), listOf(preset.category), listOf(preset.mimeType)
            ),
            false, direction
        )
        toastChannel.sendStatus(true)
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteById(id)
            filterListState.update { list -> list.filter { it.id != id } }
            setFilterChanged(true)
        }
    }

    fun deleteAllFilters() {
        repo.deleteAllCrossProfileIntentFilters()
        filterListState.value = emptyList()
        setFilterChanged(true)
    }

    fun applyFilters() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = mutableListOf<Pair<IntentFilter, Int>>()
            filterListState.value.forEach {
                if (it.enabled) {
                    list += buildIntentFilter(it.options) to it.direction
                    if (it.options.mimeTypes.isNotEmpty() && it.emptyMime) {
                        val opt = it.options.copy(mimeTypes = emptyList())
                        list += buildIntentFilter(opt) to it.direction
                    }
                }
            }
            try {
                ph.safeDpmCall {
                    dpm.clearCrossProfileIntentFilters(dar)
                    list.forEach {
                        dpm.addCrossProfileIntentFilter(dar, it.first, it.second)
                    }
                }
                setFilterChanged(false)
                toastChannel.sendStatus(true)
            } catch (e: Exception) {
                e.printStackTrace()
                toastChannel.sendStatus(false)
            }
        }
    }

    fun importFilters(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes = application.contentResolver.openInputStream(uri)!!.use {
                    it.readBytes().decodeToString()
                }
                val jsonArray = Json.decodeFromString<JsonArray>(bytes)
                if (jsonArray.isEmpty()) return@launch
                parseImport(jsonArray)
                filterListState.value = repo.getAllFilters()
                setFilterChanged(true)
            } catch (e: Exception) {
                e.printStackTrace()
                toastChannel.sendStatus(false)
            }
        }
    }

    private fun parseImport(jsonArray: JsonArray) {
        if (jsonArray[0].jsonObject["id"] == null) {
            // V1: List<IntentFilterOptions>
            jsonArray.forEach {
                val opt = DefaultJson.decodeFromJsonElement<IntentFilterOptions>(it)
                addFilter(
                    opt, false, it.jsonObject["direction"]!!.jsonPrimitive.int
                )
            }
        } else {
            // V2: List<IntentFilterEntry>
            val data = DefaultJson.decodeFromJsonElement<List<IntentFilterEntry>>(jsonArray)
            data.forEach {
                addFilter(it.options, it.emptyMime, it.direction)
            }
        }
    }

    fun exportFilters(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val data = filterListState.value
            val bytes = Json.encodeToString(data).encodeToByteArray()
            application.contentResolver.openOutputStream(uri)!!.use {
                it.write(bytes)
            }
            toastChannel.sendStatus(true)
        }
    }

    private fun setFilterChanged(changed: Boolean) {
        filtersChangedState.value = changed
        sr.update { it.cpifChanged = changed }
    }

    companion object {
        fun buildIntentFilter(options: IntentFilterOptions): IntentFilter {
            val filter = IntentFilter()
            options.actions.forEach {
                filter.addAction(it)
            }
            options.categories.forEach {
                filter.addCategory(it)
            }
            options.mimeTypes.forEach {
                filter.addDataType(it)
            }
            return filter
        }
    }
}
