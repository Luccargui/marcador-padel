# Marcador de pádel para Galaxy Watch 4 (Wear OS)

App para llevar el marcador de un partido de pádel desde el reloj, sin necesitar el móvil.

## Qué hace

- **Toca la mitad izquierda (NOSOTROS) o la derecha (ELLOS)** para sumar un punto.
- Cuenta puntos (0, 15, 30, 40), juegos y sets. Tie-break a 6-6.
- **Punto de oro o ventaja**, a elegir antes de empezar.
- **Súper tie-break a 10** en el tercer set (opcional).
- La bolita amarilla indica **quién saca** (también se alterna bien en el tie-break).
- **↶ abajo = deshacer** el último punto. **Mantenlo pulsado** para terminar el partido.
- Vibra distinto al ganar un punto, un juego, un set o el partido.
- La pantalla no se apaga durante el partido.
- El marcador se guarda solo: si la app se cierra, al abrirla sigue donde estaba.

## Cómo instalarla en el reloj

### 1. Instala Android Studio
Descárgalo gratis de https://developer.android.com/studio e instálalo en tu ordenador (Windows, Mac o Linux).

### 2. Abre el proyecto
1. Descomprime `MarcadorPadel.zip`.
2. En Android Studio: **File → Open** y elige la carpeta `MarcadorPadel`.
3. Espera a que termine de descargar lo necesario (barra de abajo, "Gradle sync"). La primera vez tarda unos minutos.
   Si te sugiere actualizar Gradle o el plugin de Android, puedes aceptar.

### 3. Activa el modo desarrollador en el reloj
1. En el reloj: **Ajustes → Información del reloj → Información de software**.
2. Pulsa **7 veces** sobre **Versión de software** hasta que diga que el modo desarrollador está activado.
3. Vuelve a **Ajustes → Opciones de desarrollador** y activa:
   - **Depuración ADB**
   - **Depuración por Wi-Fi**
4. El reloj y el ordenador deben estar en **la misma red Wi-Fi**.

### 4. Empareja el reloj con Android Studio
1. En el reloj, entra en **Depuración por Wi-Fi → Vincular nuevo dispositivo**. Te mostrará una IP, un puerto y un código.
2. En Android Studio, abre el desplegable de dispositivos (arriba) → **Pair Devices Using Wi-Fi** → pestaña **Pair using pairing code** y elige tu reloj, o introduce el código.
   *Alternativa por terminal:* `adb pair IP:PUERTO` (con los datos de "Vincular nuevo dispositivo") y luego `adb connect IP:PUERTO` (con la IP y puerto que aparecen en la pantalla principal de Depuración por Wi-Fi).
3. Acepta en el reloj si te pide permiso.

### 5. Instala
Con el reloj seleccionado en el desplegable de dispositivos, pulsa el botón verde **▶ Run**. La app se instala y se abre en el reloj. Ya queda instalada aunque desconectes el ordenador; la encontrarás en la lista de apps como **Marcador de pádel**.

Cuando termines, puedes desactivar la depuración por Wi-Fi en el reloj para ahorrar batería.

## Consejos

- Si quieres probarla antes en el ordenador: **Tools → Device Manager → Create Device → Wear OS → Wear OS Large Round** y pulsa Run con el emulador.
- Para cambiar "NOSOTROS" y "ELLOS" por vuestros nombres, edita la función `teamName` en `MainActivity.kt`.
- Los colores están al principio de `MainActivity.kt` (`TeamAColor`, `TeamBColor`, `Ball`).
- Las reglas del marcador están en `logic/MatchEngine.kt`.
