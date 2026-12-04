package com.jksalcedo.passvault.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ImportResult(
    val title: String,
    val isSuccess: Boolean,
    val errorMessage: String? = null
) : Parcelable
