package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val code: String,
    val name: String,
    val clientType: String = "DEALER",
    val state: String = "SIN ESTADO",
    val municipality: String = "SIN MUNICIPIO",
    val monthlyAvg: Double = 0.0
)

@Entity(
    tableName = "inventory",
    indices = [Index(value = ["normalizedSearch"])]
)
data class InventoryEntity(
    @PrimaryKey val code: String,
    val description: String,
    val available: Int,
    val listPrice: Double,
    val normalizedSearch: String
)

@Entity(
    tableName = "receivables",
    indices = [Index(value = ["clientCode"]), Index(value = ["docDate"])]
)
data class ReceivableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serie: String,
    val docNumber: String,
    val clientCode: String,
    val clientName: String,
    val amount: Double,
    val docDate: String,
    val dueDate: String,
    val reference: String,
    val docClass: String = "Entregas",
    val advisor: String = "",
    val proforma: String = "",
    val extraCols: String = ""
)

@Entity(
    tableName = "shipments",
    indices = [Index(value = ["clientCode"]), Index(value = ["shipDate"])]
)
data class ShipmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carrier: String,
    val guide: String,
    val tracking: String,
    val shipDate: String,
    val clientCode: String,
    val clientName: String,
    val reference: String,
    val status: String,
    val boxes: String,
    val recipient: String,
    val extraCols: String = ""
)

@Entity(
    tableName = "sales",
    indices = [Index(value = ["clientCode"])]
)
data class SalesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientCode: String,
    val clientName: String,
    val branch: String,
    val oRef: Double,
    val oMan: Double,
    val oDes: Double,
    val oLub: Double,
    val oTot: Double,
    val rRef: Double,
    val rMan: Double,
    val rDes: Double,
    val rLub: Double,
    val rTot: Double,
    val pIng: Double,
    val pPrep: Double,
    val pNoPag: Double,
    val extraCols: String = ""
)

@Entity(
    tableName = "sales_desglose",
    indices = [Index(value = ["clientCode"])]
)
data class SalesDesgloseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientCode: String,
    val clientName: String,
    val branch: String,
    val state: String,
    val bgp2w: Double,
    val bgp3w: Double,
    val advance: Double,
    val bgo: Double
)

@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val key: String,
    val value: String
)
