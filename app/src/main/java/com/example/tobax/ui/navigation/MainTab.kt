package com.example.tobax.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController

enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    Home(Routes.HOME, "خانه", Icons.Outlined.Home),
    Products(Routes.PRODUCTS, "کالاها", Icons.Outlined.Inventory2),
    Sales(Routes.SALES, "فروش", Icons.Outlined.ShoppingCart),
    Customers(Routes.CUSTOMERS, "مشتریان", Icons.Outlined.People),
    More(Routes.MORE, "بیشتر", Icons.Outlined.Menu)
}

/** رفتن به یک تب؛ خانه ریشه‌ی پشته می‌ماند و وضعیت هر تب حفظ می‌شود. */
fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}