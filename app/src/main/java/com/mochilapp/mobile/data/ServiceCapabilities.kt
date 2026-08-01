package com.mochilapp.mobile.data

// Capacidades operativas de un servicio: qué se puede hacer con él, en vez de
// preguntar por su categoría en cada pantalla.
//
// Todas se DERIVAN del documento que ya existe — no se persisten y no hay que
// migrar nada. Un panel que pregunta "¿este servicio vende lugares sueltos?"
// sigue funcionando igual si mañana otra categoría empieza a venderlos, cosa
// que no pasa con `if (type == "BOAT_TOUR")` repartido por seis archivos.

// ¿Se vende la unidad completa a un solo grupo? Es la modalidad privada: la
// salida no se reparte en lugares, se toma entera.
val ServiceFirestore.vendeUnidadCompleta: Boolean
    get() = esPrivado

// ¿Se venden lugares sueltos que hay que contar, limitar y dibujar? Solo tiene
// sentido en colectivo; en privado no existe el concepto de "cupo libre".
val ServiceFirestore.vendeLugaresSueltos: Boolean
    get() = !esPrivado

// ¿La operación se organiza en salidas con horario? (lanchas, tours, rutas)
val ServiceFirestore.operaPorSalidas: Boolean
    get() = type == "BOAT_TOUR" || type == "TOUR_AGENCY" || type == "TRANSPORT"

// Tope de personas: aforo por salida en colectivo, tamaño máximo del grupo en
// privado. 0 = sin configurar (el módulo lo pide en vez de inventarlo).
val ServiceFirestore.aforoConfigurado: Int
    get() = when (val modelo = pricingModel()) {
        is Pricing.Privada -> modelo.capacidadMaxima
        is Pricing.Colectiva -> modelo.capacidadMaxima
    }

// Etiqueta del tope según la modalidad, para no hablar de "asientos" cuando lo
// que se vende es la unidad entera.
val ServiceFirestore.etiquetaAforo: String
    get() = if (vendeUnidadCompleta) "Máximo de personas por grupo" else "Lugares por salida"
