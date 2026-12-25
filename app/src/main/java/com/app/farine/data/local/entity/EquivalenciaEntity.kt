package com.app.farine.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "equivalencias")
data class EquivalenciaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val unidad: String,
    val ingrediente: String = "General",
    val region: String = "Estandar",
    val gramos: Double,
    val notas: String = ""
)

object EquivalenciasSeed {
    val defaults = listOf(
        EquivalenciaEntity(unidad = "Taza", ingrediente = "Harina", region = "Estandar", gramos = 120.0, notas = "Tamizada / cernida"),
        EquivalenciaEntity(unidad = "Taza", ingrediente = "Azucar", region = "Estandar", gramos = 200.0, notas = "Blanca granulada"),
        EquivalenciaEntity(unidad = "Taza", ingrediente = "Mantequilla", region = "Estandar", gramos = 227.0, notas = "1 barra / 8 oz"),
        EquivalenciaEntity(unidad = "Taza", ingrediente = "General", region = "EE. UU.", gramos = 240.0, notas = "Referencia 240 ml"),
        EquivalenciaEntity(unidad = "Cucharilla", ingrediente = "General", region = "Estandar", gramos = 5.0, notas = "Cucharadita / tsp"),
        EquivalenciaEntity(unidad = "Cuchara de postre", ingrediente = "General", region = "Estandar", gramos = 10.0, notas = "Medida de postre"),
        EquivalenciaEntity(unidad = "Cuchara de cafe", ingrediente = "General", region = "Estandar", gramos = 2.5, notas = "Medida pequena de cafe")
    )
}
