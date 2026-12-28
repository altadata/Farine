# Manual de Usuario — Farine

La aplicación y el asistente se denominan **Farine**.

## 1. Acceso y dashboards
Pantalla principal con resumen de ingredientes, listado/gestión de recetas existentes y accesos directos:

* **Dashboard principal:** punto de entrada con accesos rápidos (Escanear/Foto, Nueva/Nuevo, Agregar, Pegar y Buscar).
* **Dashboard de recetas:** listado y gestión de recetas existentes con acción **Nuevo**.
* **Escanear/Foto:** captura de receta con cámara para extracción con Gemini.
* **Nueva / Nuevo:** creación manual de receta con ingredientes y pesos.
* **Agregar:** importación de archivos **PDF, JPG o PNG**.
* **Buscar:** búsqueda en la base de datos SQLite local (muestra las últimas visualizadas).

## 2. Panel deslizable (Menú ≡) y módulos
Deslizando de izquierda a derecha o pulsando el icono **≡**:

* **Home:** regresa al Dashboard.
* **Ingredientes:** abre el catálogo editable de ingredientes (opción antes llamada Parámetros).
* **Configuración:** preferencias de unidades y clave API de Gemini.
* **Equivalencias**, **Prefermentos**, **Utilitarios** y **Ayuda** (panel lateral derecho).
* **Salir:** cierra la aplicación.

## 3. Pantalla de Ingredientes
Permite registrar o editar ingredientes con:

* **Liq %, Dulce %, Sal %, Grasa %:** valores entre `0` y `100`.
* **Seco (hidratación):** casilla binaria para decidir si el ingrediente entra en la base de ingredientes secos (`isDry`).
* **Decimales:** casilla binaria para conservar 2 decimales al escalar o redondear a enteros (`useDecimals`).

## 4. Encabezado de receta y producción
Toda receta incluye datos de identificación y dos campos obligatorios en el encabezado:

* **Nombre, categoría y notas:** identificación general de la receta.
* **Cantidad de piezas (unidades a producir):** campo numérico entero (`pieceCount`); solo se aceptan dígitos y debe ser mayor que `0`. Si se deja vacío o inválido al guardar, Farine guarda `1` por defecto. Al reabrir una receta se muestra la cantidad guardada.
* **Peso unitario (g):** campo numérico decimal (`unitWeightGrams`) en gramos; acepta punto o coma decimal y debe ser mayor que `0.0`. Si se deja vacío o inválido al guardar, Farine guarda `0.0` por defecto. Al reabrir una receta se muestra el peso guardado si es mayor que `0.0`.
* **Persistencia entre ediciones:** ambos datos se conservan al guardar una receta en curso antes de pulsar **Nuevo** y quedan disponibles al reabrir la receta para edición.

## 5. Flujo del botón “Nuevo”
1. Si existe una receta en curso con encabezado activo y contenido no vacío, se normaliza y guarda.
2. Se limpia la plantilla de edición (`status = "Borrador"`, ingredientes/campos reseteados, `pieceCount = ""`, `unitWeightGrams = ""`).
3. Se abre/mantiene el editor y se enfoca el campo principal del encabezado.

## 6. Guardado y cierre
* Guardar cambios desde el editor o salir de la pantalla aplicando el flujo de persistencia configurado; un borrador en blanco no se guarda.

## 7. Configuración y mecanismo QA
* **Unidades y escalas:** alternar entre gramos / kilogramos y °C / °F.
* **Gemini API Key:** clave opcional para funciones de IA (`gemini-2.5-flash`), almacenada cifrada en el dispositivo.
* **Borrar base de datos (QA):** pulsar **3 veces seguidas** el icono de engrane (⚙) en la barra superior para abrir el diálogo de confirmación que borra recetas/lotes/parámetros y recarga el catálogo base.