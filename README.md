<p align="center">
  <img src="docs/logo.svg" width="120" alt="Logo de INR Tracker">
</p>

<h1 align="center">INR Tracker</h1>

<p align="center">
  <a href="https://github.com/escuderovictor/inr-tracker/releases/latest/download/INR-Tracker.apk"><img alt="Descargar APK" src="https://img.shields.io/github/v/release/escuderovictor/inr-tracker?label=Descargar%20APK&logo=android&logoColor=white&color=E5484D"></a>
  <a href="https://www.virustotal.com/gui/file/35dd6f2da44e4f9d1e89d50e775d41a80aebd27e9141ea56e91f41425eec2702"><img alt="VirusTotal: 0/66 (v1.0.0)" src="https://img.shields.io/badge/VirusTotal-0%2F66%20limpio-2EA44F?logo=virustotal&logoColor=white"></a>
  <a href="https://github.com/escuderovictor/inr-tracker/actions/workflows/android.yml"><img alt="Android CI" src="https://github.com/escuderovictor/inr-tracker/actions/workflows/android.yml/badge.svg"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <a href="LICENSE"><img alt="License: GPL v3" src="https://img.shields.io/badge/License-GPLv3-blue.svg"></a>
</p>

**Registro personal del INR y de las comidas que pueden influir en él**, pensado para personas en tratamiento
con anticoagulantes antivitamina K. Sencilla, con letra grande y **100 % sin internet**.

_[English version below](#english)_

<p align="center">
  <img src="docs/screenshots/movil-inr.png" width="240" alt="Pestaña INR: próximo control, último INR y lista de mediciones">
  <img src="docs/screenshots/movil-comidas.png" width="240" alt="Pestaña Comidas: influencia de hoy y de los últimos 7 días">
  <img src="docs/screenshots/movil-datos.png" width="240" alt="Pestaña Datos: exportar e importar en CSV">
</p>
<p align="center"><sub>Capturas con datos de ejemplo.</sub></p>

> [!WARNING]
> **Aviso médico.** INR Tracker es una herramienta de registro orientativa. **No es un producto sanitario**, no
> predice tu INR ni recomienda dosis. Cualquier decisión sobre tu tratamiento debe tomarla tu médico o tu
> unidad de anticoagulación.

## Funciones

**INR**
- Anota cada control con su valor y tu dosis semanal.
- Rango objetivo editable: ves al instante si estás en rango, por encima o por debajo.
- Gráfica de evolución e historial por años.
- Fecha del próximo control con aviso en el móvil.

**Comidas**
- Dicta lo que has comido («un plato de lentejas y una ensalada») y la app reconoce los alimentos y la cantidad.
- Diccionario de cientos de alimentos y platos españoles, incluidos los de bar.
- Cada alimento se marca según cuánto **puede influir** en el INR: poco, algo o mucho.
- Resumen del día en una frase, vista de los últimos 7 días y ficha de cada alimento con el motivo.

**Datos**
- Exporta e importa tus datos en CSV, para tener copia o compartirlos con tu médico.
- Lista de palabras que la app no reconoció, para ampliar el diccionario.

## Privacidad

La app **no tiene permiso de internet**: todo se guarda solo en el móvil. Sin cuentas, sin anuncios y sin
analíticas. Más detalles en la [política de privacidad](PRIVACY.md).

## Instalación

**[Descarga la APK de la última versión](https://github.com/escuderovictor/inr-tracker/releases/latest/download/INR-Tracker.apk)** (o mira todas en [Releases](https://github.com/escuderovictor/inr-tracker/releases))
e instálala en tu móvil (Android 8.0 o superior). Puede que tengas que permitir la instalación de apps de origen desconocido.

## Cómo funciona la clasificación de alimentos

El nivel de cada alimento se basa en su contenido de **vitamina K (filoquinona) por 100 g**, según la base de
datos [USDA SR Legacy](https://fdc.nal.usda.gov/) (dominio público):

| Nivel | Vitamina K |
|---|---|
| 🟢 Influye poco | menos de 10 µg/100 g |
| 🟡 Puede influir algo | 10–100 µg/100 g |
| 🔴 Puede influir mucho | más de 100 µg/100 g |

También se marcan el **alcohol** y los suplementos o plantas con **interacciones** conocidas (hipérico, ginkgo,
ginseng…). Lo importante no es evitar estos alimentos, sino **comerlos de forma regular**.

## Tecnologías

- [Kotlin](https://kotlinlang.org/) y [Jetpack Compose](https://developer.android.com/compose) con Material 3
- [Room](https://developer.android.com/training/data-storage/room) para la base de datos local
- Reconocimiento de voz del sistema (`SpeechRecognizer`)
- Arquitectura MVVM (ViewModel + StateFlow)
- Tests unitarios con JUnit para el analizador de comidas, la tabla de alimentos y los cálculos

## Compilar el proyecto

Requisitos: JDK 17 o superior y el SDK de Android (API 35).

```bash
./gradlew testDebugUnitTest   # tests
./gradlew assembleDebug       # APK de depuración
./gradlew assembleRelease     # APK de publicación
```

Para firmar la versión de publicación con tu propia clave, copia `keystore.properties.example` como
`keystore.properties` y rellénalo. Ese archivo y la clave están excluidos del repositorio.

## Autor

**Víctor Escudero Galán** · [LinkedIn](https://www.linkedin.com/in/v%C3%ADctor-escudero-gal%C3%A1n-a0331015b/) · [GitHub](https://github.com/escuderovictor)

## Licencia

Copyright © 2026 Víctor Escudero Galán.

INR Tracker es software libre: puedes redistribuirlo y modificarlo según los términos de la
[GNU General Public License versión 3](LICENSE) (GPL-3.0-or-later) publicada por la Free Software Foundation.
Cualquier versión modificada que se distribuya debe publicarse también con su código fuente y bajo la misma licencia.

Se distribuye **sin ninguna garantía**. Consulta el archivo [LICENSE](LICENSE) para más detalles.

Las versiones hasta la 1.0.0 se publicaron con licencia MIT.

---

<a id="english"></a>
## English

**INR Tracker** is an offline Android app to log your INR (International Normalized Ratio) results and the
foods that may affect them, built for people on vitamin K antagonist anticoagulants (acenocoumarol, warfarin).
The interface is in Spanish.

- **INR log** with weekly dose, editable target range, trend chart and next-check reminder.
- **Voice food diary**: say what you ate and the app recognises Spanish foods and dishes.
- Each food is rated by how much it **may influence** INR, based on its vitamin K content
  ([USDA SR Legacy](https://fdc.nal.usda.gov/)), alcohol and known supplement interactions.
- **CSV export/import**. No internet permission: all data stays on the device.

Built with Kotlin, Jetpack Compose (Material 3), Room and MVVM.

> **Medical disclaimer:** this app is a logging aid, not a medical device. It does not predict INR or
> recommend doses. Always follow your doctor's advice.

Licensed under the [GNU General Public License v3.0 or later](LICENSE). Releases up to 1.0.0 were published under the MIT License.
