package uz.muzaffariy.btstask

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
