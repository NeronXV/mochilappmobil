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

- [x] ~~Al crear servicio: la categoría arranca en HOTEL~~ · ~~Dropdowns con enum
      crudo~~ — corregidos el 2026-08-01 (ver Hallazgos). Probar en su lugar: que
      no deje publicar sin categoría y que las etiquetas se lean bien en ES/EN/FR
- [ ] Filtros del home: cada chip trae solo su categoría
- [ ] Mapa: cada macro-filtro (Lanchas, Hospedaje, Comida...) agrupa bien y los pines llevan el emoji correcto
- [ ] Ocultar un servicio (isVisible off) → desaparece del marketplace pero ¿el módulo empresarial queda inutilizable? Documentar
- [ ] OTHER: crear un servicio "Experiencia" y recorrer su panel "Mis Experiencias"

---

## Hallazgos

Anotar aquí lo que salga (fecha, categoría, qué pasó, captura si aplica):

- **2026-08-01 — cupos fantasma eliminados (antes de la prueba de campo).** Los
  módulos ya no inventan operación: Salidas ya no asume 09:00/13:00/17:00 con
  aforo 12, Rutas ya no asume 4 corridas de 14 asientos, y Hospedaje ya no
  asume 8 unidades ni dibuja la planta "Hab 101…". Cuando falta el dato, el
  módulo muestra un aviso y ofrece capturarlo ahí mismo (horarios y aforo en
  Salidas/Rutas; el inventario de habitaciones sigue en Editar servicio). Los
  KPIs muestran "--" en vez de un número inventado y ya no se declara sobrecupo
  sin aforo conocido. **Esto cambia lo que hay que probar en la Prioridad 2:**
  el caso "crear tour SIN horarios" ahora debe mostrar el aviso, no salidas
  fantasma.
- **2026-08-01 — restaurante y puesto separados, y OTHER ya tiene panel.** El
  panel gastronómico se partió en dos tarjetas: "Restaurante" (reservas de mesa)
  y "Puesto de Comida" (comandas), cada una con su propio filtro, así que un
  negocio ya no ve servicios del otro giro mezclados. Y la categoría
  Experiencia (OTHER), que era la única sin módulo, estrena "Mis Experiencias":
  reservas del día, personas e ingresos, sin inventar asientos ni habitaciones.
  **Añadir a la Prioridad 4:** publicar una Experiencia y reservarla; y si un
  negocio tiene restaurante Y puesto, verificar que cada tarjeta lista solo lo
  suyo.
- **2026-08-01 — modalidad privada en tours y transporte.** Los módulos de
  Salidas y Rutas ya distinguen privado de colectivo, como lanchas: en privado
  cada salida/corrida se muestra LIBRE o RESERVADA con el grupo, su número de
  personas y el total, sin barra de aforo, sin manifiesto nominal y sin mapa de
  asientos; los KPIs cambian de "clientes / por llenarse" a "reservadas /
  libres". El tope de personas se llama "máximo por grupo" en privado y
  "cupo por salida"/"asientos" en colectivo. **Añadir a la Prioridad 2:** crear
  un tour privado y verificar que el módulo lo trata como unidad completa; lo
  mismo con una ruta privada de transporte.
- **2026-08-01 — categoría explícita y con nombre legible.** Los desplegables de
  registro y de alta de servicio ya no muestran el enum crudo
  (`PROPERTY_RENTAL` → "Renta vacacional") y ya no arrancan preseleccionados en
  HOTEL: hay que elegir. Sin categoría no se puede publicar el servicio ni
  terminar el registro de empresa. **Esto reemplaza dos pruebas transversales**
  del checklist de abajo: la de "arranca en HOTEL" y la de "dropdowns muestran
  PROPERTY_RENTAL crudo". Lo que sí hay que probar ahora es que el formulario
  no deja continuar sin categoría y que las etiquetas se ven bien en los tres
  idiomas.
- **2026-08-01 — hold de 30 min aplicado en los 6 módulos.** Antes solo lo
  respetaba la salida privada de lanchas, así que una reserva PENDING sin pagar
  se veía apartada para siempre en el panel aunque el viajero ya pudiera
  reservar ese lugar. Al probar, dejar un carrito sin pagar y verificar que a
  los 30 min el lugar aparece libre también en el panel.
- …
