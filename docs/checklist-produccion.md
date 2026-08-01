# Checklist de producción — Mochilapp (revisión 2026-08-01)

Estado revisado sobre la rama `categorias-pulido` (compila en verde, `compileDebugKotlin`
OK). Última build release: `app/release/app-release.apk`, versión 5.2 (versionCode 7),
9.8 MB, firmada con certificado propio `CN=Pedro Valenzuela` (12-jul-2026).

## Lo que YA está listo

- **Backend en producción**: 13 Cloud Functions desplegadas en nodejs22, reglas de
  Firestore endurecidas, webhook de Stripe como único escritor de `PAID`, precio
  calculado 100% server-side (incluye promos, aforo colectivo en transacción y
  exclusividad de salidas privadas), backfill de modalidad ejecutado.
- **Observabilidad**: Crashlytics + Analytics con uid/rol, embudo de reserva y evento
  `purchase` en MXN. Verificado con crash de prueba.
- **Release endurecido**: R8 + shrinkResources activos, mapping sube solo a Crashlytics,
  API key de Gemini fuera del APK (proxy `askMochi`).
- **Producto**: 9 categorías, 6 módulos de panel empresarial in-app, pedidos de comida
  con carrito, modalidad privada/colectiva, QR real, puntos y check-in del viajero.

---

## Bloqueadores duros (sin esto no se puede publicar)

### 1. Stripe sigue en modo prueba
`local.properties` tiene `STRIPE_PUBLISHABLE_KEY=pk_test_…` y las functions leen el
secret `STRIPE_MOCHILAPP_SECRET_KEY` (clave de test). Para cobrar de verdad hace falta:
activar la cuenta de Stripe (verificación del negocio), generar claves live, crear el
**webhook endpoint en modo live** (el actual `we_1TpF6…` es de test) y actualizar los
secrets `STRIPE_MOCHILAPP_SECRET_KEY` / `STRIPE_MOCHILAPP_WEBHOOK_SECRET`.

### 2. No hay reparto de dinero a los negocios
`createPaymentIntent` crea el PaymentIntent en una sola cuenta: no hay Stripe Connect,
ni `application_fee`, ni `transfer_data`. **Todo el dinero de todas las empresas cae en
la cuenta de Mochilapp** y el pago al prestador tendría que hacerse a mano, sin registro
de comisión. Es decisión de negocio antes que técnica: o se implementa Connect
(cuentas conectadas + comisión automática) o se define y documenta un proceso manual de
liquidación. Hoy no existe ninguno de los dos.

### 3. Política de privacidad y términos son páginas vacías
La pantalla de login enlaza a `https://mochilapp.web.app/politica-de-privacidad` y
`/terminos-de-servicio`; ambas devuelven el cascarón del panel admin, sin texto legal.
Play exige URL de política de privacidad accesible y coherente con la app (que recoge
ubicación, pagos y datos de contacto).

### 4. Eliminación de cuenta — HECHO en la app, falta la página web
Google Play lo exige desde 2024 para toda app que permita crear cuenta: borrado
**dentro de la app** y una **URL web** para pedirlo sin instalar.

Ya implementado (2026-08-01): callable `deleteMyAccount` en `functions/index.js` +
`DeleteAccountSection.kt`, enlazado desde el perfil del viajero y el del negocio. El
servidor se niega si quedan reservas PAID/CHECKED_IN de hoy en adelante (para no dejar
reservas huérfanas), cancela las PENDING para liberar cupo, borra perfil, servicios,
promos, avisos, historias, posts y archivos de Storage, anonimiza reseñas y reservas
pasadas, y elimina la credencial de Auth al final.

**Falta:** publicar la página web de solicitud de borrado (mismo sitio que la política
de privacidad, en el repo `mochilapp-admin`) y **desplegar la function**.

### 5. Google Sign-In — botón oculto hasta que exista configuración
`google-services.json` trae `oauth_client: []` y `strings.xml` tenía un
`default_web_client_id` de relleno, así que el botón fallaba con DEVELOPER_ERROR.

Ya corregido (2026-08-01): se quitó el recurso de relleno y `LoginScreen` resuelve
`default_web_client_id` por nombre; si no existe o no parece un client id real, **el
botón de Google no se dibuja**. En cuanto se cree el cliente OAuth en Firebase y se baje
el `google-services.json` nuevo, el botón reaparece solo, sin tocar código.

Nota: la API `GoogleSignIn` que usa la pantalla está deprecada (el reemplazo es
Credential Manager). Si se va a activar el login con Google, conviene migrarla de una vez.

