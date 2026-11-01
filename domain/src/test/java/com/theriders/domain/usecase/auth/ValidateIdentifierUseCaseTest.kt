package com.theriders.domain.usecase.auth

import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.auth.AuthError
import com.theriders.domain.model.auth.IdentifierType
import com.theriders.domain.model.auth.LoginIdentifier
import org.junit.Assert.assertEquals
import org.junit.Test

class ValidateIdentifierUseCaseTest {

    private val validate = ValidateIdentifierUseCase()

    @Test
    fun `email is trimmed and lower-cased`() {
        assertEquals(
            DomainResult.Success(LoginIdentifier(IdentifierType.EMAIL, "rider+night@example.com")),
            validate(IdentifierType.EMAIL, "  Rider+Night@Example.com ", "+91"),
        )
    }

    @Test
    fun `invalid email fails`() {
        assertEquals(
            DomainResult.Failure(AuthError.InvalidEmail),
            validate(IdentifierType.EMAIL, "rider@", "+91")
        )
    }

    @Test
    fun `blank input fails`() {
        assertEquals(
            DomainResult.Failure(AuthError.EmptyIdentifier),
            validate(IdentifierType.PHONE, "  ", "+91")
        )
    }

    @Test
    fun `indian number is normalised to E164`() {
        assertEquals(
            DomainResult.Success(LoginIdentifier(IdentifierType.PHONE, "+919876543210")),
            validate(IdentifierType.PHONE, "098765 43210", "+91"),
        )
    }

    @Test
    fun `short indian number fails`() {
        assertEquals(
            DomainResult.Failure(AuthError.InvalidPhone),
            validate(IdentifierType.PHONE, "98765", "+91")
        )
    }
}
