# 🐵 MonoGluco

Aplicación Android personal en **Kotlin + Jetpack Compose** diseñada para facilitar el cálculo diario de insulina rápida (corrección + comidas) sin hacer cuentas a mano, con estética **rosa** para ella y acompañada por un avatar interactivo de un monito (masculino, listo para sumar tu voz pregrabada).

---

## ✨ Qué incluye esta versión (`v0.2.0`)

- **Configuración inicial (primer abrir) y Ajustes completos:** Rango de glucosa normal con mínimo y máximo (`80–150 mg/dL`), objetivo (`150 mg/dL`), sensibilidad (`1 U = 35 mg/dL`), ratio de carbohidratos (`1 U = 15 g`), paso de lapicera (`1 U` / `0.5 U`) y opción de **parámetros distintos por franja horaria (Mañana / Tarde / Noche)**.
- **Calculadora guiada paso a paso:**
  - Grilla visual de comidas frecuentes con porciones **Chica / Mediana / Grande** y **mini-ejemplos cotidianos** por plato.
  - Desplegable claro para sumar acompañamientos/postres + **buscador offline de 24 comidas fuera de casa** (empanadas, arroz, helado, alfajor, sándwich, etc.) con selector de cantidad.
  - Switch de **actividad física**, check diario de **insulina lenta (basal)** e **insulina activa (IOB)**.
- **Protecciones de seguridad:** Alerta de hipoglucemia (`0 U`) debajo del mínimo normal, freno anti-error de tipeo (`< 20` o `> 600 mg/dL`), aviso de tope máximo seguro, candado en Ajustes y confirmación antes de borrar.
- **Historial, estadísticas y reporte médico:** Filtros `7 días / 30 días / Todo`, porcentaje en rango, promedio de glucemia, racha en rango y exportación en 1 toque a **PDF médico** y **CSV**.
- **Recordatorios locales en el celular:** Aviso diario configurable de insulina lenta (solo si aún no la marcó) y aviso opcional a las **2 horas post-aplicación**.
- **Avatar masculino del monito:** 7 expresiones congruentes con el cálculo y los mensajes (preparado para incorporar audios pregrabados con tu voz real en la próxima iteración).

---

## 📄 Documentación del Proyecto

- [**PLAN_PROYECTO.md**](./PLAN_PROYECTO.md) — Qué se va a hacer: arquitectura, fórmulas, protecciones de seguridad y roadmap.
- [**ESTADO_AVANCE.md**](./ESTADO_AVANCE.md) — Qué ya está hecho (`v0.2.0`) y qué falta (la integración de audios con tu voz).

---

## 🛠️ Requisitos y Cómo Ejecutar

- **Android Studio** (con JDK/JBR incluido)
- **Android SDK 37** (`minSdk 26`)
- **Gradle 9.6.0** (incluido mediante wrapper)

### Compilar y correr tests desde terminal (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

El APK de prueba se genera en `app/build/outputs/apk/debug/app-debug.apk`.

---

> **⚠️ Aviso de uso responsable:** MonoGluco es una herramienta personal de apoyo pensada para evitar cálculos manuales cotidianos. No constituye un dispositivo médico certificado ni reemplaza la indicación de un profesional de la salud. Configurá siempre los parámetros según lo indicado por tu diabetólogo.
