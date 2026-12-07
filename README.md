# 🐵 MonoGluco

Aplicación Android personal en **Kotlin + Jetpack Compose** diseñada para facilitar el cálculo diario de insulina rápida (corrección + comidas) sin hacer cuentas a mano, acompañada por un avatar interactivo de un monito.

---

## ✨ Qué incluye esta versión (`v0.1.0`)

- **Configuración inicial al primer abrir (Onboarding):** Pregunta el rango de glucosa normal (mínimo y máximo), objetivo (`150 mg/dL`), factor de sensibilidad (`1 U = 35 mg/dL`), ratio de carbohidratos (`1 U = 15 g`) y paso de lapicera, dejando todo editable en cualquier momento desde **Ajustes**.
- **Calculadora sin cuentas a mano:** Ingresás la glucemia actual, tocás tus comidas frecuentes (con tamaño *Chica / Normal / Abundante*) y opcionalmente activás el modo *Voy a caminar / entrenar*.
- **Protecciones de seguridad:**
  - Alerta de hipoglucemia (`0 U`) si la glucemia está por debajo del mínimo del rango normal.
  - Freno anti-error de tipeo (`< 20` o `> 600 mg/dL`).
  - Cálculo y descuento de **insulina activa (IOB)** para evitar apilamiento de dosis recientes.
  - Aviso cuando una dosis supera el tope máximo configurado.
- **Avatar interactivo del monito:** Expresiones animadas y mensajes cálidos en español (preparado para incorporar audios pregrabados con voz real en la Fase 2).
- **Check diario de insulina lenta (basal)**, catálogo editable de **Mis comidas** e **Historial local automático**.

---

## 📄 Documentación del Proyecto

- [**PLAN_PROYECTO.md**](./PLAN_PROYECTO.md) — Qué se va a hacer: arquitectura, reglas de cálculo, protecciones de seguridad y roadmap por fases.
- [**ESTADO_AVANCE.md**](./ESTADO_AVANCE.md) — Qué ya está hecho en esta versión y qué falta para las próximas iteraciones.

---

## 🛠️ Requisitos y Cómo Ejecutar

- **Android Studio** (con JDK moderno / JBR incluido)
- **Android SDK 37** (`minSdk 26`)
- **Gradle 9.6.0** (incluido mediante wrapper)

### Abrir en Android Studio
1. Cloná el repositorio y abrilo en Android Studio.
2. Esperá a que finalice Gradle Sync y ejecutá la app en un emulador o teléfono Android.

### Compilar y correr tests desde terminal (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

El APK de prueba se genera en `app/build/outputs/apk/debug/app-debug.apk`.

---

> **⚠️ Aviso de uso responsable:** MonoGluco es una herramienta personal de apoyo pensada para evitar cálculos manuales cotidianos. No constituye un dispositivo médico certificado ni reemplaza la indicación de un profesional de la salud. Configurá siempre los parámetros según lo indicado por tu diabetólogo.
