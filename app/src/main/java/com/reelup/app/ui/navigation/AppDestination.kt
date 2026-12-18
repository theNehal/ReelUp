package com.reelup.app.ui.navigation

/** The five destinations shown in ReelUp's bottom navigation bar. */
enum class AppDestination(
    val label: String,
    val symbol: String,
    val isCreateButton: Boolean = false
) {
    HOME(label = "Home", symbol = "⌂"),
    SEARCH(label = "Search", symbol = "⌕"),
    CREATE(label = "Create", symbol = "+", isCreateButton = true),
    ACTIVITY(label = "Activity", symbol = "♡"),
    PROFILE(label = "Profile", symbol = "●")
}
