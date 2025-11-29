package com.b2c.b2cmobilenew.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

/**
 * 바코드 번호 → 이미지 변환 유틸리티
 */
object BarcodeGenerator {

    /**
     * 바코드 번호로 Bitmap 이미지 생성
     *
     * @param barcodeNumber 바코드 번호 (숫자/문자)
     * @param width 이미지 너비 (px)
     * @param height 이미지 높이 (px)
     * @param format 바코드 형식 (기본: EAN_13)
     * @return 바코드 Bitmap 이미지
     */
    fun generateBarcode(
        barcodeNumber: String,
        width: Int = 600,
        height: Int = 300,
        format: BarcodeFormat = BarcodeFormat.CODE_128
    ): Bitmap? {
        return try {
            // ZXing으로 BitMatrix 생성
            val bitMatrix: BitMatrix = MultiFormatWriter().encode(
                barcodeNumber,
                format,
                width,
                height
            )

            // BitMatrix → Bitmap 변환
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(
                        x,
                        y,
                        if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                    )
                }
            }

            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 지원하는 바코드 형식 목록
     */
    fun getSupportedFormats(): List<Pair<String, BarcodeFormat>> {
        return listOf(
            "CODE 128" to BarcodeFormat.CODE_128,
            "QR Code" to BarcodeFormat.QR_CODE,
            "EAN 13" to BarcodeFormat.EAN_13,
            "EAN 8" to BarcodeFormat.EAN_8,
            "UPC A" to BarcodeFormat.UPC_A
        )
    }
}
