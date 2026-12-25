package com.alea.trng.data

import android.content.Context
import com.alea.trng.core.EntropyConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class ToolKind(val titleUk: String) {
    COIN("Монетка"),
    DICE("Кубики"),
    WHEEL("Колесо"),
    CARDS("Карти"),
    NUMBERS("Числа"),
    DECISION("Рішення"),
    TEAMS("Команди"),
    CRYPTO("Ключі"),
    FINGERS("Палець-жереб"),
    LOTTERY("Сліпий жереб"),
    TIMER("Таймер-сюрприз"),
    LETTERS("Літери"),
    SPINNER("Стрілка 360°")
}

data class HistoryEntry(
    val id: Long,
    val tool: ToolKind,
    val timestampMs: Long,
    val primaryResult: String,
    val details: String,
    val sourceLabel: String
)

enum class PresetCategory(val titleUk: String) {
    WHEEL("Колеса"),
    DICE("Кубики"),
    LIST("Списки")
}

data class SavedPreset(
    val id: String,
    val category: PresetCategory,
    val name: String,
    val items: List<String>,
    val weights: List<Int> = emptyList()
)

class AppStorage(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("alea_prefs", Context.MODE_PRIVATE)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _presets = MutableStateFlow<List<SavedPreset>>(emptyList())
    val presets: StateFlow<List<SavedPreset>> = _presets.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    init {
        _hapticsEnabled.value = prefs.getBoolean(KEY_HAPTICS, true)
        _history.value = loadHistory()
        _presets.value = loadOrSeedPresets()
    }

    fun loadEntropyConfig(): EntropyConfig {
        return EntropyConfig(
            useSensors = prefs.getBoolean(KEY_CFG_SENSORS, true),
            useMicrophone = prefs.getBoolean(KEY_CFG_MIC, false),
            useCamera = prefs.getBoolean(KEY_CFG_CAMERA, false),
            useHardwareOsRng = prefs.getBoolean(KEY_CFG_HW, true),
            useVonNeumann = prefs.getBoolean(KEY_CFG_VN, true)
        )
    }

    fun saveEntropyConfig(config: EntropyConfig) {
        prefs.edit()
            .putBoolean(KEY_CFG_SENSORS, config.useSensors)
            .putBoolean(KEY_CFG_MIC, config.useMicrophone)
            .putBoolean(KEY_CFG_CAMERA, config.useCamera)
            .putBoolean(KEY_CFG_HW, config.useHardwareOsRng)
            .putBoolean(KEY_CFG_VN, config.useVonNeumann)
            .apply()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun addHistory(
        tool: ToolKind,
        primaryResult: String,
        details: String,
        sourceLabel: String
    ) {
        val entry = HistoryEntry(
            id = System.nanoTime(),
            tool = tool,
            timestampMs = System.currentTimeMillis(),
            primaryResult = primaryResult,
            details = details,
            sourceLabel = sourceLabel
        )
        val updated = (listOf(entry) + _history.value).take(MAX_HISTORY)
        _history.value = updated
        persistHistory(updated)
    }

    fun restoreHistoryEntry(entry: HistoryEntry) {
        if (_history.value.any { it.id == entry.id }) return
        val updated = (_history.value + entry).sortedByDescending { it.timestampMs }.take(MAX_HISTORY)
        _history.value = updated
        persistHistory(updated)
    }

    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun deleteHistoryEntry(id: Long) {
        val updated = _history.value.filterNot { it.id == id }
        _history.value = updated
        persistHistory(updated)
    }

    fun savePreset(preset: SavedPreset) {
        val current = _presets.value.toMutableList()
        val idx = current.indexOfFirst { it.id == preset.id }
        if (idx >= 0) {
            current[idx] = preset
        } else {
            current.add(0, preset)
        }
        _presets.value = current
        persistPresets(current)
    }

    fun deletePreset(id: String) {
        val updated = _presets.value.filterNot { it.id == id }
        _presets.value = updated
        persistPresets(updated)
    }

    private fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tool = ToolKind.entries.firstOrNull { it.name == o.optString("tool") }
                        ?: continue
                    add(
                        HistoryEntry(
                            id = o.optLong("id", i.toLong()),
                            tool = tool,
                            timestampMs = o.optLong("ts", 0L),
                            primaryResult = o.optString("res"),
                            details = o.optString("det"),
                            sourceLabel = o.optString("src")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistHistory(items: List<HistoryEntry>) {
        val snapshot = items.toList()
        ioScope.launch {
            val arr = JSONArray()
            for (item in snapshot) {
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("tool", item.tool.name)
                        put("ts", item.timestampMs)
                        put("res", item.primaryResult)
                        put("det", item.details)
                        put("src", item.sourceLabel)
                    }
                )
            }
            prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
        }
    }

    private fun loadOrSeedPresets(): List<SavedPreset> {
        val seeded = prefs.getBoolean(KEY_PRESETS_SEEDED, false)
        val raw = prefs.getString(KEY_PRESETS, null)
        if (seeded && raw != null) {
            val parsed = runCatching {
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val cat = PresetCategory.entries.firstOrNull { it.name == o.optString("cat") }
                            ?: continue
                        val itemsArr = o.optJSONArray("items") ?: JSONArray()
                        val items = buildList(itemsArr.length()) {
                            for (j in 0 until itemsArr.length()) {
                                add(itemsArr.optString(j))
                            }
                        }
                        val weightsArr = o.optJSONArray("weights")
                        val weights = if (weightsArr != null) {
                            buildList(weightsArr.length()) {
                                for (j in 0 until weightsArr.length()) {
                                    add(weightsArr.optInt(j, 1).coerceIn(1, 10))
                                }
                            }
                        } else {
                            emptyList()
                        }
                        add(
                            SavedPreset(
                                id = o.optString("id"),
                                category = cat,
                                name = o.optString("name"),
                                items = items,
                                weights = weights
                            )
                        )
                    }
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }

        val defaults = listOf(
            SavedPreset(
                id = "wheel_dinner",
                category = PresetCategory.WHEEL,
                name = "Що на вечерю?",
                items = listOf("Піца", "Суші", "Бургер", "Борщ", "Паста", "Шаурма")
            ),
            SavedPreset(
                id = "wheel_dishes",
                category = PresetCategory.WHEEL,
                name = "Хто миє посуд?",
                items = listOf("Гравець 1", "Гравець 2", "Гравець 3", "Усі разом")
            ),
            SavedPreset(
                id = "wheel_movie",
                category = PresetCategory.WHEEL,
                name = "Вечірній фільм",
                items = listOf("Трилер", "Комедія", "Фантастика", "Детектив", "Аніме", "Класика")
            ),
            SavedPreset(
                id = "dice_classic",
                category = PresetCategory.DICE,
                name = "Класичні 2d6",
                items = listOf("D6:2", "MOD:0")
            ),
            SavedPreset(
                id = "dice_dnd",
                category = PresetCategory.DICE,
                name = "D&D Атака 1d20 + 1d8",
                items = listOf("D20:1", "D8:1", "MOD:3")
            ),
            SavedPreset(
                id = "dice_percent",
                category = PresetCategory.DICE,
                name = "Перевірка d100",
                items = listOf("D100:1", "MOD:0")
            ),
            SavedPreset(
                id = "list_boardgames",
                category = PresetCategory.LIST,
                name = "Настільні ігри",
                items = listOf("Кодові імена", "Каркассон", "Монополія", "Мафія", "Уно", "Шахи")
            ),
            SavedPreset(
                id = "list_players",
                category = PresetCategory.LIST,
                name = "Учасники (приклад)",
                items = listOf("Олег", "Ірина", "Максим", "Софія", "Тарас", "Дарина")
            )
        )
        persistPresets(defaults)
        prefs.edit().putBoolean(KEY_PRESETS_SEEDED, true).apply()
        return defaults
    }

    private fun persistPresets(items: List<SavedPreset>) {
        val snapshot = items.toList()
        ioScope.launch {
            val arr = JSONArray()
            for (p in snapshot) {
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("cat", p.category.name)
                        put("name", p.name)
                        put("items", JSONArray(p.items))
                        if (p.weights.isNotEmpty()) {
                            put("weights", JSONArray(p.weights))
                        }
                    }
                )
            }
            prefs.edit().putString(KEY_PRESETS, arr.toString()).apply()
        }
    }

    companion object {
        const val MAX_HISTORY = 200
        private const val KEY_HISTORY = "history_json"
        private const val KEY_PRESETS = "presets_json"
        private const val KEY_PRESETS_SEEDED = "presets_seeded"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_CFG_SENSORS = "cfg_sensors"
        private const val KEY_CFG_MIC = "cfg_mic"
        private const val KEY_CFG_CAMERA = "cfg_camera"
        private const val KEY_CFG_HW = "cfg_hw"
        private const val KEY_CFG_VN = "cfg_vn"
    }
}
