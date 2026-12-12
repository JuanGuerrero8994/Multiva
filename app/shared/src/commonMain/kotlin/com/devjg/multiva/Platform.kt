package com.devjg.multiva

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
