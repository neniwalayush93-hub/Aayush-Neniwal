package com.example.ui.navigation

object StoreRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val FAVORITES = "favorites"
    const val DEVELOPER_PORTAL = "developer_portal"
    const val SUBMIT_APP = "submit_app"
    const val EDIT_APP = "edit_app/{appId}"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
    const val APP_DETAIL = "app_detail/{appId}"
    const val DEVELOPER_PROFILE = "developer_profile/{developerId}"
    const val ABOUT = "about"
    const val SAFETY_GUIDE = "safety_guide"
    const val LEGAL = "legal"
    const val CONTACT = "contact"

    fun appDetail(appId: String) = "app_detail/$appId"
    fun editApp(appId: String) = "edit_app/$appId"
    fun developerProfile(developerId: String) = "developer_profile/$developerId"
    fun exploreCategory(categorySlug: String) = "explore?category=$categorySlug"
}
