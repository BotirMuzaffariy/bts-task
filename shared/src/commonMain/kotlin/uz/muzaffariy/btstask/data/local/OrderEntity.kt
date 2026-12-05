package uz.muzaffariy.btstask.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Room row of an order. Addresses are stored as flat columns; the route polyline is not stored. */
@Entity(
    tableName = "orders",
    indices = [Index(value = ["number"], unique = true)],
)
internal data class OrderEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "number")
    val number: String,
    @ColumnInfo(name = "pickup_title")
    val pickupTitle: String,
    @ColumnInfo(name = "pickup_subtitle")
    val pickupSubtitle: String,
    @ColumnInfo(name = "pickup_latitude")
    val pickupLatitude: Double,
    @ColumnInfo(name = "pickup_longitude")
    val pickupLongitude: Double,
    @ColumnInfo(name = "dropoff_title")
    val dropoffTitle: String,
    @ColumnInfo(name = "dropoff_subtitle")
    val dropoffSubtitle: String,
    @ColumnInfo(name = "dropoff_latitude")
    val dropoffLatitude: Double,
    @ColumnInfo(name = "dropoff_longitude")
    val dropoffLongitude: Double,
    @ColumnInfo(name = "distance_meters")
    val distanceMeters: Double,
    @ColumnInfo(name = "created_at")
    val createdAtEpochMillis: Long,
)
