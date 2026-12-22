package io.tauhid.player.di

import io.tauhid.player.preferences.AdvancedPreferences
import io.tauhid.player.preferences.AppearancePreferences
import io.tauhid.player.preferences.AudioPreferences
import io.tauhid.player.preferences.BrowserPreferences
import io.tauhid.player.preferences.DecoderPreferences
import io.tauhid.player.preferences.FoldersPreferences
import io.tauhid.player.preferences.GesturePreferences
import io.tauhid.player.preferences.PlayerPreferences
import io.tauhid.player.preferences.SettingsManager
import io.tauhid.player.preferences.SubtitlesPreferences
import io.tauhid.player.preferences.preference.AndroidPreferenceStore
import io.tauhid.player.preferences.preference.PreferenceStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val PreferencesModule =
  module {
    single { AndroidPreferenceStore(androidContext()) }.bind(PreferenceStore::class)

    single { AppearancePreferences(get()) }
    singleOf(::PlayerPreferences)
    singleOf(::GesturePreferences)
    singleOf(::DecoderPreferences)
    singleOf(::SubtitlesPreferences)
    singleOf(::AudioPreferences)
    singleOf(::AdvancedPreferences)
    single { BrowserPreferences(get(), androidContext()) }
    singleOf(::FoldersPreferences)
    singleOf(::SettingsManager)
  }
