package ir.sanway.app.feature.settings.domain

enum class AppLanguage(val tag: String) {
    English("en"),
    Persian("fa");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: English
    }
}
