package com.mohityadav.mohitmusic

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIdentityTest {

    @Test
    fun verifyExpectedPackageNamespace() {
        assertEquals("com.mohityadav.mohitmusic", AppIdentityTest::class.java.`package`?.name)
    }
}
