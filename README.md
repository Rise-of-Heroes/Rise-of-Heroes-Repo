# Rise-of-Heroes-Repo
¡Adéntrate en el universo de Boku no Hero Academia en Minecraft! Despierta poderosos Dones (Quirks), conviértete en héroe o villano, entrena tus habilidades, enfrenta enemigos y supera tus límites. ¡Forja tu propio camino y alcanza el PLUS ULTRA!

# 🦸 Beyond Plus Ultra – Rise of Heroes

**Beyond Plus Ultra** es un mod de Minecraft que busca ampliar la experiencia de juego incorporando mecánicas inspiradas en universos de superhéroes, con énfasis en habilidades especiales, progresión del personaje y combate.

El proyecto está desarrollado con Java y NeoForge para Minecraft 1.21.1.

## 📌 Información del proyecto

| Característica | Versión / Detalle |
|---|---|
| Nombre | Beyond Plus Ultra |
| ID del mod | `rise_of_heroes` |
| Versión | 0.1.0 |
| Minecraft | 1.21.1 |
| Mod Loader | NeoForge |
| NeoForge | 21.1.233 |
| Java | 21 |
| Lenguaje | Java |

## ✨ Características

- **Sistema de habilidades:** permite utilizar habilidades especiales mediante teclas configuradas.
- **Controles personalizados:** teclas Z, X y C para activar habilidades.
- **Sistema de niveles:** progresión del personaje mediante experiencia.
- **Sistema de energía:** administración de energía para utilizar habilidades.
- **Puntos de habilidad:** permite gestionar la progresión de las habilidades.
- **HUD personalizado:** visualización de información del personaje, nivel, energía y experiencia.

> El proyecto se encuentra en desarrollo. Las características pueden cambiar o ampliarse en futuras versiones.

## 🎮 Controles

| Tecla | Acción |
|---|---|
| Z | Activar habilidad 1 |
| X | Activar habilidad 2 |
| C | Activar habilidad 3 |

## 🛠️ Tecnologías utilizadas

- Java 21
- Minecraft 1.21.1
- NeoForge 21.1.233
- Gradle
- IntelliJ IDEA

## 📥 Instalación para desarrollo

### Requisitos

Antes de comenzar, necesitas:

- Java Development Kit (JDK) 21.
- Git.
- IntelliJ IDEA (recomendado).
- Conexión a Internet para descargar dependencias.

### Clonar el repositorio

```bash
git clone URL_DEL_REPOSITORIO
```

Entra en la carpeta:

```bash
cd Rise-of-Heroes-Repo
```

### Ejecutar el proyecto

En Windows PowerShell:

```powershell
.\gradlew runClient
```

En Linux:

```bash
./gradlew runClient
```

### Compilar el mod

Windows:

```powershell
.\gradlew build
```

Linux:

```bash
./gradlew build
```

El archivo `.jar` generado estará dentro de:

```text
build/libs/
```

## 📁 Estructura del proyecto

```text
Rise-of-Heroes-Repo/
│
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── plusultra/
│       │           ├── PlusUltra.java
│       │           └── client/
│       │               └── PlusUltraClient.java
│       │
│       └── resources/
│           └── META-INF/
│               └── neoforge.mods.toml
│
├── build.gradle
├── settings.gradle
├── gradle/
├── gradlew
├── gradlew.bat
└── README.md
```

*La estructura puede variar a medida que se incorporen nuevos sistemas y funcionalidades.*

## 🚧 Estado del desarrollo

<badge color="success">En desarrollo</badge>

Actualmente el proyecto se encuentra en una etapa inicial de desarrollo (versión 0.1.0).

Próximas implementaciones previstas:

- [ ] Ampliar el sistema de habilidades.
- [ ] Incorporar nuevas habilidades especiales.
- [ ] Mejorar el sistema de niveles y experiencia.
- [ ] Implementar progresión de personajes.
- [ ] Incorporar efectos visuales y animaciones.
- [ ] Mejorar la interfaz HUD.
- [ ] Balancear las habilidades y el consumo de energía.

## 🤝 Contribuciones

Las contribuciones, sugerencias y reportes de errores son bienvenidos.

Si deseas colaborar:

1. Realiza un Fork del repositorio.
2. Crea una rama para tu modificación.
3. Realiza tus cambios.
4. Envía un Pull Request explicando las modificaciones.

## 📄 Licencia

La licencia del proyecto debe definirse antes de permitir la redistribución o modificación bajo condiciones específicas.

---

**Beyond Plus Ultra – Rise of Heroes**

*Go beyond. Become a hero. Plus Ultra!*
