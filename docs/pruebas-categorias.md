# Pruebas de categorías — Fase 0 (jul 2026)

Objetivo: recorrer cada categoría de punta a punta y registrar qué falla o se ve
mal, antes de tocar código. Rama de trabajo: `categorias-pulido`.

**Preparación:** una cuenta EMPRESA por categoría a probar y una cuenta VIAJERO.
El recorrido estándar es siempre el mismo:

> crear servicio → verlo en home (chip de categoría) y mapa (filtro) →
> reservar/ordenar como viajero → pagar → gestionar en el módulo empresarial →
> completar/cancelar.

Marcar cada paso: ✅ funciona · 🟡 funciona pero se ve mal · ❌ roto.

---

## Prioridad 1 — FOOD_STAND (flujo nuevo, sin prueba de campo)

- [ ] Crear puesto con menú (productos en varias categorías) y activar pickup + delivery con costo de envío
- [ ] Como viajero: botón dice "Ordenar" (no "Reservar") y el precio dice "Desde"
- [ ] Carrito: agregar/quitar productos, cambiar cantidades, total correcto
- [ ] Delivery: pide dirección, suma el costo de envío al total
- [ ] Pickup: no pide dirección ni cobra envío
- [ ] Pagar el pedido (Stripe) — **ojo: verificar que Firestore no rechace los campos nuevos** (`orderItems`, `fulfillmentType`, `deliveryAddress`, `orderStatus`)
- [ ] En el módulo gastronómico: la comanda aparece con productos y estado PREPARANDO
- [ ] Avanzar comanda: PREPARANDO → LISTO → ENTREGADO; el viajero ve el cambio
- [ ] Cosmético conocido: el detalle de la reserva del viajero dice "personas" y muestra check-in GPS — anotar qué tan raro se ve en real

## Prioridad 2 — TOUR_AGENCY (módulo más delgado)

- [ ] Crear tour SIN configurar horarios ni capacidad → el módulo inventa salidas 09:00/13:00/17:00 y capacidad 12. ¿El viajero puede reservar contra esos cupos fantasma? Documentar exactamente qué ve cada lado
- [ ] Crear tour CON horarios y capacidad reales → verificar que módulo y reserva coinciden
- [ ] Probar modalidad PRIVADA en un tour: precio base + persona extra, total correcto al reservar
- [ ] Comparar el módulo contra el de Transporte/Lanchas: anotar qué le falta (mapa de asientos, detalle por pasajero, etc.)

## Prioridad 3 — TRANSPORT y PROPERTY_RENTAL

- [ ] TRANSPORT: crear ruta (origen/destino, vehículo, chofer), reservar una corrida, verla en el tablero de rutas
- [ ] TRANSPORT: horario agotado → verificar que el cupo se bloquea de verdad
- [ ] PROPERTY_RENTAL: crear propiedad, reservar rango de noches, verificar cálculo (precio × noches)
- [ ] PROPERTY_RENTAL: verificar que fechas ocupadas bloquean el calendario de rentas y una segunda reserva encimada

## Prioridad 4 — Pasada de control en las maduras

- [ ] BOAT_TOUR: un ciclo completo rápido (ya probada en campo, solo confirmar que nada se rompió)
- [ ] HOTEL/HOSTEL: reserva con rango de fechas + módulo de ocupación
- [ ] RESTAURANT: reserva de mesa + menú visible al viajero con especiales

## Transversales (probar en cualquier categoría)

- [ ] Al crear servicio: la categoría arranca en HOTEL aunque el giro sea otro — confirmar qué tan fácil es publicarlo mal sin darse cuenta
- [ ] Dropdowns muestran "PROPERTY_RENTAL" crudo en registro y alta — anotar dónde
- [ ] Filtros del home: cada chip trae solo su categoría
- [ ] Mapa: cada macro-filtro (Lanchas, Hospedaje, Comida...) agrupa bien y los pines llevan el emoji correcto
- [ ] Ocultar un servicio (isVisible off) → desaparece del marketplace pero ¿el módulo empresarial queda inutilizable? Documentar
- [ ] OTHER: crear un servicio "Experiencia" y ver cómo se comporta sin módulo

---

## Hallazgos

Anotar aquí lo que salga (fecha, categoría, qué pasó, captura si aplica):

- …
