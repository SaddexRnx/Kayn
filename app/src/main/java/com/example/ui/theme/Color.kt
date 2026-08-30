package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Obsidian Civic - Base Surfaces (Calm, Premium Charcoal & Obsidian)
val RadarBackground = Color(0xFF090C10)
val RadarSurface = Color(0xFF0F141C)
val RadarSurfaceElevated = Color(0xFF161D27)
val RadarSurfaceCard = Color(0xFF1C2431)
val RadarSurfaceGlass = Color(0xF20F141C)
val RadarSurfaceBorder = Color(0xFF263244)
val RadarSurfaceBorderSubtle = Color(0xFF1A2330)

// Text Hierarchy (Crisp, High-Legibility Neutral)
val RadarTextPrimary = Color(0xFFF1F5F9)
val RadarTextSecondary = Color(0xFF94A3B8)
val RadarTextMuted = Color(0xFF64748B)

// Civic Accents (Restrained UI elements, not splashed everywhere)
val CivicAccentPrimary = Color(0xFFE2E8F0) // Clean white/silver for primary UI controls
val CivicAccentBlue = Color(0xFF38BDF8)    // Geospatial data blue
val CivicGreen = Color(0xFF10B981)         // Verified state
val CivicAmber = Color(0xFFF59E0B)         // Medium notice
val CivicRed = Color(0xFFEF4444)           // Critical notice

// Event Category Palette (Strong colors ONLY for event types on map & badges)
val EventFireColor = Color(0xFFFF4D30)       // 🔥 Orange/Red
val EventFloodColor = Color(0xFF2196F3)      // 🌊 Deep Blue
val EventWeatherColor = Color(0xFF60A5FA)    // 🌧️ Sky / Storm Blue
val EventRoadColor = Color(0xFFFB8C00)       // 🚧 Traffic Amber / Orange
val EventAccidentColor = Color(0xFFE53935)   // 🚗 Crimson Red
val EventWaterColor = Color(0xFF00ACC1)      // 💧 Cyan
val EventElectricityColor = Color(0xFF8E24AA)// ⚡ Violet
val EventFuelColor = Color(0xFFD81B60)       // ⛽ Magenta / Rose
val EventProductColor = Color(0xFF2E7D32)    // 🛒 Supply Green
val EventPriceColor = Color(0xFFFFB300)      // 💰 Gold Amber
val EventInfrastructureColor = Color(0xFF78909C) // 🏚️ Slate Steel
val EventOtherColor = Color(0xFF64748B)      // ⚠️ Neutral Charcoal

// Backward-compatibility aliases for existing references
val RadarGreen = CivicGreen
val RadarEmeraldPulse = Color(0xFF34D399)
val RadarOrangeAlert = EventFireColor
val RadarAmber = CivicAmber
val RadarCyan = EventWaterColor
val RadarBlue = EventFloodColor
val RadarRedCritical = CivicRed

// Map Styling (Geospatial, Cartographic, Clean)
val MapWaterDark = Color(0xFF06090D)
val MapWaterGradient = Color(0xFF0A0F17)
val MapAlgeriaLand = Color(0xFF111720)
val MapAlgeriaLandHighlight = Color(0xFF151D28)
val MapBorderStroke = Color(0xFF263345)
val MapCoastlineStroke = Color(0xFF38BDF8)
val MapRoadPrimary = Color(0xFF334155)
val MapRoadSecondary = Color(0xFF1E293B)
val MapMountainRidge = Color(0xFF1E293B)
val MapCityDot = Color(0xFF94A3B8)
val MapGraticuleLine = Color(0xFF161F2C)
