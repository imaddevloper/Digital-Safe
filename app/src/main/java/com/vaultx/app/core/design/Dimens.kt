package com.vaultx.app.core.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** 4dp-based spacing scale for consistent layout rhythm. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

/** Consistent corner radii across Digital Safe components. */
object Radii {
    val xs = RoundedCornerShape(8.dp)
    val s = RoundedCornerShape(12.dp)
    val m = RoundedCornerShape(16.dp)
    val l = RoundedCornerShape(20.dp)
    val xl = RoundedCornerShape(24.dp)
    val full = RoundedCornerShape(50)
}

object Dimens {
    val ButtonHeight = 52.dp
    val MinTouchTarget = 48.dp
    val IconWellSize = 44.dp
    val MaxContentWidth = 580.dp
}

internal val VaultXShapes = Shapes(
    extraSmall = Radii.xs,
    small = Radii.s,
    medium = Radii.m,
    large = Radii.l,
    extraLarge = Radii.xl,
)
