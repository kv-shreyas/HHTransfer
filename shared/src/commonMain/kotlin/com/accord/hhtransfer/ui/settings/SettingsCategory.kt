package com.accord.hhtransfer.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.settings_cat_about
import com.accord.hhtransfer.resources.settings_cat_about_desc
import com.accord.hhtransfer.resources.settings_cat_account
import com.accord.hhtransfer.resources.settings_cat_account_desc
import com.accord.hhtransfer.resources.settings_cat_appearance
import com.accord.hhtransfer.resources.settings_cat_appearance_desc
import com.accord.hhtransfer.resources.settings_cat_folders
import com.accord.hhtransfer.resources.settings_cat_folders_desc
import com.accord.hhtransfer.resources.settings_cat_device_app
import com.accord.hhtransfer.resources.settings_cat_device_app_desc
import org.jetbrains.compose.resources.StringResource

/** The groups Settings is split into, each listed on the left with a summary of what it holds. */
enum class SettingsCategory(val title: StringResource, val description: StringResource) {
    Appearance(Res.string.settings_cat_appearance, Res.string.settings_cat_appearance_desc),
    Folders(Res.string.settings_cat_folders, Res.string.settings_cat_folders_desc),
    DeviceApp(Res.string.settings_cat_device_app, Res.string.settings_cat_device_app_desc),
    Account(Res.string.settings_cat_account, Res.string.settings_cat_account_desc),
    About(Res.string.settings_cat_about, Res.string.settings_cat_about_desc),
}
