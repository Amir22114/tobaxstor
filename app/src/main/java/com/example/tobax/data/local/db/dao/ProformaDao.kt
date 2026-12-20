package com.example.tobax.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.tobax.data.local.db.entity.ProformaEntity
import com.example.tobax.data.local.db.entity.ProformaItemEntity
import com.example.tobax.data.local.db.entity.ProformaWithItems
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProformaDao {

    @Query("SELECT COALESCE(MAX(number), 100) FROM proformas")
    abstract suspend fun lastNumber(): Int

    @Insert
    abstract suspend fun insertProforma(proforma: ProformaEntity)

    @Insert
    abstract suspend fun insertItems(items: List<ProformaItemEntity>)

    /** ثبت پیش‌فاکتور و کالاهایش در یک تراکنش؛ شماره‌ی پیش‌فاکتور را برمی‌گرداند */
    @Transaction
    open suspend fun create(proforma: ProformaEntity, items: List<ProformaItemEntity>): Int {
        val number = lastNumber() + 1
        insertProforma(proforma.copy(number = number))
        insertItems(items)
        return number
    }

    @Transaction
    @Query("SELECT * FROM proformas ORDER BY createdAt DESC")
    abstract fun observeAll(): Flow<List<ProformaWithItems>>

    @Transaction
    @Query("SELECT * FROM proformas WHERE id = :id")
    abstract fun observe(id: String): Flow<ProformaWithItems?>

    @Transaction
    @Query("SELECT * FROM proformas WHERE id = :id")
    abstract suspend fun get(id: String): ProformaWithItems?

    /** فقط اگر هنوز تبدیل نشده باشد؛ تعداد ردیف تغییرکرده را برمی‌گرداند */
    @Query(
        "UPDATE proformas SET isConverted = 1, convertedSaleId = :saleId " +
                "WHERE id = :id AND isConverted = 0"
    )
    abstract suspend fun markConverted(id: String, saleId: String): Int

    /** فقط پیش‌فاکتورِ تبدیل‌نشده حذف می‌شود */
    @Query("DELETE FROM proformas WHERE id = :id AND isConverted = 0")
    abstract suspend fun deleteIfNotConverted(id: String): Int
}
