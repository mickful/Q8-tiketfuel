package com.tollot.tiketfuel.data.ocr

import android.graphics.Bitmap
import com.tollot.tiketfuel.domain.ocr.CropBand
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BitmapCropperTest {

    private val source = Bitmap.createBitmap(1000, 500, Bitmap.Config.ARGB_8888)

    @Test
    fun `small text is enlarged to about 64 px`() {
        // Band of 80 px: text of 32 px, doubled.
        val crop = BitmapCropper.crop(source, CropBand(500f, 250f, 600f, 80f, 3f))
        assertEquals(1200, crop.width)
        assertEquals(160, crop.height)
    }

    @Test
    fun `large text is not reduced`() {
        val crop = BitmapCropper.crop(source, CropBand(500f, 250f, 900f, 200f, 0f))
        assertEquals(900, crop.width)
        assertEquals(200, crop.height)
    }
}
