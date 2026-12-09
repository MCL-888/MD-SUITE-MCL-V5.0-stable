package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MdSuiteDao {

    // --- Clients ---
    @Query("SELECT * FROM clients ORDER BY code ASC")
    fun observeClients(): Flow<List<ClientEntity>>

    @Query("SELECT COUNT(*) FROM clients")
    suspend fun countClients(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClients(clients: List<ClientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity)

    @Query("DELETE FROM clients")
    suspend fun clearClients()

    @Transaction
    suspend fun replaceClients(clients: List<ClientEntity>) {
        clearClients()
        insertClients(clients)
    }

    // --- Inventory (Existencias) ---
    @Query("SELECT * FROM inventory ORDER BY code ASC")
    fun observeInventory(): Flow<List<InventoryEntity>>

    @Query("SELECT COUNT(*) FROM inventory")
    suspend fun countInventory(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventory(items: List<InventoryEntity>)

    @Query("DELETE FROM inventory")
    suspend fun clearInventory()

    @Transaction
    suspend fun replaceInventory(items: List<InventoryEntity>) {
        clearInventory()
        items.chunked(500).forEach { insertInventory(it) }
    }

    // --- Receivables (Cobranza) ---
    @Query("SELECT * FROM receivables ORDER BY docDate ASC, docNumber ASC")
    fun observeReceivables(): Flow<List<ReceivableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceivables(items: List<ReceivableEntity>)

    @Query("DELETE FROM receivables")
    suspend fun clearReceivables()

    @Transaction
    suspend fun replaceReceivables(items: List<ReceivableEntity>) {
        clearReceivables()
        items.chunked(500).forEach { insertReceivables(it) }
    }

    // --- Shipments (Envíos) ---
    @Query("SELECT * FROM shipments ORDER BY shipDate DESC, clientCode ASC")
    fun observeShipments(): Flow<List<ShipmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShipments(items: List<ShipmentEntity>)

    @Query("DELETE FROM shipments")
    suspend fun clearShipments()

    @Transaction
    suspend fun replaceShipments(items: List<ShipmentEntity>) {
        clearShipments()
        items.chunked(500).forEach { insertShipments(it) }
    }

    // --- Sales (Ventas) ---
    @Query("SELECT * FROM sales ORDER BY clientCode ASC, branch ASC")
    fun observeSales(): Flow<List<SalesEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(items: List<SalesEntity>)

    @Query("DELETE FROM sales")
    suspend fun clearSales()

    @Transaction
    suspend fun replaceSales(items: List<SalesEntity>) {
        clearSales()
        items.chunked(500).forEach { insertSales(it) }
    }

    // --- Sales Desglose (BGP 2W / BGP 3W / ADVANCE / BGO) ---
    @Query("SELECT * FROM sales_desglose ORDER BY clientCode ASC, branch ASC")
    fun observeSalesDesglose(): Flow<List<SalesDesgloseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesDesglose(items: List<SalesDesgloseEntity>)

    @Query("DELETE FROM sales_desglose")
    suspend fun clearSalesDesglose()

    @Transaction
    suspend fun replaceSalesDesglose(items: List<SalesDesgloseEntity>) {
        clearSalesDesglose()
        items.chunked(500).forEach { insertSalesDesglose(it) }
    }

    // --- Metadata ---
    @Query("SELECT * FROM app_metadata")
    fun observeMetadata(): Flow<List<AppMetadataEntity>>

    @Query("SELECT value FROM app_metadata WHERE `key` = :key LIMIT 1")
    suspend fun getMetaValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeta(entry: AppMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMetaAll(entries: List<AppMetadataEntity>)

    @Transaction
    suspend fun purgeReportsOnly() {
        clearInventory()
        clearReceivables()
        clearShipments()
        clearSales()
        clearSalesDesglose()
    }
}
