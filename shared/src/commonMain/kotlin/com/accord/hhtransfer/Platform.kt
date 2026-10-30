package com.accord.hhtransfer

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform