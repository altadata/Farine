# Guía de Usuario — Farine

## 1. Dashboard (Inicio)

Pantalla principal con resumen de ingredientes y accesos directos:

* **Escanear/Foto:** captura de receta con cámara para extracción con Gemini.
* **Nueva:** creación manual de receta con ingredientes y pesos.
* **Agregar:** importación de archivos **PDF, JPG o PNG**.
* **Buscar:** búsqueda en la base de datos SQLite local (muestra las últimas visualizadas).

## 2. Panel deslizable (Menú ≡)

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

## 4. Encabezado de receta

Toda receta incluye dos datos obligatorios en el encabezado:

* **Cantidad de piezas (unidades a producir):** número entero mayor que `0` (solo dígitos); si se deja vacío o inválido se guarda `1`.
* **Peso unitario (g):** peso de cada unidad en gramos, decimal mayor que `0.0` (acepta punto o coma); si se deja vacío o inválido se guarda `0.0`.

## 5. Pantalla de Configuración y mecanismo QA

* **Unidades y escalas:** alternar entre gramos / kilogramos y °C / °F.
* **Gemini API Key:** clave opcional para funciones de IA (`gemini-2.5-flash`), almacenada cifrada en el dispositivo.
* **Borrar base de datos (QA):** pulsar **3 veces seguidas** el icono de engrane (⚙) en la barra superior para abrir el diálogo de confirmación que borra recetas/lotes/parámetros y recarga el catálogo base.
