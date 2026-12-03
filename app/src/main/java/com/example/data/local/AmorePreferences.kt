package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.amoreDataStore by preferencesDataStore(name = "amore_prefs")

enum class LoveAnimationStyle(val key: String) {
    FLOATING_HEARTS("hearts"),
    CRIMSON_PETALS("petals"),
    ROSE_BOKEH("bokeh");

    companion object {
        fun fromKey(key: String?): LoveAnimationStyle =
            entries.firstOrNull { it.key == key } ?: FLOATING_HEARTS
    }
}

data class AmoreSettings(
    val albumTitle: String = "Our Love Story",
    val albumSubtitle: String = "Captured moments saved privately on your phone",
    val liveBannerMessage: String = "Forever & Always",
    val animationStyle: LoveAnimationStyle = LoveAnimationStyle.FLOATING_HEARTS,
    val animationIntensity: Float = 0.75f,
    val shuffleEnabled: Boolean = false,
    val repeatOneEnabled: Boolean = false
)

class AmorePreferences(private val context: Context) {

    private object Keys {
        val ALBUM_TITLE = stringPreferencesKey("album_title")
        val ALBUM_SUBTITLE = stringPreferencesKey("album_subtitle")
        val LIVE_BANNER = stringPreferencesKey("live_banner_message")
        val ANIMATION_STYLE = stringPreferencesKey("animation_style")
        val ANIMATION_INTENSITY = floatPreferencesKey("animation_intensity")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_ONE = booleanPreferencesKey("repeat_one_enabled")
    }

    val settingsFlow: Flow<AmoreSettings> = context.amoreDataStore.data.map { prefs ->
        AmoreSettings(
            albumTitle = prefs[Keys.ALBUM_TITLE] ?: "Our Love Story",
            albumSubtitle = prefs[Keys.ALBUM_SUBTITLE]
                ?: "Captured moments saved privately on your phone",
            liveBannerMessage = prefs[Keys.LIVE_BANNER] ?: "Forever & Always",
            animationStyle = LoveAnimationStyle.fromKey(prefs[Keys.ANIMATION_STYLE]),
            animationIntensity = (prefs[Keys.ANIMATION_INTENSITY] ?: 0.75f).coerceIn(0.25f, 1.0f),
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatOneEnabled = prefs[Keys.REPEAT_ONE] ?: false
        )
    }

    suspend fun updateAlbumInfo(title: String, subtitle: String) {
        context.amoreDataStore.edit { prefs ->
            prefs[Keys.ALBUM_TITLE] = title.ifBlank { "Our Love Story" }
            prefs[Keys.ALBUM_SUBTITLE] = subtitle.ifBlank {
                "Captured moments saved privately on your phone"
            }
        }
    }

    suspend fun updateLiveBannerMessage(message: String) {
        context.amoreDataStore.edit { prefs ->
            prefs[Keys.LIVE_BANNER] = message.ifBlank { "Forever & Always" }
        }
    }

    suspend fun updateAnimationStyle(style: LoveAnimationStyle) {
        context.amoreDataStore.edit { prefs ->
            prefs[Keys.ANIMATION_STYLE] = style.key
        }
    }

    suspend fun updateAnimationIntensity(intensity: Float) {
        context.amoreDataStore.edit { prefs ->
            prefs[Keys.ANIMATION_INTENSITY] = intensity.coerceIn(0.25f, 1.0f)
        }
    }

    suspend fun setShuffle(enabled: Boolean) {
        context.amoreDataStore.edit { prefs ->
            prefs[Keys.SHUFFLE] = enabled
        }
    }

    suspend fun setRepeatOne(enabled: Boolean) {
        context.amoreDataStore.edit { prefs ->
            prefs[Keys.REPEAT_ONE] = enabled
        }
    }
}
