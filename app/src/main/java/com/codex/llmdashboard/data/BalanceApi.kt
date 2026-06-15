package com.codex.llmdashboard.data

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.HeaderMap
import retrofit2.http.POST
import retrofit2.http.Url

interface BalanceApi {
    @GET
    suspend fun get(
        @Url url: String,
        @Header("Authorization") authorization: String?,
        @Header("Accept") accept: String = "application/json",
    ): Response<ResponseBody>

    @POST
    suspend fun post(
        @Url url: String,
        @Header("Authorization") authorization: String?,
        @Header("Accept") accept: String = "application/json",
        @Header("Content-Type") contentType: String = "application/json",
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @GET
    suspend fun getWithHeaders(
        @Url url: String,
        @HeaderMap headers: Map<String, String>,
    ): Response<ResponseBody>

    @POST
    suspend fun postWithHeaders(
        @Url url: String,
        @HeaderMap headers: Map<String, String>,
        @Body body: RequestBody,
    ): Response<ResponseBody>
}
