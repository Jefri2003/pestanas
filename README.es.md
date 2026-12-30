# EdgeFlick

[English](README.md) · **Español**

Gestos desde los bordes de la pantalla para usar el teléfono con una sola mano. Para Android 9 o superior, sin root y sin anuncios. Antes se llamaba Pestañas.

<p>
<img src="capturas/principal.png" width="190" alt="Pantalla principal">
<img src="capturas/animacion.png" width="190" alt="Onda de color al deslizar">
<img src="capturas/herramientas.png" width="190" alt="Panel de herramientas rápidas">
<img src="capturas/donde-estan.png" width="190" alt="Las seis pestañas iluminadas">
</p>

<img src="capturas/disenos.png" width="780" alt="Los ocho diseños de pestaña">

## Qué hace

- Seis pestañas, tres por lado, con ocho gestos cada una: recto, diagonal arriba, diagonal abajo, sus versiones largas, mantener pulsado y doble toque.
- Ocho diseños para las pestañas: onda, píldora, media luna, neón, puntos, cristal, flecha y clásica.
- Más de 50 acciones: atrás, recientes, linterna, captura, recorte, pantalla dividida, música, notas, abrir una app o una página web, y más.
- Panel de herramientas rápidas con interruptores, volumen, brillo y música.
- Volumen y brillo deslizando el dedo.
- Ratón virtual para tocar lo que queda lejos.
- Gestos distintos en cada app.
- Animación que muestra qué se está activando. Los colores se pueden ocultar.
- En español, inglés, portugués y francés.
- Copia de los ajustes para pasarlos a otro teléfono.

## Instalar

1. Descarga `EdgeFlick.apk` desde **Releases** y ábrelo en el teléfono.
2. Abre la app, toca **Activar el servicio** y actívalo en Accesibilidad.
3. Si aparece «Ajuste restringido», entra en la información de la app, abre el menú ⋮ y elige **Permitir ajustes restringidos**. Luego repite el paso 2.
4. En Xiaomi, Redmi y POCO, activa el inicio automático, pon la batería sin restricciones y permite abrir ventanas en segundo plano.

Si el gesto Atrás del sistema choca con las pestañas, usa la navegación por botones.

## Privacidad

La app no tiene permiso de internet. Lee [PRIVACY.es.md](PRIVACY.es.md) para saber qué permisos usa y por qué.

## Compilar

Necesitas JDK 17 o superior, un `android.jar` de API 34 y, en Ubuntu, `apt install aapt apksigner zipalign dalvik-exchange`.

```bash
ANDROID_JAR=/ruta/android.jar ./build.sh
```

La primera vez se crea una clave de firma propia. Un APK firmado con otra clave no se instala encima del oficial.
Las pruebas de `test/` usan Robolectric 4.14.

---

Proyecto independiente, sin relación con Samsung ni Xiaomi.
