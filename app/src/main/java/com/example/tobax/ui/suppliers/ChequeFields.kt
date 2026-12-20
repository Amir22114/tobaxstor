package com.example.tobax.ui.suppliers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tobax.domain.model.ChequeInput
import com.example.tobax.domain.model.DateDigitsTransformation
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.ui.components.ThousandsSeparatorTransformation

/** فیلدهای مشخصات چک؛ هم در ثبت خرید و هم در پرداخت بعدی به تأمین‌کننده استفاده می‌شود */
@Composable
fun ChequeFields(
    cheque: ChequeInput,
    onChange: (ChequeInput) -> Unit
) {
    val number = KeyboardOptions(keyboardType = KeyboardType.Number)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassTextField(
            value = cheque.amount,
            onValueChange = { onChange(cheque.copy(amount = FormatUtils.digitsOnly(it, 12))) },
            label = "مبلغ چک (تومان)",
            placeholder = "۰",
            keyboardOptions = number,
            visualTransformation = ThousandsSeparatorTransformation()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassTextField(
                value = cheque.number,
                onValueChange = { onChange(cheque.copy(number = FormatUtils.digitsOnly(it, 24))) },
                label = "شماره‌ی چک",
                keyboardOptions = number,
                modifier = Modifier.weight(1f)
            )
            GlassTextField(
                value = cheque.bank,
                onValueChange = { onChange(cheque.copy(bank = it)) },
                label = "بانک",
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassTextField(
                value = cheque.branch,
                onValueChange = { onChange(cheque.copy(branch = it)) },
                label = "شعبه",
                modifier = Modifier.weight(1f)
            )
            GlassTextField(
                value = cheque.account,
                onValueChange = { onChange(cheque.copy(account = it)) },
                label = "شماره‌ی حساب",
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassTextField(
                value = cheque.issueDate,
                onValueChange = { onChange(cheque.copy(issueDate = FormatUtils.digitsOnly(it, 8))) },
                label = "تاریخ صدور",
                placeholder = "۱۴۰۵/۰۱/۰۱",
                keyboardOptions = number,
                visualTransformation = DateDigitsTransformation(),
                modifier = Modifier.weight(1f)
            )
            GlassTextField(
                value = cheque.dueDate,
                onValueChange = { onChange(cheque.copy(dueDate = FormatUtils.digitsOnly(it, 8))) },
                label = "تاریخ سررسید",
                placeholder = "۱۴۰۵/۰۱/۰۱",
                keyboardOptions = number,
                visualTransformation = DateDigitsTransformation(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
