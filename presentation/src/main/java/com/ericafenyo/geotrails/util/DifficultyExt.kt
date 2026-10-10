package com.ericafenyo.geotrails.util

import android.content.Context
import com.ericafenyo.geotrails.presentation.R
import com.ericafenyo.geotrails.model.Difficulty
import com.ericafenyo.geotrails.model.Difficulty.CHALLENGING
import com.ericafenyo.geotrails.model.Difficulty.DIFFICULT
import com.ericafenyo.geotrails.model.Difficulty.EASY
import com.ericafenyo.geotrails.model.Difficulty.EXTREME
import com.ericafenyo.geotrails.model.Difficulty.MODERATE

fun Difficulty.label(context: Context): String {
  return when (this) {
    EASY -> context.getString(R.string.label_easy)
    MODERATE -> context.getString(R.string.label_moderate)
    CHALLENGING -> context.getString(R.string.label_challenging)
    DIFFICULT -> context.getString(R.string.label_difficult)
    EXTREME -> context.getString(R.string.label_extreme)
  }
}
