package com.example.map.data.local

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.map.domain.model.auth.AuthTokens
import com.example.map.domain.repository.TokenStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TokenManager
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : TokenStorage {
        private val sharedPreferences by lazy {
            val appContext = context.applicationContext

            EncryptedSharedPreferences.create(
                appContext,
                PREFERENCES_NAME,
                MasterKey
                    .Builder(appContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build(),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }

        override fun saveTokens(tokens: AuthTokens) {
            sharedPreferences.edit {
                putString(ACCESS_TOKEN_KEY, tokens.accessToken)
                    .putString(REFRESH_TOKEN_KEY, tokens.refreshToken)
            }
        }

        override fun getAccessToken(): String? = sharedPreferences.getString(ACCESS_TOKEN_KEY, null)

        override fun getRefreshToken(): String? = sharedPreferences.getString(REFRESH_TOKEN_KEY, null)

        override fun clearTokens() {
            sharedPreferences
                .edit()
                .remove(ACCESS_TOKEN_KEY)
                .remove(REFRESH_TOKEN_KEY)
                .apply()
        }

        private companion object {
            const val PREFERENCES_NAME = "secure_prefs"
            const val ACCESS_TOKEN_KEY = "ACCESS_TOKEN"
            const val REFRESH_TOKEN_KEY = "REFRESH_TOKEN"
        }
    }
