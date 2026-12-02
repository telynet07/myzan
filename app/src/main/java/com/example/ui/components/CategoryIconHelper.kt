package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIconHelper {
    fun getIcon(iconName: String?): ImageVector {
        return when (iconName?.lowercase()?.trim()) {
            "shopping_cart", "cart", "courses", "supermarché", "marjane" -> Icons.Default.ShoppingCart
            "restaurant", "food", "café", "resto", "snack" -> Icons.Default.Restaurant
            "fastfood" -> Icons.Default.Fastfood
            "directions_car", "car", "voiture", "transport", "uber", "careem", "taxi" -> Icons.Default.DirectionsCar
            "directions_transit", "train", "metro", "bus" -> Icons.Default.DirectionsTransit
            "local_gas_station", "gas", "essence", "carburant" -> Icons.Default.LocalGasStation
            "home", "loyer", "logement", "appartement" -> Icons.Default.Home
            "bolt", "electricite", "factures", "eau", "lydec", "redal", "amendis" -> Icons.Default.Bolt
            "wifi", "internet", "fibre", "iam", "orange", "inwi" -> Icons.Default.Wifi
            "local_pharmacy", "pharmacie", "santé", "docteur", "médicament" -> Icons.Default.LocalPharmacy
            "local_hospital" -> Icons.Default.LocalHospital
            "sports_esports", "loisirs", "gaming", "jeux" -> Icons.Default.SportsEsports
            "fitness_center", "sport", "gym", "salle" -> Icons.Default.FitnessCenter
            "checkroom", "shopping", "vêtements", "zara" -> Icons.Default.Checkroom
            "subscriptions", "streaming", "netflix", "spotify", "abonnement" -> Icons.Default.Subscriptions
            "school", "etudes", "ecole", "formation" -> Icons.Default.School
            "flight", "voyage", "vacances", "billet" -> Icons.Default.Flight
            "payments", "salaire", "virement", "revenu" -> Icons.Default.Payments
            "laptop_mac", "tech", "ordi", "informatique" -> Icons.Default.LaptopMac
            "storefront", "commerce", "boutique" -> Icons.Default.Storefront
            "trending_up", "investissement", "bourse" -> Icons.Default.TrendingUp
            "credit_card", "carte" -> Icons.Default.CreditCard
            "account_balance", "banque", "cih", "attijari", "bp" -> Icons.Default.AccountBalance
            "wallet", "especes", "cash" -> Icons.Default.Wallet
            "swap_horiz", "transfert", "transfer" -> Icons.Default.SwapHoriz
            "receipt_long" -> Icons.Default.ReceiptLong
            else -> Icons.Default.Category
        }
    }

    fun parseColor(hex: String?, fallback: Color = Color(0xFF0F6E44)): Color {
        if (hex.isNullOrBlank()) return fallback
        return try {
            val cleanHex = hex.trim().removePrefix("#")
            val colorLong = if (cleanHex.length == 6) {
                "FF$cleanHex".toLong(16)
            } else {
                cleanHex.toLong(16)
            }
            Color(colorLong)
        } catch (_: Exception) {
            fallback
        }
    }
}
