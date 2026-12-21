package com.example.tiketfuel.domain.ocr

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Runs the parsers on the synthetic samples in `src/test/resources/ocr-samples` (invented
 * data only) and compares them with `expected.json`. Failure messages name the sample and
 * the field; a PIN is reported only as match/mismatch, never printed.
 */
@RunWith(Parameterized::class)
class OcrSamplesTest(private val id: String) {

    companion object {
        private const val DIR = "ocr-samples"

        private fun resource(name: String): String {
            val stream = requireNotNull(OcrSamplesTest::class.java.classLoader?.getResourceAsStream("$DIR/$name")) {
                "missing resource $DIR/$name"
            }
            return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }.replace("\r\n", "\n").replace('\r', '\n')
        }

        private val expected: JSONObject by lazy { JSONObject(resource("expected.json")) }

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun samples(): List<String> = expected.keys().asSequence().filterNot { it.startsWith("_") }.sorted().toList()
    }

    private fun JSONObject.optCents(key: String): Long? = if (isNull(key)) null else getLong(key)
    private fun JSONObject.optText(key: String): String? = if (isNull(key)) null else getString(key)

    @Test
    fun matchesExpected() {
        val spec = expected.getJSONObject(id)
        val text = resource("$id.txt")
        when (spec.getString("kind")) {
            "voucher" -> checkVouchers(spec, text)
            "receipt" -> checkReceipt(spec, text)
            else -> error("$id: unknown kind")
        }
    }

    private fun checkVouchers(spec: JSONObject, text: String) {
        val actual = VoucherTextParser.parse(text)
        val wanted = spec.getJSONArray("vouchers")
        assertEquals("$id: number of vouchers", wanted.length(), actual.size)
        for (i in 0 until wanted.length()) {
            val w = wanted.getJSONObject(i)
            val a = actual[i]
            val where = "$id: voucher #${i + 1}"
            assertTrue("$where pin: mismatch", a.pin?.digits == w.getString("pin"))
            assertEquals("$where valueCents", w.optCents("valueCents"), a.valueCents)
            assertEquals("$where expiresOn", w.optText("expiresOn"), a.expiresOn?.toString())
            assertEquals("$where serial", w.optText("serial"), a.serialNumber)
            assertEquals("$where purchasedOn", w.optText("purchasedOn"), a.purchasedOn?.toString())
        }
    }

    private fun checkReceipt(spec: JSONObject, text: String) {
        val reading = ReceiptTextParser.parse(text)
        assertEquals("$id: remainingCents", spec.optCents("remainingCents"), reading.remainingCents)
        assertEquals("$id: dispensedCents", spec.optCents("dispensedCents"), reading.dispensedCents)
        val proposal = proposeRemaining(spec.getLong("currentCents"), reading)
        val outcome = spec.getString("outcome")
        assertEquals("$id: outcome", outcome, proposal::class.simpleName)
        when (proposal) {
            is RemainingProposal.Read -> assertEquals("$id: proposed cents", spec.getLong("remainingCents"), proposal.cents)
            is RemainingProposal.Computed ->
                assertEquals("$id: computed cents", spec.getLong("computedRemainingCents"), proposal.cents)
            is RemainingProposal.Inconsistent -> assertEquals("$id: read cents", spec.getLong("remainingCents"), proposal.readCents)
            RemainingProposal.Unavailable -> Unit
        }
    }
}
