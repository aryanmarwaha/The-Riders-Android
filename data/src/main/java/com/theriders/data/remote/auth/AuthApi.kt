package com.theriders.data.remote.auth

import retrofit2.http.Body
import retrofit2.http.POST

/** Backend: `/api/v1/auth` (see NightRiderBackend/docs/API.md §2). */
interface AuthApi {

    @POST("api/v1/auth/identify")
    suspend fun identify(@Body body: IdentifyRequestDto): IdentifyResponseDto

    @POST("api/v1/auth/otp/request")
    suspend fun requestOtp(@Body body: Step1TokenRequestDto): OtpDispatchResponseDto

    @POST("api/v1/auth/otp/resend")
    suspend fun resendOtp(@Body body: Step1TokenRequestDto): OtpDispatchResponseDto

    @POST("api/v1/auth/otp/verify")
    suspend fun verifyOtp(@Body body: VerifyOtpRequestDto): AuthResponseDto

    @POST("api/v1/auth/verify/password")
    suspend fun verifyPassword(@Body body: VerifyPasswordRequestDto): AuthResponseDto

    @POST("api/v1/auth/google")
    suspend fun signInWithGoogle(@Body body: GoogleSignInRequestDto): AuthResponseDto
}
