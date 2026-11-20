package com.theriders.ui.pages.rides.model

import androidx.annotation.StringRes

/** Header greeting: "Good evening, Alex" + avatar (photo when set, else initials). */
data class GreetingUiModel(
    @param:StringRes val greetingResId: Int,
    val name: String,
    val initials: String,
    val avatarUrl: String? = null,
)
