package com.ericafenyo.geotrails.domain.model

enum class Theme(val storageKey: String) {
  LIGHT("light"),
  DARK("dark"),
  SYSTEM("system"),
}

fun themeFromStorageKey(storageKey: String): Theme? {
  return Theme.values().firstOrNull { it.storageKey == storageKey }
}
