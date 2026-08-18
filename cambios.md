# v5.5

## novedades

### adiciones

#### módulos nuevos:

- autoataque: mantén el botón de ataque pulsado para atacar automáticamente

#### comandos nuevos:

### arreglos / mejoras

- arreglado el guardado al cerrar el juego: petaba antes de escribir nada, así que se perdía
  todo lo cambiado desde el último autoguardado y al volver a entrar salían los ajustes por defecto
- el autoguardado cuenta desde el último guardado y no desde el último cambio, que tocando
  ajustes seguido no llegaba a guardar nunca
- guardando dos veces seguidas ya no se descarta la segunda (era la más reciente)
- las teclas de los módulos ya no se pisan entre ellas al cargar la config.
- si algo falla al aplicar los ajustes ya no se queda el mod entero sin guardar
- las listas (entidades, ítems, bloques...) se traducen al idioma del juego en vez de salir
  siempre en inglés, y se guardan por nombre interno para que no dependan del idioma
- traducidos los títulos de los marcos, las descripciones de los módulos y los mensajes del
  arranque, que salían en español o directamente como la clave de traducción
- añadidas las traducciones que faltaban del autoataque

## problemas reconocidos

- lo de siempre.
