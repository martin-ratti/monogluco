# Actualizaciones automáticas de MonoGluco con GitHub Releases

MonoGluco incluye un actualizador **no bloqueante** que consulta **solo cuando hay Wi-Fi** (en segundo plano, al abrir la app). Si no hay conexión o estás con datos móviles, la app abre y funciona **100% offline** sin esperar ni mostrar errores.

Ningún dato de glucosa, comidas o historial sale nunca del teléfono.

---

## 1. Generar la clave de firma fija (`keystore`) — *una sola vez*

Para que Android permita instalar cada versión nueva **encima de la anterior sin borrar datos**, todos los APKs deben firmarse con la misma clave digital.

En PowerShell (Windows), corré (guardala **fuera** del repo, por ejemplo en tu carpeta personal):

```powershell
keytool -genkeypair -v `
  -keystore "$HOME\monogluco-release.keystore" `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -alias monogluco
```

> **Importante:** No subas nunca el archivo `.keystore` a GitHub ni lo compartas. Guardá una copia de seguridad en un lugar seguro (ej. Google Drive privado o gestor de contraseñas) junto con la contraseña y el alias.

---

## 2. Cargar los 4 Secrets en GitHub

Primero copiá el keystore convertido a Base64 al portapapeles desde PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\monogluco-release.keystore")) | Set-Clipboard
```

Después entrá a tu repo en GitHub → **Settings → Secrets and variables → Actions → New repository secret** y creá estos 4 secrets:

| Nombre del secret | Valor |
|---|---|
| `MONOGLUCO_KEYSTORE_BASE64` | Pegá lo que copiaste al portapapeles |
| `MONOGLUCO_KEYSTORE_PASSWORD` | La contraseña del keystore que elegiste |
| `MONOGLUCO_KEY_ALIAS` | `monogluco` (o el alias que usaste) |
| `MONOGLUCO_KEY_PASSWORD` | La contraseña de la clave (si pusiste la misma, repetila) |

---

## 3. Cómo publicar una versión nueva

1. Subí `versionCode` (+1) y `versionName` en `app/build.gradle.kts`.
   - Ejemplo actual: `versionCode = 6`, `versionName = "1.1.0"`.
   - Próxima prueba: `versionCode = 7`, `versionName = "1.1.1"`.
2. Hacé commit y push a `main`.
3. Creá y subí el tag de versión:
   ```powershell
   git tag v1.1.0
   git push origin v1.1.0
   ```
4. GitHub Actions (`Release APK`) corre los tests, compila el APK firmado, calcula su `SHA-256`, genera `update-manifest.json` y publica ambos archivos en **GitHub Releases**.

---

## 4. Cómo probarlo primero en tu celular

1. Publicá `v1.1.0` siguiendo el paso 3.
2. Descargá `MonoGluco-v1.1.0.apk` desde la pestaña **Releases** de GitHub e instalalo en tu celular.
   - Si antes tenías una versión `debug` instalada, primero exportá tu respaldo en **Ajustes → Copia de seguridad local → Exportar**, desinstalá la vieja, instalá la nueva firmada e importá el `.json`.
3. Después hacé un pequeño cambio (o simplemente subí `versionCode = 7` y `versionName = "1.1.1"`), hacé commit/push y subí el tag `v1.1.1`.
4. Esperá a que termine GitHub Actions.
5. Abrí MonoGluco en tu celular **con Wi-Fi**:
   - Va a aparecer el banner rosa *"Nueva versión v1.1.1 disponible"*.
   - Podés tocar **Ver → Actualizar ahora**, **Más tarde**, o **Saltar versión**.
   - La primera vez Android pide activar *"Permitir desde esta fuente"* (una sola vez). Al volver, instala encima sin perder ningún dato.

---

## 5. Pasar a tu novia (una única vez)

Cuando ya hayas verificado que en tu celular anda perfecto:

1. En el celular de ella: **Ajustes → Copia de seguridad local → Exportar** (guarda el `.json`).
2. Desinstalá la versión vieja (era `debug` con otra firma).
3. Instalá el APK `release` desde GitHub Releases.
4. Entrá a **Ajustes → Copia de seguridad local → Importar** y elegí el `.json`.

Listo: a partir de esa versión, nunca más necesitás pasarle un APK a mano.

---

## 6. Compilar un APK release firmado desde tu PC (opcional)

Si algún día querés compilarlo local, agregá estas líneas en `local.properties` (ignorado por Git):

```properties
MONOGLUCO_KEYSTORE_PATH=C:\\Users\\Marto\\monogluco-release.keystore
MONOGLUCO_KEYSTORE_PASSWORD=tu_password
MONOGLUCO_KEY_ALIAS=monogluco
MONOGLUCO_KEY_PASSWORD=tu_password
```

Y ejecutá:

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleRelease --no-daemon
```
