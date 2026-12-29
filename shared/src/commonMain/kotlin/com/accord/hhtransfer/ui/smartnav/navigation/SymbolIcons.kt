package com.accord.hhtransfer.ui.smartnav.navigation

import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.symbol_building1
import com.accord.hhtransfer.resources.symbol_building2
import com.accord.hhtransfer.resources.symbol_building3
import com.accord.hhtransfer.resources.symbol_building4
import com.accord.hhtransfer.resources.symbol_building5
import com.accord.hhtransfer.resources.symbol_civic_1
import com.accord.hhtransfer.resources.symbol_education_1
import com.accord.hhtransfer.resources.symbol_education_2
import com.accord.hhtransfer.resources.symbol_education_3
import com.accord.hhtransfer.resources.symbol_education_4
import com.accord.hhtransfer.resources.symbol_education_6
import com.accord.hhtransfer.resources.symbol_emergency_2
import com.accord.hhtransfer.resources.symbol_emergency_3
import com.accord.hhtransfer.resources.symbol_hospital_1
import com.accord.hhtransfer.resources.symbol_ic_ambulance
import com.accord.hhtransfer.resources.symbol_ic_atm
import com.accord.hhtransfer.resources.symbol_ic_bank
import com.accord.hhtransfer.resources.symbol_ic_basketball
import com.accord.hhtransfer.resources.symbol_ic_bowling
import com.accord.hhtransfer.resources.symbol_ic_building_5
import com.accord.hhtransfer.resources.symbol_ic_burger
import com.accord.hhtransfer.resources.symbol_ic_electric_tower
import com.accord.hhtransfer.resources.symbol_ic_food_stall
import com.accord.hhtransfer.resources.symbol_ic_home_icon
import com.accord.hhtransfer.resources.symbol_ic_hospital
import com.accord.hhtransfer.resources.symbol_ic_hydrant
import com.accord.hhtransfer.resources.symbol_ic_ice_cream
import com.accord.hhtransfer.resources.symbol_ic_icon_temple_1
import com.accord.hhtransfer.resources.symbol_ic_library
import com.accord.hhtransfer.resources.symbol_ic_petrol_bunk
import com.accord.hhtransfer.resources.symbol_ic_phone_booth
import com.accord.hhtransfer.resources.symbol_ic_pin
import com.accord.hhtransfer.resources.symbol_ic_restaurant
import com.accord.hhtransfer.resources.symbol_ic_stadium
import com.accord.hhtransfer.resources.symbol_ic_subway
import com.accord.hhtransfer.resources.symbol_ic_supermarket
import com.accord.hhtransfer.resources.symbol_ic_swimming_pool
import com.accord.hhtransfer.resources.symbol_ic_table_tennis
import com.accord.hhtransfer.resources.symbol_ic_vending_machine
import com.accord.hhtransfer.resources.symbol_mob_emergency_4
import com.accord.hhtransfer.resources.symbol_sports_2
import com.accord.hhtransfer.resources.symbol_worship_5
import com.accord.hhtransfer.resources.symbol_worship_main
import org.jetbrains.compose.resources.DrawableResource

/**
 * SmartNav's own icon for each waypoint symbol (SubCategory.kt), copied from its drawables into
 * composeResources/drawable as symbol_*.xml, so the desktop shows what the device shows.
 */
internal fun symbolIcon(subCategory: String?): DrawableResource? = when (subCategory) {
    "Building00" -> Res.drawable.symbol_ic_home_icon
    "Building01" -> Res.drawable.symbol_building1
    "Building02" -> Res.drawable.symbol_building2
    "Building03" -> Res.drawable.symbol_building3
    "Building04" -> Res.drawable.symbol_building4
    "Building05" -> Res.drawable.symbol_building5
    "Civic00" -> Res.drawable.symbol_ic_bank
    "Civic01" -> Res.drawable.symbol_ic_petrol_bunk
    "Civic02" -> Res.drawable.symbol_ic_subway
    "Civic03" -> Res.drawable.symbol_civic_1
    "Civic04" -> Res.drawable.symbol_ic_building_5
    "Education00" -> Res.drawable.symbol_education_1
    "Education01" -> Res.drawable.symbol_education_2
    "Education02" -> Res.drawable.symbol_education_3
    "Education03" -> Res.drawable.symbol_education_4
    "Education04" -> Res.drawable.symbol_ic_library
    "Education05" -> Res.drawable.symbol_education_6
    "Emergency00" -> Res.drawable.symbol_hospital_1
    "Emergency01" -> Res.drawable.symbol_emergency_2
    "Emergency02" -> Res.drawable.symbol_emergency_3
    "Emergency03" -> Res.drawable.symbol_ic_hospital
    "Emergency04" -> Res.drawable.symbol_ic_ambulance
    "Emergency05" -> Res.drawable.symbol_mob_emergency_4
    "Food00" -> Res.drawable.symbol_ic_food_stall
    "Food01" -> Res.drawable.symbol_ic_supermarket
    "Food02" -> Res.drawable.symbol_ic_restaurant
    "Food03" -> Res.drawable.symbol_ic_burger
    "Food04" -> Res.drawable.symbol_ic_ice_cream
    "Sports00" -> Res.drawable.symbol_ic_stadium
    "Sports01" -> Res.drawable.symbol_sports_2
    "Sports02" -> Res.drawable.symbol_ic_table_tennis
    "Sports03" -> Res.drawable.symbol_ic_bowling
    "Sports04" -> Res.drawable.symbol_ic_swimming_pool
    "Sports05" -> Res.drawable.symbol_ic_basketball
    "Others00" -> Res.drawable.symbol_ic_pin
    "Others01" -> Res.drawable.symbol_ic_hydrant
    "Others02" -> Res.drawable.symbol_ic_phone_booth
    "Others03" -> Res.drawable.symbol_ic_electric_tower
    "Others04" -> Res.drawable.symbol_ic_vending_machine
    "Others05" -> Res.drawable.symbol_ic_atm
    "Worship00" -> Res.drawable.symbol_worship_main
    "Worship01" -> Res.drawable.symbol_ic_icon_temple_1
    "Worship02" -> Res.drawable.symbol_worship_5
    else -> null
}

/** The waypoint's own symbol, or its category's first one when the symbol is unknown. */
internal fun symbolIconOrCategory(subCategory: String?, category: WaypointCategory): DrawableResource =
    symbolIcon(subCategory) ?: symbolIcon(category.subCategories.first())!!
