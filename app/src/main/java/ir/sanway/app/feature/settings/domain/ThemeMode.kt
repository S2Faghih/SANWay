package ir.sanway.app.feature.settings.domain

enum class ThemeMode {
    System,
    Light,
    Dark;

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: System
    }
}
