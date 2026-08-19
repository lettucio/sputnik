# v5.7

## novedades

actualización a gradle 9.7.0

interfaz reorganizada en pestañas: módulos, hud, perfiles y macros

perfiles de configuración: guarda varias configs con nombre y cambia entre ellas sin reiniciar

macros: asigna una tecla a una lista de comandos o mensajes

### adiciones

#### módulos nuevos:

- cancelador de paquetes: evita que se envíen o reciban ciertos paquetes 

#### comandos nuevos:

- `$?`: muestra los comandos disponibles y los describe
- `$perfil`: gestiona los perfiles de configuración
- `$macro`: gestiona las macros

### arreglos / mejoras

- las rotaciones de los módulos se reparten por prioridad en vez de pisarse entre ellas
- el editor del hud ya es una pestaña más de la interfaz, además de su propia pantalla

## problemas reconocidos

- lo de siempre.
