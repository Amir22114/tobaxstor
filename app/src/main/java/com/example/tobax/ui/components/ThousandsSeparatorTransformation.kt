package com.example.tobax.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** هنگام تایپ، 1234567 را به شکل 1,234,567 نشان می‌دهد؛ مقدار ذخیره‌شده بدون ویرگول می‌ماند. */
class ThousandsSeparatorTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val length = original.length
        val commaPositions = (1 until length).filter { (length - it) % 3 == 0 }

        val formatted = buildString {
            original.forEachIndexed { index, ch ->
                if (index in commaPositions) append(',')
                append(ch)
            }
        }

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + commaPositions.count { it <= offset }

            override fun transformedToOriginal(offset: Int): Int =
                offset - formatted.take(offset).count { it == ',' }
        }

        return TransformedText(AnnotatedString(formatted), mapping)
    }
}