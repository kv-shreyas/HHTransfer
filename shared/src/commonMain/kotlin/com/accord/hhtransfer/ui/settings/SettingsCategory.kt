package com.accord.hhtransfer.ui.settings

import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.settings_cat_about
import com.accord.hhtransfer.resources.settings_cat_about_desc
import com.accord.hhtransfer.resources.settings_cat_account
import com.accord.hhtransfer.resources.settings_cat_account_desc
import com.accord.hhtransfer.resources.settings_cat_appearance
import com.accord.hhtransfer.resources.settings_cat_appearance_desc
import com.accord.hhtransfer.resources.settings_cat_device_app
import com.accord.hhtransfer.resources.settings_cat_device_app_desc
import com.accord.hhtransfer.resources.settings_cat_folders
import com.accord.hhtransfer.resources.settings_cat_folders_desc
import com.accord.hhtransfer.resources.st_nav_about
import com.accord.hhtransfer.resources.st_nav_account
import com.accord.hhtransfer.resources.st_nav_appearance
import com.accord.hhtransfer.resources.st_nav_device_app
import com.accord.hhtransfer.resources.st_nav_folders
import org.jetbrains.compose.resources.StringResource

/**
 * The groups Settings is split into, in the side list's order: each with its [title], a few words
 * under it in the list ([hint]), and the line under its heading ([description]).
 */
enum class SettingsCategory(val title: StringResource, val hint: StringResource, val description: StringResource) {
    Account(Res.string.settings_cat_account, Res.string.st_nav_account, Res.string.settings_cat_account_desc),
    Appearance(Res.string.settings_cat_appearance, Res.string.st_nav_appearance, Res.string.settings_cat_appearance_desc),
    Folders(Res.string.settings_cat_folders, Res.string.st_nav_folders, Res.string.settings_cat_folders_desc),
    DeviceApp(Res.string.settings_cat_device_app, Res.string.st_nav_device_app, Res.string.settings_cat_device_app_desc),
    About(Res.string.settings_cat_about, Res.string.st_nav_about, Res.string.settings_cat_about_desc),
}
