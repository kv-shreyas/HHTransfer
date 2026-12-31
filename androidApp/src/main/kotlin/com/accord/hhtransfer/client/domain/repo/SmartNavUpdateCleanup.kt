package com.accord.hhtransfer.client.domain.repo

/**
 * Deletes SmartNav's update APKs once SmartNav is at their version: the one its own updater installs
 * from its updateApp folder (and never deletes), and any left in this app's update inbox.
 */
interface SmartNavUpdateCleanup {
    /** Clears what is already installed now, then again each time SmartNav is updated while this app runs. */
    fun start()
}
