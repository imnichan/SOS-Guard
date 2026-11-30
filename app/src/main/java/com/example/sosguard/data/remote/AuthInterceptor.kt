package com.example.sosguard.data.remote

import com.example.sosguard.data.local.datastore.TokenManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        val token = runBlocking {
            tokenManager.tokenFlow.firstOrNull()
        }

        val requestBuilder = originalRequest.newBuilder()
        if (!token.isNullOrBlank() && !path.contains("/login") && !path.contains("/register")) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }

        val response = chain.proceed(requestBuilder.build())

        // 401 Unauthorized should only clear session on authenticated routes (e.g. alerts, contact, devices), not login/register
        if (response.code == 401 && !path.contains("/login") && !path.contains("/register")) {
            runBlocking {
                tokenManager.clearSession()
            }
        }

        return response
    }
}
