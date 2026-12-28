<p align="center">
  <a href="https://git.retucio.me/ret/sputnik/src/branch/master/README.md"><img src="https://img.shields.io/badge/lang-Español-yellow.svg" alt="español"></a>
  <a href="https://git.retucio.me/ret/sputnik/src/branch/master/README.en.md"><img src="https://img.shields.io/badge/lang-English-blue.svg" alt="english"></a>
</p>

# jenny's mod 2 100% real

> mod para Minecraft Fabric 26.3 que añade algunas cosas "QOL", mayormente relacionadas a la cámara.

## instalación

### para gente normal:
1. ir a [lanzamientos](https://git.retucio.me/ret/sputnik/releases)
2. seleccionar la versión más reciente
3. descargar el .jar
4. moverlo a tu directorio de mods (probablemente `%appdata%/.minecraft/mods`)

asegúrate de tener una version de Minecraft y Fabric compatibles con el mod (MC `26.3`; Fabric `0.19.5`)
es posible que haya problemas al usarlo junto a otros mods, especialmente junto a otros clientes, pues pueden conflictar entre ellos.

### para frikis de 200 de iq
1. clona el respositorio (`git clone https://git.retucio.me/ret/sputnik`)
2. entra al directorio del repositorio (`cd sputnik`)
3. `gradlew build` para Windows (ew) o `chmod +x gradlew` + `./gradlew build` para Unix-likes (Linux & Mac)
4. el resultado estará en `/build/libs/sputnik-X.X.jar`

## uso

`shift derecho` por defecto para abrir la interfaz

`insertar` por defecto para abrir el editor del hud

`$` como prefijo por defecto para comandos (se autocompletan)

algunos módulos tienen teclas asignadas por defecto, asígnales `ESC` para desactivar sus atajos de teclado

## interfaz

- clic izquierdo para activar / desactivar módulos
- clic derecho para abrir sus ajustes
- clic izquierdo + arrastrar para mover paneles
- clic derecho en la cabeza del marco para expandirlo / contraerlo o para cerrarlo
- clic izquierdo sobre ajustes para modificarlos
- shift + clic derecho sobre ajustes para restablecerlos
- posiciona el puntero del ratón sobre un módulo o ajuste para leer su descripción

## capturas

<img src="screenshots/automine.png" alt="auto minado">
<img src="screenshots/blockesp.png" alt="resaltado de bloques + superposición de luz">
<img src="screenshots/camtweaks.png" alt="perspectiva plus">
<img src="screenshots/chatplus.png" alt="chatplus + nametags + capturas">
<img src="screenshots/clickgui.png" alt="interfaz">
<img src="screenshots/freecam.png" alt="cámara libre + trazos">
<img src="screenshots/hudeditor.png" alt="editor de HUD">
<img src="screenshots/itemphysics.png" alt="físicas de items">
<img src="screenshots/lsd.png" alt="LSD">
<img src="screenshots/macros.png" alt="macros">
<img src="screenshots/trajectories.png" alt="trayectorias">

## contribuciones

sí por favor

## licencia

[licencia CC0](LICENSE)

## descargo de responsabilidad

me importa una puta mierda lo que pase al usar este mod en servers donde es baneable y así.

## dependencias

- [fabric api](https://modrinth.com/mod/fabric-api/)

## notas

este mod tiene MUCHOS bugs. empecé este proyecto cuando tenía 14 años y no sabía una mierda de programar. el código es un puto desastre y me niego a arreglarlo. puede que en un futuro reescriba el mod o algo. no sé.