# Prompt Maestro / Especificaciones — Farine (Android) [v1.2]

Actúa como arquitecto de software y desarrollador senior de Android. Diseña, documenta y genera la aplicación **Farine** en **Android Studio**, utilizando **Kotlin**, **Jetpack Compose (Material 3)** y **SQLite** (vía **Room** sobre SQLite), respetando estrictamente todas las reglas de negocio, métricas, arquitectura, seguridad y entregables descritos a continuación.

---

## 1. Objetivo y alcance

Aplicación electrónica para panaderos, pasteleros y reposteros en Android enfocada en:

* Recolectar, escanear, importar, editar y organizar recetas en una base de datos local SQLite.
* Calcular la fórmula panadera y los indicadores personales de concentración.
* Planificar, escalar y registrar lotes de producción preservando la receta original.
* Entregar documentación técnica, funcional, de usuario, de instalación y scripts de implementación junto con la solución.

---

## 2. Reglas de formulación y métricas (crítico)

* **Unidades y escalas:** configurables por el usuario. Por defecto: **gramos (g)** y **grados Celsius (°C)**. Opciones de peso: gramos (`g`), kilogramos (`kg`) y libras (`lb`). Escalas: Celsius (`°C`) y Fahrenheit (`°F`). Internamente, los pesos se almacenan normalizados en gramos (`Double`).
* **Fórmula panadera:** porcentaje de cada ingrediente calculado respecto al **total de harina** (base **100%**).
* **Indicadores personales de concentración (fuera de la fórmula panadera):** métricas propias de evaluación de calidad calculadas respecto al **peso total de la masa** ($W_{\text{masa}} = \sum \text{peso de ingredientes}$) considerando únicamente los ingredientes que posean parámetros registrados:
  * **Hidratación:** $\text{Suma de aportes líquidos} / W_{\text{secos}}$, donde $W_{\text{secos}}$ incluye solo los ingredientes marcados con `isDry = true` (`esSeco = true`).
  * **Dulce, salado y grasa:** $\text{Suma del aporte respectivo} / W_{\text{masa}}$.
* **Parámetros por ingrediente (`ingredient_parameters`):** tabla editable en SQLite con:
  * `name` y `normalizedName` (nombre único normalizado).
  * `liquidPct`, `sweetPct`, `saltPct`, `fatPct`: valores porcentuales entre `0.0` y `100.0`.
  * `isDry` (`esSeco: Boolean`): indicador binario para incluir o excluir el ingrediente en la suma de ingredientes secos (ej. harina = `true`; mezcla de especias = `false` si el usuario decide omitirla). No se almacena bandera de "líquido", ya que el aporte líquido viene dado por `liquidPct`.
  * `useDecimals` (`usaDecimales: Boolean`): indica si el ingrediente conserva 2 decimales o se redondea a enteros al mostrar y escalar.
  * Los ingredientes sin registro en esta tabla **no entran en los cálculos de las métricas** (hidratación, dulce, sal, grasa).
  * Catálogo base precargado en `AppDatabase`: harina de trigo, harina de sémola, agua, leche entera, azúcar, sal, mantequilla, aceite de oliva, levadura seca y huevo.

---

## 3. Flujos de recetas e IA (Gemini)

* **Modelo por defecto:** `gemini-2.5-flash` (salida JSON tipada para extracción estructurada).
* **Fuentes de entrada:**
  * **Escanear:** captura con cámara, extracción de ingredientes, despliegue, revisión/comentarios IA y guardado.
  * **Agregar (archivo):** carga desde el sistema de archivos en **PDF, JPG y PNG**.
  * **Nueva:** registro manual de ingredientes y cantidades.
  * **Buscar:** búsqueda por defecto en SQLite local; muestra las últimas visualizadas. Si no hay coincidencias, sugiere consultar IA para construir una receta típica (con aviso explícito de que es una propuesta a validar).
* **Validación y comentarios IA:** validar consistencia de la fórmula al guardar tras escanear, al cargar un archivo (**PDF, JPG, PNG**) o al guardar por primera vez una receta nueva manual. Incluir opción de re-análisis manual tras ediciones posteriores.
* **Procedimiento paso a paso:** generable con IA y editable por el usuario.
* **Ventana de despliegue de receta:** acciones para **Modificar**, **Eliminar** (con confirmación), **Compartir**, **Producir** y **Asociar procedimiento IA**.
* **Compartir:** generar un **PDF** con receta, lista resumida de ingredientes, procedimiento paso a paso y tablas resumidas de función por ingrediente y por paso; invocar el selector nativo de Android.

---

## 4. Registro de producción y escalado (inmutable)

* Formulario unificado con: código de lote (libre), fecha de inicio, cantidad de unidades, peso por unidad, molde utilizado, tiempos de cada paso, descripción del proceso, etapas de cocción y comentario del resultado final.
* **Escalado y reformulación:** a partir de *cantidad de unidades* y *peso por unidad*, calcular las cantidades del lote respetando el campo `useDecimals` de cada ingrediente.
* **Persistencia separada:** guardar la formulación resultante dentro de `production_batches` y `production_ingredients`, dejando intacta la receta original.

---

## 5. Navegación y menú (implementado en v1.2)

* **Dashboard:** accesos directos a *Escanear*, *Nueva*, *Agregar* y *Buscar*.
* **Panel deslizable (`ModalNavigationDrawer`):** *Home*, *Parámetros*, *Configuración* y *Salir* (cierra la aplicación).
* **Configuración:** unidades de peso (`g`, `kg`, `lb`), escala de temperatura (`°C`, `°F`) y gestión de la clave API de Gemini (`ApiKeyStore`).
  * **Mecanismo QA oculto:** pulsar **3 veces seguidas** el icono de **Configuración** (engrane) abre un diálogo de confirmación para borrar/reiniciar la base de datos local y recargar el catálogo base.
* **Parámetros:** administración de aportes porcentuales (`0–100`), `esSeco` (`isDry`) y `usaDecimales` (`useDecimals`).

---

## 6. Arquitectura técnica, persistencia y seguridad

* **Stack verificado en compilación:** Android Studio / Gradle (AGP `9.5.3`), **Kotlin `2.1.0`**, **Jetpack Compose + Material 3** (BOM `2025.02.00`), **Room `2.7.0` + KSP `2.1.0-1.0.29`**.
* **Arquitectura:** **Clean Architecture + MVVM**:
  * **Capa de datos (`data`):** Room (`AppDatabase`, entidades, DAOs), repositorios, DTOs y `ApiKeyStore`.
  * **Capa de dominio (`domain`):** motor de cálculo panadero (`FormulationCalculator`).
  * **Capa de usuario (`ui`):** pantallas Jetpack Compose (`RecetarioApp.kt`) y `MainActivity.kt`.
* **Onboarding (primera ejecución):** solicitar unidades de peso, escala de temperatura y clave API de Gemini (con opción de **omitir temporalmente** la clave para operar en modo local).
* **Seguridad de la API key de Gemini:** cifrada mediante **Android Keystore + AES-256 GCM** (`ApiKeyStore.kt`). Manejar modo offline, cuota/clave inválida y timeouts sin bloquear la base local.

---

## 7. Entregables normativos

1. `docs/prompt-maestro-Farine-ia.md` (v1.2).
2. `docs/guia-instalacion.md`.
3. `docs/guia-usuario.md`.
4. `docs/especificaciones-funcionales.md`.
5. `docs/documentacion-tecnica.md`.
6. `scripts/Deploy-Farine.ps1` y `scripts/Deploy-Farine-UI.ps1`.
