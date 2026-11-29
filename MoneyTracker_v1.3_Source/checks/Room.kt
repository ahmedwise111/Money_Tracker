package androidx.room
annotation class Entity(val tableName:String)
annotation class PrimaryKey(val autoGenerate:Boolean=false)
annotation class ColumnInfo(val defaultValue:String="")
