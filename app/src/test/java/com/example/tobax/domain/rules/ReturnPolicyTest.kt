package com.example.tobax.domain.rules

class ReturnPolicyTest {

    fun testRemainingDebt() {
        val remaining1 = ReturnPolicy.remainingDebt(totalAmount = 100L, debtReductions = 0L, paidAmount = 0L)
        check(remaining1 == 100L)

        val remaining2 = ReturnPolicy.remainingDebt(totalAmount = 100L, debtReductions = 0L, paidAmount = 100L)
        check(remaining2 == 0L)

        val remaining3 = ReturnPolicy.remainingDebt(totalAmount = 100L, debtReductions = 0L, paidAmount = 60L)
        check(remaining3 == 40L)
    }

    fun testSplit_paid0_return30_remaining100() {
        val split = ReturnPolicy.split(returnAmount = 30L, remainingDebt = 100L)
        check(split.debtReduction == 30L)
        check(split.refundDue == 0L)
    }

    fun testSplit_paid100_return30_remaining0() {
        val split = ReturnPolicy.split(returnAmount = 30L, remainingDebt = 0L)
        check(split.debtReduction == 0L)
        check(split.refundDue == 30L)
    }

    fun testSplit_paid60_return30_remaining40() {
        val split = ReturnPolicy.split(returnAmount = 30L, remainingDebt = 40L)
        check(split.debtReduction == 30L)
        check(split.refundDue == 0L)
    }

    fun testSplit_paid60_return50_remaining40() {
        val split = ReturnPolicy.split(returnAmount = 50L, remainingDebt = 40L)
        check(split.debtReduction == 40L)
        check(split.refundDue == 10L)
    }
}
