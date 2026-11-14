package com.theriders.ui.pages.home.model

import androidx.annotation.StringRes

/** Header greeting: "Good evening, Alex" + avatar initials. */
data class GreetingUiModel(
    @param:StringRes val greetingResId: Int,
    val name: String,
    val initials: String,
)
