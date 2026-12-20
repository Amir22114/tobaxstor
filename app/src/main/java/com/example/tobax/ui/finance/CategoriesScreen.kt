package com.example.tobax.ui.finance

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.repository.FinanceCategory
import com.example.tobax.domain.repository.FinanceRepository
import com.example.tobax.domain.repository.FinanceType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val repo: FinanceRepository
) : ViewModel() {

    val categories: StateFlow<List<FinanceCategory>> = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun add(name: String, type: FinanceType) = run { repo.addCategory(name, type) }
    fun rename(id: Long, name: String) = run { repo.renameCategory(id, name) }
    fun delete(id: Long) = run { repo.deleteCategory(id) }

    private fun run(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block().onFailure { _messages.send(it.message ?: "خطا") }
        }
    }
}

private sealed interface CatDialog {
    object Add : CatDialog
    data class Rename(val category: FinanceCategory) : CatDialog
    data class Delete(val category: FinanceCategory) : CatDialog
}

@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    vm: CategoriesViewModel = hiltViewModel()
) {
    val cats by vm.categories.collectAsState()
    val context = LocalContext.current
    var type by remember { mutableStateOf(FinanceType.EXPENSE) }
    var dialog by remember { mutableStateOf<CatDialog?>(null) }
    var input by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    FinanceFrame(title = "دسته‌بندی‌ها", onBack = onBack) {
        Segmented(
            options = listOf("هزینه", "درآمد"),
            selectedIndex = if (type == FinanceType.EXPENSE) 0 else 1,
            onSelect = { type = if (it == 0) FinanceType.EXPENSE else FinanceType.INCOME }
        )

        val accent = if (type == FinanceType.EXPENSE) FC.Red else FC.Green

        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(cats.filter { it.type == type }, key = { it.id }) { c ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .glass()
                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialBadge(c.name, accent, size = 40)
                    Text(
                        c.name,
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        fontWeight = FontWeight.Bold
                    )
                    if (c.isDefault) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(FC.Teal.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("پیش‌فرض", color = FC.Teal, fontSize = 11.sp)
                        }
                    }
                    IconButton(onClick = { input = c.name; dialog = CatDialog.Rename(c) }) {
                        Icon(Icons.Default.Edit, "ویرایش", tint = FC.Teal)
                    }
                    if (!c.isDefault) {
                        IconButton(onClick = { dialog = CatDialog.Delete(c) }) {
                            Icon(Icons.Default.Delete, "حذف", tint = FC.Red)
                        }
                    }
                }
            }
        }

        MainButton("+ دستهٔ جدید") { input = ""; dialog = CatDialog.Add }
    }

    when (val d = dialog) {
        CatDialog.Add -> FDialog(
            title = "دستهٔ جدید",
            confirmText = "افزودن",
            onDismiss = { dialog = null },
            onConfirm = { vm.add(input, type); dialog = null }
        ) { Field("نام دسته", input) { input = it } }

        is CatDialog.Rename -> FDialog(
            title = "ویرایش نام دسته",
            confirmText = "ذخیره",
            onDismiss = { dialog = null },
            onConfirm = { vm.rename(d.category.id, input); dialog = null }
        ) { Field("نام دسته", input) { input = it } }

        is CatDialog.Delete -> FDialog(
            title = "حذف دسته",
            confirmText = "حذف",
            danger = true,
            onDismiss = { dialog = null },
            onConfirm = { vm.delete(d.category.id); dialog = null }
        ) { Text("دستهٔ «${d.category.name}» حذف شود؟") }

        null -> Unit
    }
}