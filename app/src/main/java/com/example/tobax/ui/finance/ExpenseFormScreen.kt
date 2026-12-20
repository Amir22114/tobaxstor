package com.example.tobax.ui.finance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.repository.FinanceCategory
import com.example.tobax.domain.repository.FinanceEntry
import com.example.tobax.domain.repository.FinanceRepository
import com.example.tobax.domain.repository.FinanceType
import com.example.tobax.domain.repository.PayMethod
import com.example.tobax.ui.navigation.Routes
import com.example.tobax.util.Jalali
import com.example.tobax.util.en
import com.example.tobax.util.fa
import com.example.tobax.util.money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExpenseFormState(
    val isEdit: Boolean = false,
    val type: FinanceType = FinanceType.EXPENSE,
    val categoryId: Long? = null,
    val amountText: String = "",
    val dateText: String = "",
    val note: String = "",
    val method: PayMethod = PayMethod.CASH,
    val error: String? = null,
    val done: Boolean = false
)

@HiltViewModel
class ExpenseFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: FinanceRepository
) : ViewModel() {

    private val entryId: Long = savedStateHandle[Routes.ARG_ENTRY_ID] ?: 0L

    private val _state = MutableStateFlow(
        ExpenseFormState(isEdit = entryId != 0L, dateText = Jalali.format(Jalali.today()))
    )
    val state: StateFlow<ExpenseFormState> = _state.asStateFlow()

    val categories: StateFlow<List<FinanceCategory>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (entryId != 0L) {
            viewModelScope.launch {
                repo.getEntry(entryId)?.let { e ->
                    _state.update {
                        it.copy(
                            type = e.type,
                            categoryId = e.categoryId,
                            amountText = e.amount.toString(),
                            dateText = Jalali.format(Jalali.fromMillis(e.dateMillis)),
                            note = e.note,
                            method = e.method
                        )
                    }
                }
            }
        }
    }

    fun setType(t: FinanceType) = _state.update { it.copy(type = t, categoryId = null, error = null) }
    fun setCategory(id: Long) = _state.update { it.copy(categoryId = id, error = null) }
    fun setAmount(text: String) =
        _state.update { it.copy(amountText = text.en().filter { c -> c in '0'..'9' }.take(12), error = null) }
    fun setDate(text: String) = _state.update { it.copy(dateText = text.en(), error = null) }
    fun setNote(text: String) = _state.update { it.copy(note = text) }
    fun setMethod(m: PayMethod) = _state.update { it.copy(method = m) }
    fun setToday() = _state.update { it.copy(dateText = Jalali.format(Jalali.today()), error = null) }

    fun save() {
        val s = _state.value
        val catId = s.categoryId ?: categories.value.firstOrNull { it.type == s.type }?.id
        val amount = s.amountText.toLongOrNull()
        val date = Jalali.parse(s.dateText)
        val error = when {
            catId == null -> "دسته‌بندی را انتخاب کنید"
            amount == null || amount <= 0 -> "مبلغ را وارد کنید"
            date == null -> "تاریخ نامعتبر است (مثال: ۱۴۰۵/۰۹/۲۳)"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            repo.saveEntry(
                FinanceEntry(
                    id = entryId,
                    categoryId = catId!!,
                    type = s.type,
                    amount = amount!!,
                    dateMillis = Jalali.noonOf(date!!),
                    note = s.note.trim(),
                    method = s.method
                )
            ).onSuccess { _state.update { it.copy(done = true) } }
                .onFailure { e -> _state.update { it.copy(error = e.message ?: "خطا در ذخیره") } }
        }
    }

    fun delete() {
        if (entryId == 0L) return
        viewModelScope.launch {
            repo.deleteEntry(entryId)
            _state.update { it.copy(done = true) }
        }
    }
}

@Composable
fun ExpenseFormScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    vm: ExpenseFormViewModel = hiltViewModel()
) {
    val s by vm.state.collectAsState()
    val cats by vm.categories.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(s.done) { if (s.done) onDone() }

    val typeCats = cats.filter { it.type == s.type }
    val selectedId = s.categoryId ?: typeCats.firstOrNull()?.id

    FinanceFrame(
        title = if (s.isEdit) "ویرایش ثبت" else "ثبت جدید",
        onBack = onBack
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Segmented(
                options = listOf("هزینه", "درآمد"),
                selectedIndex = if (s.type == FinanceType.EXPENSE) 0 else 1,
                onSelect = {
                    vm.setType(if (it == 0) FinanceType.EXPENSE else FinanceType.INCOME)
                }
            )

            // Amount
            Panel(Modifier.fillMaxWidthCompat()) {
                Field("مبلغ (تومان)", s.amountText.fa(), number = true) { vm.setAmount(it) }
                s.amountText.toLongOrNull()?.takeIf { it > 0 }?.let {
                    Text(
                        it.money(),
                        color = if (s.type == FinanceType.EXPENSE) FC.Red else FC.Green,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            // Category
            Panel(Modifier.fillMaxWidthCompat()) {
                Text("دسته‌بندی", color = FC.Muted, fontSize = 13.sp)
                Row(
                    Modifier
                        .padding(top = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    typeCats.forEach { c -> Chip(c.name, c.id == selectedId) { vm.setCategory(c.id) } }
                }
            }

            // Date + note
            Panel(Modifier.fillMaxWidthCompat()) {
                Field(
                    "تاریخ (شمسی)", s.dateText.fa(),
                    trailing = { TextButton(onClick = { vm.setToday() }) { Text("امروز", color = FC.Teal) } }
                ) { vm.setDate(it) }
                Column(Modifier.padding(top = 12.dp)) {
                    Field("توضیحات (اختیاری)", s.note, singleLine = false) { vm.setNote(it) }
                }
            }

            // Payment method
            Panel(Modifier.fillMaxWidthCompat()) {
                Text("روش پرداخت", color = FC.Muted, fontSize = 13.sp)
                Row(
                    Modifier
                        .padding(top = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PayMethod.values().forEach { m -> Chip(m.label, s.method == m) { vm.setMethod(m) } }
                }
            }

            s.error?.let { Text(it, color = FC.Red, fontWeight = FontWeight.Bold) }
        }

        MainButton("ذخیره") { vm.save() }
        if (s.isEdit) MainButton("حذف", danger = true) { confirmDelete = true }
    }

    if (confirmDelete) {
        FDialog(
            title = "حذف ثبت",
            confirmText = "حذف",
            danger = true,
            onDismiss = { confirmDelete = false },
            onConfirm = { confirmDelete = false; vm.delete() }
        ) { Text("این مورد حذف شود؟") }
    }
}

private fun Modifier.fillMaxWidthCompat(): Modifier = this.then(Modifier.fillMaxWidth())