package com.example.tobax.domain.usecase

import com.example.tobax.domain.model.SaleDraft
import com.example.tobax.domain.model.SaleException
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.domain.model.SalePayment
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.repository.SaleRepository
import javax.inject.Inject

/** سبد خرید را با پرداخت‌های داده‌شده به فروش تبدیل می‌کند و در صورت موفقیت سبد را خالی می‌کند. */
class CreateSaleUseCase @Inject constructor(
    private val cartRepository: CartRepository,
    private val saleRepository: SaleRepository
) {
    suspend operator fun invoke(payments: List<SalePayment>): Result<String> {
        val cart = cartRepository.items.value
        if (cart.isEmpty()) return Result.failure(SaleException.EmptyCart())

        val draft = SaleDraft(
            lines = cart.map {
                SaleLine(
                    productId = it.product.id,
                    productName = it.product.name,
                    unitPrice = it.product.salePrice,
                    purchasePrice = it.product.purchasePrice,
                    quantity = it.quantity
                )
            },
            payments = payments.filter { it.amount > 0 },
            customerId = cartRepository.customer.value?.id
        )

        if (draft.payments.sumOf { it.amount } != draft.total) {
            return Result.failure(SaleException.PaymentMismatch())
        }

        return saleRepository.createSale(draft).onSuccess { cartRepository.clear() }
    }
}