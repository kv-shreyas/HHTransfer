package com.accord.hhtransfer.presentation.smartnav

/**
 * What checking a device before a clone found: how many of its files the clone would replace, for the
 * ticked [folders] it was checked with. A different selection makes it out of date.
 */
data class CloneCheck(val replacing: Int, val folders: Set<String>)
