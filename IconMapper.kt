package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIconForKey(key: String): ImageVector = when (key) {
    "person" -> Icons.Rounded.Person
    "apartment" -> Icons.Rounded.Apartment
    "school" -> Icons.Rounded.School
    "local_hospital" -> Icons.Rounded.LocalHospital
    "inventory_2" -> Icons.Rounded.Inventory2
    "directions_car" -> Icons.Rounded.DirectionsCar
    "smartphone" -> Icons.Rounded.Smartphone
    "sports_esports" -> Icons.Rounded.SportsEsports
    "account_balance" -> Icons.Rounded.AccountBalance
    "pets" -> Icons.Rounded.Pets
    "storefront" -> Icons.Rounded.Storefront
    "sports_soccer" -> Icons.Rounded.SportsSoccer
    "palette" -> Icons.Rounded.Palette
    "science" -> Icons.Rounded.Science
    "memory" -> Icons.Rounded.Memory
    else -> Icons.Rounded.Public
}
