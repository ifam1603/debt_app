package org.example.debt_app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
