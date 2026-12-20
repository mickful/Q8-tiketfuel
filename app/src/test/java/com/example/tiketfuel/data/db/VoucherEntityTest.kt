package com.example.tiketfuel.data.db

import com.example.tiketfuel.testing.TestVouchers
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoucherEntityTest {

    @Test
    fun `toString masks the PIN`() {
        val text = TestVouchers.voucher(code = TestVouchers.PIN_A).toString()
        assertFalse(text.contains(TestVouchers.PIN_A))
        assertFalse(text.contains(TestVouchers.PIN_A.take(8)))
        assertTrue(text.contains("•••• •••• 3333"))
    }
}