### 6. Nunca se ha generado un AAB, y el cambio de firma rompe cosas
Play solo acepta `.aab`, y con Play App Signing **Google re-firma con otro
certificado**. Consecuencia: hay que registrar el SHA-1 del certificado de Play en
Firebase (si no, Google Sign-In sigue roto en producción aunque se arregle el punto 5) y
revisar la restricción de la `MAPS_API_KEY` — si está restringida por SHA-1 + paquete,
los mapas se caen solo en la versión publicada.

Ya hecho (2026-08-01): `app/build.gradle.kts` acepta un `signingConfig` de release
tomado de `local.properties`, así que el AAB se puede generar por línea de comandos en
vez de con el asistente de Studio. **Falta que Pedro agregue estas cuatro líneas** a
`local.properties` (no va a git) apuntando al keystore con el que ya firmó la 5.2
(`CN=Pedro Valenzuela`, SHA-1 `78:02:C3:73:EE:15:B5:E3:83:83:5C:C1:B5:45:B3:17:EB:9E:CE:A2`):

```properties
RELEASE_KEYSTORE_FILE=../mochilapp-release.jks
RELEASE_KEYSTORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

Sin esas líneas el build sigue compilando y sale sin firmar, igual que antes. Con ellas:
`gradlew bundleRelease` deja el AAB en `app/build/outputs/bundle/release/`.
**Respaldar el keystore fuera de la máquina**: si se pierde antes de subir a Play, no hay
forma de actualizar la app.

---

## Bloqueadores de calidad (técnicamente se puede subir, pero no conviene)

### 7. QA de categorías sin ejecutar
`docs/pruebas-categorias.md` está entero sin marcar. En particular: el flujo completo de
**FOOD_STAND nunca se probó en campo**, y TOUR_AGENCY inventa salidas 09:00/13:00/17:00
y capacidad 12 cuando no se configuran (cupos fantasma). Sigue pendiente también el
smoke test §13 del spec de modalidad (caso privado punta a punta + carrera de dos
dispositivos por la misma salida).

### 8. Una reserva pagada no se puede cancelar ni reembolsar
`cancelBooking` solo se ofrece en reservas `PENDING` sin cobrar, y no hay ninguna ruta
de reembolso en las functions (`refund` no aparece). Con dinero real corriendo, hace
falta política de cancelación + botón de reembolso (aunque sea manual desde el panel).

### 9. i18n a medias
Se ofrecen español, inglés y francés, pero `Translations.kt` tiene ~90 claves y hay 240+
textos en duro en español. Lo sano para el lanzamiento es publicar solo en español y
quitar los otros idiomas del selector, y retomar i18n después.

### 10. Sin App Check
Cualquiera con la API key del `google-services.json` (que va dentro del APK) puede pegarle
a Firestore y a las callables. Riesgo concreto: `askMochi` consume cuota de Gemini y se
paga. Activar App Check con Play Integrity antes de abrir al público.

### 11. Costo que escala mal
`getAllServices()` escucha la colección completa sin filtro de `isVisible` ni paginación;
el filtrado es en cliente. Con catálogo chico no se nota; con 500 servicios sí, en
lecturas facturadas y en batería.

---

## Trámites de Play Console (aparte del código)

- Ficha de la tienda: descripción, capturas por tamaño, ícono 512, gráfico destacado.
- **Data safety**: declarar ubicación precisa, datos de pago, identificadores y el
  permiso `AD_ID` que entra por Analytics.
- Cuestionario de contenido, público objetivo y anuncios.
- Cuenta de desarrollador verificada; si es cuenta personal creada después de nov-2023,
  Play pide 12 testers durante 14 días en prueba cerrada antes de producción.
- Los servicios turísticos son bienes/servicios del mundo real, así que **cobrar con
  Stripe es válido** (no aplica facturación de Play).

---

## Orden sugerido

1. Legal y cuenta: política de privacidad + términos reales publicados, página web de
   solicitud de borrado, y arrancar la verificación de Stripe (es la que más tarda).
2. QA de categorías (`pruebas-categorias.md`) + smoke test §13, todavía en modo test.
3. Arreglar Google Sign-In o esconderlo; activar App Check; recortar idiomas.
4. Reembolsos/cancelación de reservas pagadas y decisión de reparto (Connect vs manual).
5. Claves live de Stripe + webhook live; `signingConfig` en Gradle; generar AAB; registrar
   SHA-1 de Play App Signing en Firebase y revisar restricción de Maps.
6. Prueba cerrada con el AAB real firmado por Play, mirando Crashlytics, y recién
   entonces promover a producción.
