# Especificaciones Funcionales — Recetario IA (v1.2)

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
