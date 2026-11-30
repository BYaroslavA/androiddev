package com.example.myapplication

import java.io.Serializable

data class WishItem(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val description: String,
    val price: Double,
    val holiday: String,
    val iconResId: Int,
    var isFulfilled: Boolean = false,
) : Serializable
