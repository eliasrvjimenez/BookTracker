package com.eliasrvjimenez.booktracker.ui.navigation

sealed class Screen(val route: String) {
    object Library : Screen("library")
    object Search : Screen("search")
    object BookDetail : Screen("detail/{bookId}") {
        fun createRoute(bookId: String) = "detail/$bookId"
    }
}
