package com.widthus.app.model

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.input.TextFieldValue

val LocalUserInfo = compositionLocalOf { UserInfo(nickname = TextFieldValue("")) }
val LocalPartnerInfo = compositionLocalOf { UserInfo(nickname = TextFieldValue("")) }
