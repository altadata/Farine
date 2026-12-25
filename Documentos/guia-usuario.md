# Guía de Usuario — Farine IA (v1.2)

## 1. Dashboard (Inicio)

Pantalla principal con resumen de ingredientes con parámetros registrados y 4 accesos directos:

* **Escanear:** captura de receta con cámara para extracción con Gemini.
* **Nueva:** creación manual de receta con ingredientes y pesos.
* **Agregar:** importación de archivos **PDF, JPG o PNG**.
* **Buscar:** búsqueda en la base de datos SQLite local (muestra las últimas visualizadas).

## 2. Panel deslizable (Menú ≡)

Deslizando de izquierda a derecha o pulsando el icono **≡**:

* **Home:** regresa al Dashboard.
* **Parámetros:** abre el catálogo editable de ingredientes.
* **Configuración:** preferencias de unidades y clave API de Gemini.
* **Salir:** cierra la aplicación.

## 3. Pantalla de Parámetros de Ingredientes

Permite registrar o editar ingredientes con:

* **Liq %, Dulce %, Sal %, Grasa %:** valores entre `0` y `100`.
* **Seco (hidratación):** casilla binaria para decidir si el ingrediente entra en la base de ingredientes secos (`isDry`).
* **Decimales:** casilla binaria para conservar 2 decimales al escalar o redondear a enteros (`useDecimals`).

## 4. Pantalla de Configuración y mecanismo QA

* **Unidades y escalas:** alternar entre gramos / kilogramos y °C / °F.
* **Gemini API Key:** clave opcional para funciones de IA (`gemini-2.5-flash`), almacenada cifrada en el dispositivo.
* **Borrar base de datos (QA):** pulsar **3 veces seguidas** el icono de engrane (⚙) en la barra superior para abrir el diálogo de confirmación que borra recetas/lotes/parámetros y recarga el catálogo base.
