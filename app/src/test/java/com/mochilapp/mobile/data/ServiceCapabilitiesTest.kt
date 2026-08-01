package com.mochilapp.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Las capacidades se derivan del documento, así que estos casos fijan qué debe
// ver un módulo ante servicios legado, privados y mal capturados.
class ServiceCapabilitiesTest {

    private val privadoMario = ServiceFirestore(
        type = "BOAT_TOUR",
        modalidad = "PRIVADA",
        price = 8400.0,
        capacity = 20,
        pricing = mapOf(
            "precioBase" to 8400.0,
            "personasIncluidas" to 6,
            "precioPersonaExtra" to 1200.0,
            "capacidadMaxima" to 20
        )
    )

    @Test
    fun `privado vende la unidad completa, no lugares sueltos`() {
        assertTrue(privadoMario.vendeUnidadCompleta)
        assertFalse(privadoMario.vendeLugaresSueltos)
    }

    @Test
    fun `colectivo vende lugares sueltos`() {
        val colectivo = ServiceFirestore(type = "TOUR_AGENCY", price = 850.0, capacity = 12)
        assertFalse(colectivo.vendeUnidadCompleta)
        assertTrue(colectivo.vendeLugaresSueltos)
    }

    // Los documentos anteriores a la modalidad no tienen el campo: deben seguir
    // comportándose como colectivos, no quedarse sin panel
    @Test
    fun `servicio legado sin modalidad se trata como colectivo`() {
        val legado = ServiceFirestore(type = "TRANSPORT", price = 300.0, capacity = 14)
        assertTrue(legado.vendeLugaresSueltos)
        assertEquals(14, legado.aforoConfigurado)
    }

    @Test
    fun `aforo privado sale de pricing y el colectivo de capacity`() {
        assertEquals(20, privadoMario.aforoConfigurado)
        assertEquals(12, ServiceFirestore(type = "TOUR_AGENCY", capacity = 12).aforoConfigurado)
    }

    // Sin aforo capturado el módulo debe poder distinguir "cero" de "sin definir"
    @Test
    fun `sin aforo capturado devuelve cero`() {
        assertEquals(0, ServiceFirestore(type = "TOUR_AGENCY").aforoConfigurado)
    }

    // Pricing privado corrupto cae a colectiva legado (pricingModel es tolerante):
    // más vale un panel de cupos que una pantalla rota
    @Test
    fun `privado con pricing incompleto no rompe el aforo`() {
        val roto = privadoMario.copy(pricing = mapOf("precioBase" to 8400.0))
        assertEquals(20, roto.aforoConfigurado)
    }

    @Test
    fun `solo las categorias con horario operan por salidas`() {
        assertTrue(ServiceFirestore(type = "BOAT_TOUR").operaPorSalidas)
        assertTrue(ServiceFirestore(type = "TOUR_AGENCY").operaPorSalidas)
        assertTrue(ServiceFirestore(type = "TRANSPORT").operaPorSalidas)
        assertFalse(ServiceFirestore(type = "HOTEL").operaPorSalidas)
        assertFalse(ServiceFirestore(type = "FOOD_STAND").operaPorSalidas)
    }

    @Test
    fun `la etiqueta del aforo cambia con la modalidad`() {
        assertEquals("Máximo de personas por grupo", privadoMario.etiquetaAforo)
        assertEquals("Lugares por salida", ServiceFirestore(type = "BOAT_TOUR").etiquetaAforo)
    }
}
