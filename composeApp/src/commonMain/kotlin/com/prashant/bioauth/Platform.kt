package com.prashant.bioauth

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform