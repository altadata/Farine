# Especificaciones Funcionales — Farine

> Documento heredado actualizado al renombrado oficial **Farine** (`com.app.farine`). Las reglas vigentes están en `Documentos/Reglas de la aplicación.md`.

## 1. Fórmula panadera

$$\text{Porcentaje panadero} = \left(\frac{\text{Peso del ingrediente}}{\text{Total de harina}}\right) \times 100$$

## 2. Indicadores personales de concentración

Solo participan los ingredientes que posean un registro en la tabla `ingredient_parameters`:

* **Hidratación:**
  $$\text{Hidratación (\%)} = \left(\frac{\sum \text{Aportes líquidos}}{\sum \text{Pesos con } \texttt{isDry = true}}\right) \times 100$$

* **Dulce, salado y grasa:**
  $$\text{Concentración (\%)} = \left(\frac{\sum \text{Aporte respectivo}}{W_{\text{masa}}}\right) \times 100$$

## 3. Reglas de redondeo en escalado de producción

* El peso objetivo se calcula como `cantidad_unidades * peso_por_unidad`.
* Factor de escala: `targetTotalWeightGrams / currentTotalWeightGrams`.
* Si `useDecimals == true`: redondeo a **2 decimales**.
* Si `useDecimals == false` (o si el ingrediente no está registrado en `ingredient_parameters`): redondeo al **entero** más cercano.

## 4. Inmutabilidad de recetas

Todo lote de producción se guarda en `production_batches` y `production_ingredients`. La receta original en `recipes` y `recipe_ingredients` permanece intacta.

## 5. Encabezado obligatorio de receta (Room v3)

* **Cantidad de piezas (unidades a producir) — `pieceCount`:** entero estrictamente mayor que `0`; en UI solo se permiten dígitos. Si el borrador está vacío o es inválido al guardar, se persiste `1`. En borrador nuevo inicia en `""`.
* **Peso unitario — `unitWeightGrams`:** gramos por unidad; decimal flexible que acepta punto o coma decimal y debe ser estrictamente mayor que `0.0`. Si el borrador está vacío o es inválido al guardar, se persiste `0.0`. En borrador nuevo inicia en `""`.
* **Persistencia:** `recipes.pieceCount INTEGER NOT NULL DEFAULT 1` y `recipes.unitWeightGrams REAL NOT NULL DEFAULT 0.0` (migración `2 -> 3`), propagados en alta, edición y reapertura.
