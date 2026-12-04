# SIGMA-SGM · Casos de prueba (entrega C4)

Ejecución: 04/12/2026, tercera ronda. Se repitieron todos los casos con la interfaz actual (menú en barra lateral, panel deslizable para la nueva solicitud, avisos flotantes y filtros que se aplican solos) y se agregaron los casos de la validación de Calidad con firma, los permisos del Técnico, el panel de Gerencia, los filtros de Usuarios, la paginación de la bitácora, las evidencias, el PDF y la eliminación de solicitudes.

Aplicación desplegada en Payara Server 7 (`http://localhost:8180/sgm/`) con `ant deploy` y PostgreSQL local (`sigma_sgm`), partiendo de la semilla limpia (`ant load-db`). Las pruebas se ejecutaron con un script de Playwright que maneja Google Chrome con un viewport de 1366×768; cada captura se tomó en el momento del resultado. Las capturas están en `docs/entrega/capturas/`.

Usuarios de la semilla (contraseña `Sigma2026!`): E1001 Gerencia, E1002 Jefe de Química Analítica, E1006 Jefa de Mineralogía, E1003 Encargado de mantenimiento, E1004 Calidad y E1005 Técnico. Durante las pruebas se dio de alta E1007 (CP-37).

Los casos se ejecutaron en el orden de la tabla, así que los folios, las posiciones en la fila y los conteos dependen de los casos anteriores. El folio es un UUID; en pantalla se muestran sus primeros 8 caracteres.

## Pruebas funcionales en navegador

### Seguridad, índice y activos

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-01 | Seguridad | Pantalla de inicio de sesión | Abrir `/sgm/login.xhtml` sin sesión | Formulario vacío con usuario y contraseña | Formulario vacío con el logo del SGM | Pasó | `01-login-vacio.png` |
| CP-02 | Seguridad | Login con credenciales incorrectas | E1001 / `ClaveIncorrecta` | Se rechaza con un mensaje y no entra | "Número de empleado/correo o contraseña incorrectos." Sigue en el login y se registra `LOGIN_FALLIDO` | Pasó | `02-login-error.png` |
| CP-03 | Seguridad | Login correcto de Gerencia con su panel | E1001 / `Sigma2026!` | Entra al panel de gerencia con indicadores y gráficas | "Bienvenido(a), Mtra. Laura Ríos Gutiérrez." Panel con 4 indicadores (activos operativos 44 %, 5 solicitudes abiertas, 1 esperando a Calidad, programa anual 54 %), dona de situación de los activos y barras por estado y por departamento | Pasó | `03-login-correcto-panel-gerencia.png` |
| CP-04 | Índice | El menú cambia según el rol | Login como E1005 (Técnico) | No aparecen Departamentos, Usuarios ni Bitácora, ni el panel de gerencia | Menú: Solicitudes, Calendario anual, Activos y Contacto. Sin indicadores de gerencia | Pasó | `04-indice-tecnico.png` |
| CP-05 | Activos | Lista de activos | E1003 abre Activos | Lista los 9 activos de la semilla con cobertura y estado; el filtro no tiene botón de aplicar | 9 filas con insignias de Calidad, Garantía y Póliza. El único botón del filtro es "Limpiar" | Pasó | `05-activos-lista.png` |
| CP-06 | Activos | Búsqueda que se aplica sola | Escribir `balanza` en el buscador | Al dejar de escribir queda solo QUI-BAL-01, sin recargar la página | 1 fila: QUI-BAL-01, Balanza analítica 0.1 mg | Pasó | `06-activos-busqueda-balanza.png` |
| CP-07 | Activos | Alta progresiva sin número de inventario ni de serie | Código `MSA-GEN-01`, "Planta generadora de emergencia", Equipo, MSA, marca Cummins; inventario y serie vacíos | Se guarda y la lista muestra "Sin inventario / Sin serie" | "Activo registrado: MSA-GEN-01 - Planta generadora de emergencia". La lista tiene 10 activos. El combo Estado ofrece solo Operativo, En reparación y Fuera de servicio | Pasó | `07-activo-alta-formulario.png`, `08-activo-alta-sin-inventario-ok.png` |
| CP-08 | Activos | Rechazo por código interno duplicado | Código `QUI-BAL-01` (ya existe) | Se rechaza sin guardar | "Ya existe un activo con el código interno QUI-BAL-01." | Pasó | `09-activo-codigo-duplicado-rechazo.png` |

### Solicitudes y validación de Calidad

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-09 | Solicitudes | Rechazo por garantía vigente con ejecutor interno | E1002, panel «Nueva solicitud»: MSA-COM-02 (garantía vigente), Correctivo, ejecutor Interno | Se rechaza y pide ejecutor externo o una excepción | "El activo tiene garantía vigente: debe atenderlo el proveedor (ejecutor EXTERNO). Solo Gerencia o el Encargado de mantenimiento pueden registrar una excepción." | Pasó | `10-solicitud-garantia-interno-rechazo.png` |
| CP-10 | Solicitudes | Nueva solicitud con folio y posición en la fila | E1002: QUI-BAL-01, Correctivo, prioridad Alta, Interno, descripción de la falla | Se asigna un folio UUID y se informa la posición en la fila | "Solicitud 7EB6738C registrada. Posición en la fila: 3." Folio completo `7eb6738c-fd96-40c3-8582-fa7fd42e1b8b` | Pasó | `11-solicitud-nueva-folio-posicion.png` |
| CP-11 | Solicitudes | Excepción de garantía registrada por el Encargado | E1003: MSA-COM-02, Interno, casilla de excepción marcada y motivo | Se acepta, el motivo queda visible y se registra en la bitácora | "Solicitud EC80D3F1 registrada. Posición en la fila: 7." Ejecutor Interno con excepción; bitácora `EXCEPCION_GARANTIA` | Pasó | `12-solicitud-excepcion-garantia-formulario.png`, `13-solicitud-excepcion-garantia-ok.png` |
| CP-12 | Solicitudes | Solicitudes abiertas | E1003 elige Estado = «Abiertas» | Se filtra al elegir, sin botón de aplicar; la etiqueta del filtro y el conteo cambian | 7 de 9 solicitudes, etiqueta «Estado: Abiertas ✕», ordenadas de la más reciente a la más antigua. La posición en la fila se muestra en el detalle de cada solicitud ("Posición en la fila: 3 de 7") | Pasó | `14-solicitudes-cola-posiciones.png` |
| CP-13 | Solicitudes | Combinar filtros que se aplican solos | Además, Prioridad = Alta | La tabla se actualiza sin recargar la página | 3 solicitudes; la URL no cambia y el único botón es "Limpiar" | Pasó | `15-solicitudes-filtro-automatico.png` |
| CP-14 | Solicitudes | Paso a EN_PROCESO bloquea un activo que impacta calidad | E1003: 7EB6738C → En proceso | La solicitud queda en proceso y QUI-BAL-01 queda BLOQUEADO | "Solicitud 7EB6738C ahora está en «En proceso». Estado del activo: Bloqueado (calidad)." En Activos, QUI-BAL-01 aparece como "Bloqueado (calidad)" | Pasó | `16-solicitud-en-proceso-activo-bloqueado.png`, `17-activos-balanza-bloqueada.png` |
| CP-15 | Solicitudes | Concluir sin describir el trabajo realizado | E1003: 7EB6738C → Concluido, trabajo vacío | Se rechaza | "Para concluir la solicitud describe el trabajo realizado." Sigue En proceso | Pasó | `18-solicitud-concluir-sin-trabajo-rechazo.png` |
| CP-16 | Calidad | Concluir sin la validación de Calidad | E1003: 7EB6738C → Concluido, con trabajo realizado | Se rechaza porque el activo impacta calidad y falta la validación | "Falta la validación de Calidad: el activo impacta calidad y Calidad debe aprobarlo antes de concluir." Sigue En proceso con la insignia "Pendiente de calidad" | Pasó | `19-solicitud-concluir-sin-validacion-calidad-rechazo.png` |
| CP-17 | Calidad | Validación de Calidad con firma dibujada | E1004 abre 7EB6738C → «Firmar validación», dibuja la firma con el mouse y escribe observaciones → «✓ Firmar» | Se guarda la firma con el nombre de quien valida, la fecha y un sello; la solicitud ya puede concluirse | Ventana con el recuadro para firmar y los botones «↺ Volver a intentar» y «✓ Firmar». "Validación de calidad firmada." El detalle muestra «✓ Validado por calidad», la imagen de la firma, "Q.F.B. Ana Martínez Cruz · 04/12/2026 12:10", las observaciones y el sello `5432 e53e 22f5 7d77`. Bitácora `VALIDACION_CALIDAD` | Pasó | `20-calidad-firma-modal.png`, `21-calidad-validada-con-firma.png` |
| CP-18 | Solicitudes | Concluir, ya validada, por el técnico asignado | E1003 asigna a E1005; E1005: Concluido con el trabajo realizado | Se concluye y el activo vuelve a OPERATIVO | "Técnico asignado: Téc. Miguel Hernández Pérez." Luego "Solicitud 7EB6738C ahora está en «Concluido». Estado del activo: Operativo." | Pasó | `22-solicitud-concluida-por-tecnico-ok.png` |
| CP-19 | Permisos | El Técnico solo ve lo que tiene asignado | E1005 abre Solicitudes, el detalle de una suya y `detalle.xhtml?id=7` (no asignada) | La tabla solo tiene sus 3 solicitudes, el detalle no muestra historial y la no asignada se rechaza | La tabla muestra 3 (7EB6738C, B9317CFB y 688FC950). El detalle de una suya no tiene historial. La no asignada regresa a la lista con "Solo puedes ver las solicitudes que tienes asignadas." y su PDF responde 403 | Pasó | `23-tecnico-solo-asignadas.png`, `24-tecnico-solicitud-no-asignada.png` |
| CP-20 | Solicitudes | Cambio de prioridad sin motivo | E1001: B9317CFB, Media → Alta, motivo vacío | Se rechaza | "El cambio de prioridad requiere un motivo." | Pasó | `25-prioridad-sin-motivo-rechazo.png` |
| CP-21 | Solicitudes | Cambio de prioridad por Gerencia con motivo | E1001: B9317CFB, Media → Alta, con motivo | Se cambia, se recalcula la fila y queda en la bitácora | "Prioridad cambiada a Alta. Nueva posición en la fila: 2." Bitácora `CAMBIO_PRIORIDAD`: "… cambió prioridad MEDIA → ALTA. Motivo: …" | Pasó | `26-prioridad-cambiada-gerencia-ok.png` |

### Calendario anual

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-22 | Calendario | Cuadrícula anual 2026 con la carga por mes | E1003 abre Calendario anual, 2026 | Muestra los activos por mes y marca septiembre como saturado | Aviso "⚠ Meses saturados: Septiembre (5)." y la carga de septiembre con 5 preventivos internos (umbral 4) | Pasó | `27-calendario-2026-carga-septiembre-saturado.png` |
| CP-23 | Calendario | Programar en un mes saturado | E1003, «+ Programar»: MSA-GEN-01, Preventivo, Interno, Septiembre | Se registra con una advertencia, sin bloquear | "Listo: se programó preventivo de MSA-GEN-01 … a Septiembre 2026." y "Se guardó, pero Septiembre está saturado: ya tenía 5 … y ahora son 6 (se satura con 4). Si se puede, muévelo a un mes con menos carga, por ejemplo Enero (0), Febrero (0) o Abril (0)." | Pasó | `28-calendario-advertencia-saturacion.png` |
| CP-24 | Calendario | Calibración antes del preventivo | E1003: QUI-BAL-01, Calibración, Externo, Marzo (su preventivo está en septiembre) | Se rechaza | "La calibración (Marzo) no puede programarse antes del mantenimiento preventivo (Septiembre) del mismo activo." | Pasó | `29-calendario-calibracion-antes-preventivo-rechazo.png` |
| CP-25 | Calendario | Marcar realizado con desfase y sin justificación | E1003: preventivo de MSA-GEN-01 (septiembre), mes real Octubre, justificación vacía | Se rechaza | "Se hizo en Octubre pero estaba programado en Septiembre: escribe por qué cambió de mes (justificación del desfase)." | Pasó | `30-calendario-realizado-sin-justificacion-rechazo.png` |
| CP-26 | Calendario | Marcar realizado con desfase y con justificación | Igual que CP-25, con justificación | Se marca realizado con el desfase | "Listo: preventivo de MSA-GEN-01 … realizado en Octubre (con desfase justificado)." En la BD: REALIZADO, mes 9 → 10 | Pasó | `31-calendario-realizado-con-justificacion-ok.png` |
| CP-27 | Calendario | Clic en una marca abre su solicitud | E1003: clic en la marca de PRE-TRI-01 (septiembre), que no tenía solicitud | Se crea la solicitud ligada a la marca y se abre su detalle | "Se creó la solicitud C230F5C6 para preventivo de PRE-TRI-01 - Trituradora de quijadas (Septiembre 2026)." La marca queda ligada a la solicitud (bitácora `LIGAR_SOLICITUD`) | Pasó | `32-calendario-marca-abre-solicitud.png` |

### Seguridad por rol y bitácora

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-28 | Seguridad | Bitácora con un rol sin permiso | E1005 abre `/vistas/auditoria/bitacora.xhtml` directamente | Página 403 | HTTP 403: "Acceso restringido. Tu rol no tiene permiso para abrir esta página…" | Pasó | `33-seguridad-bitacora-tecnico-403.png` |
| CP-29 | Seguridad | Departamentos para el Técnico | E1005 abre `/vistas/departamentos/lista.xhtml` directamente | Página 403 | HTTP 403 | Pasó | `34-seguridad-departamentos-tecnico-403.png` |
| CP-30 | Auditoría | Bitácora paginada vista por Calidad | E1004 abre Bitácora y pulsa «Siguiente ›» | Eventos de las pruebas en páginas de 25, sin recargar la página | "1–25 de 35 registros · Página 1 de 2" y luego "26–35 de 35 registros · Página 2 de 2". Acciones registradas: ALTA, ASIGNAR_TECNICO, BLOQUEO_CALIDAD, CAMBIO_ESTADO, CAMBIO_PRIORIDAD, DESBLOQUEO_CALIDAD, EXCEPCION_GARANTIA, LIGAR_SOLICITUD, LOGIN, LOGIN_FALLIDO, MARCAR_REALIZADO, PROGRAMAR y VALIDACION_CALIDAD | Pasó | `35-bitacora-calidad-eventos.png`, `36-bitacora-pagina-siguiente.png` |
| CP-31 | Base de datos | La bitácora es inmutable | En psql: `UPDATE`, `DELETE` y `TRUNCATE` sobre `bitacora_auditoria` (script `bitacora-inmutable.sql`, al final de las pruebas) | Las tres sentencias se rechazan y el registro sigue intacto | `ERROR: La bitácora de auditoría es inmutable: no se permite UPDATE/DELETE/TRUNCATE sobre bitacora_auditoria` (trigger `fn_bitacora_inmutable`). El registro 57 no cambió | Pasó | `37-bitacora-inmutable-psql.png` (salida en `bitacora-inmutable-salida.txt`) |

### Usuarios y «Mi contraseña»

Acceso: la ruta `/vistas/usuarios/` solo la abre **Gerencia** (`AuthFilter`), el enlace del menú solo se muestra a Gerencia y `UsuarioService` exige el rol en cada operación. «Mi contraseña» la puede usar cualquier usuario con sesión.

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-32 | Usuarios | Lista de usuarios vista por Gerencia | E1001 abre Usuarios | Lista a los usuarios con número de empleado, nombre, correo, rol, departamento y situación | Los 6 usuarios de la semilla, con filtros arriba y el formulario de alta | Pasó | `38-usuarios-lista-gerencia.png` |
| CP-33 | Usuarios | Filtros que se aplican solos | Rol = Jefe de departamento; luego escribir `E1006`; luego «Limpiar filtros» | La tabla se filtra al elegir o escribir, sin botón de aplicar | Rol: 2 usuarios. Con `E1006`: 1. «Limpiar filtros» regresa a los 6 | Pasó | `39-usuarios-filtros-automaticos.png` |
| CP-34 | Usuarios | Copiar un correo con un clic | Clic en `calidad@sigma.local` | El correo queda en el portapapeles y se avisa | El portapapeles contiene `calidad@sigma.local` y junto al correo aparece «✓ Copiado» | Pasó | `40-usuarios-copiar-correo.png` |
| CP-35 | Usuarios | Alta con número de empleado duplicado | No. empleado `E1003` | Se rechaza sin guardar | "Ya existe un usuario con el número de empleado E1003." | Pasó | `41-usuario-numero-duplicado-rechazo.png` |
| CP-36 | Usuarios | Alta con confirmación de contraseña distinta | `E1007`, `Tecnico2026!` / `Tecnico2027!` | Se rechaza | "La contraseña y su confirmación no coinciden." | Pasó | `42-usuario-confirmacion-distinta-rechazo.png` |
| CP-37 | Usuarios | Alta correcta | `E1007`, "Ing. Patricia Luna Ortiz", `patricia.luna@sigma.local`, Técnico, MSA, `Tecnico2026!` dos veces | Se guarda y aparece en la lista | "Usuario E1007 registrado. Ya puede iniciar sesión." La lista tiene 7 usuarios | Pasó | `43-usuario-alta-formulario.png`, `44-usuario-alta-ok.png` |
| CP-38 | Usuarios | Edición de un usuario | Editar E1007: Jefe de departamento, Preparación de Muestras | Se guarda; el número de empleado no se puede cambiar | "Usuario E1007 actualizado." El formulario no tiene campo de número de empleado | Pasó | `45-usuario-edicion-formulario.png`, `46-usuario-edicion-ok.png` |
| CP-39 | Usuarios | Desactivar impide el login | Desactivar E1007; login E1007 / `Tecnico2026!` | Queda Inactivo y no entra | "Usuario E1007 desactivado." El login se rechaza con "Número de empleado/correo o contraseña incorrectos." | Pasó | `47-usuario-desactivado.png`, `48-usuario-inactivo-login-rechazado.png` |
| CP-40 | Usuarios | Reactivar y entrar con el correo | Activar E1007; login `patricia.luna@sigma.local` / `Tecnico2026!` | Entra con el rol y departamento editados | "Usuario E1007 activado." "Bienvenido(a), Ing. Patricia Luna Ortiz." La barra lateral dice Jefe de departamento · Laboratorio de Preparación de Muestras | Pasó | `49-usuario-reactivado-login-con-correo-ok.png` |
| CP-41 | Mi contraseña | Contraseña actual incorrecta | E1007: actual `ClaveEquivocada1` | Se rechaza | "La contraseña actual no es correcta." | Pasó | `50-contrasena-actual-incorrecta-rechazo.png` |
| CP-42 | Mi contraseña | Confirmación distinta | E1007: nueva `Laboratorio2026!`, confirmación `Laboratorio2027!` | Se rechaza | "La contraseña y su confirmación no coinciden." | Pasó | `51-contrasena-confirmacion-distinta-rechazo.png` |
| CP-43 | Mi contraseña | Cambio correcto y login con la nueva | E1007: `Tecnico2026!` → `Preparacion2026!`; login con la anterior y con la nueva | La anterior deja de servir y la nueva entra | "Tu contraseña se cambió. Úsala la próxima vez que inicies sesión." Con la anterior: rechazado. Con la nueva: "Bienvenido(a), Ing. Patricia Luna Ortiz." | Pasó | `52-contrasena-cambiada-ok.png`, `53-login-con-contrasena-nueva-ok.png` |
| CP-44 | Usuarios | Gerencia no puede quitarse su propio rol | E1001 → Editar E1001, rol Calidad | Se rechaza | "No puedes quitarte a ti mismo el rol de Gerencia." El rol sigue en GERENCIA | Pasó | `54-usuario-quitarse-gerencia-rechazo.png` |
| CP-45 | Usuarios | Gerencia restablece una contraseña | Editar E1007 → Restablecer `Restablecida2026` | Se cambia la contraseña | "Contraseña de E1007 restablecida." E1007 entra con `Restablecida2026` | Pasó | `55-usuario-contrasena-restablecida-gerencia.png` |
| CP-46 | Seguridad | Usuarios con un rol sin permiso | E1003 abre `/vistas/usuarios/lista.xhtml` directamente | Página 403 | HTTP 403 | Pasó | `56-usuarios-encargado-403.png` |

### Departamentos, activo bloqueado, evidencias, eliminación y PDF

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-47 | Departamentos | Editar el nombre de un departamento | E1003 → "Editar" en PRE; nombre "Laboratorio de Preparación y Molienda de Muestras" | La clave no se puede cambiar y se guarda el nombre | Clave `PRE` deshabilitada. "Departamento PRE actualizado." | Pasó | `57-departamento-edicion-formulario.png`, `58-departamento-edicion-ok.png` |
| CP-48 | Activos | El bloqueo por calidad no se cambia a mano | E1003 → Editar QUI-ICP-01 (Bloqueado por su solicitud en proceso) → Guardar | El estado se muestra como texto, sin combo, y sigue Bloqueado | Sin combo de estado. "Activo actualizado: QUI-ICP-01 - Espectrómetro de emisión óptica ICP-OES" y sigue BLOQUEADO | Pasó | `59-activo-bloqueado-formulario.png`, `60-activo-bloqueado-guardado-sigue-bloqueado.png` |
| CP-49 | Solicitudes | El solicitante solo puede cancelar | E1002 (solicitante) abre AA0F01CC en Pendiente | "Cambiar estado" solo ofrece Cancelado | Opciones: "Selecciona…" y "Cancelado". Para la captura se desplegó la lista con JavaScript (`size`), sin cambiar datos | Pasó | `61-solicitante-solo-cancelar.png` |
| CP-50 | Evidencias | Subir una foto a la solicitud | E1003 en 3376EE20 → Agregar fotos (PNG de 14 KB) → «Subir fotos» | La foto se guarda con su huella SHA-256 y aparece en la galería | "Se agregó 1 foto." En la BD: tipo FOTO, 14353 bytes, SHA-256 de 64 caracteres; bitácora `SUBIR_EVIDENCIA` | Pasó | `62-solicitud-evidencia-foto.png` |
| CP-51 | Solicitudes | Eliminar una solicitud con confirmación | E1003 → Eliminar EC80D3F1 → «Sí, eliminar» | Pide confirmación y luego la elimina | Ventana de confirmación con «No, conservarla» y «Sí, eliminar». "Solicitud EC80D3F1 eliminada." Ya no existe en la BD; bitácora `ELIMINAR` | Pasó | `63-solicitud-eliminar-confirmacion.png`, `64-solicitud-eliminada.png` |
| CP-52 | Solicitudes | PDF de la solicitud con la firma de Calidad | Abrir `/sgm/solicitud-pdf?id=` de 7EB6738C | PDF con datos, activo, historial, evidencias y firmas; la de Calidad con su trazo | HTTP 200, `application/pdf`, 2 páginas. El bloque de Calidad muestra la firma dibujada, "Q.F.B. Ana Martínez Cruz" y "Firmado digitalmente el 04/12/2026 12:10 · 5432 e53e 22f5 7d77" | Pasó | `65-solicitud-pdf-con-firma-calidad.png` |
| CP-53 | Barra lateral | «Mi contraseña» al pie del menú | E1001 con sesión | Junto a "Cerrar sesión" se lee el botón "Mi contraseña" | Texto blanco sobre el fondo vino de la barra, enlace a `/vistas/cuenta/contrasena.xhtml` | Pasó | `66-barra-lateral-mi-contrasena.png` |

**Resumen:** 53 casos ejecutados. Pasaron 53 y fallaron 0.

### Observaciones (no son fallas)

- La carga de septiembre cuenta el mes programado, no el real: el preventivo de MSA-GEN-01 sigue contando en septiembre aunque se realizó en octubre.
- Un Jefe de departamento puede crear solicitudes para activos de otros departamentos (E1002 sobre MSA-COM-02). La SPEC no lo restringe.
- Guardar un activo sin cambios registra un evento `EDICION` en la bitácora (CP-48).
- Restablecer la contraseña de un usuario o desactivarlo no cierra las sesiones que ya tenga abiertas; el efecto se ve en el siguiente inicio de sesión.
- El Técnico no ve las solicitudes que él mismo registró mientras no se le asignen.

## Pruebas unitarias (JUnit 5)

Comando: `ant test`. Salida completa en `junit-salida.txt` y captura en `capturas/00-junit.png`.

Resultado: **84 tests encontrados, 84 exitosos, 0 fallidos y 0 omitidos** (18 contenedores). BUILD SUCCESSFUL.

### `sgm.solicitudes.negocio.SolicitudReglasTest`: Transiciones, bloqueo de calidad, prioridad y permisos (24)
- transicionesValidas (7 casos parametrizados) y transicionesInvalidas (6 casos parametrizados)
- Los estados finales no tienen salida
- Concluir exige trabajo realizado
- Activo que impacta calidad: EN_PROCESO bloquea, CONCLUIDO/CANCELADO libera
- Activo que no impacta calidad no cambia de estado
- Se libera aunque le hayan quitado la marca de calidad mientras estaba bloqueado
- No se libera el activo si otra solicitud suya sigue en curso
- Solo Gerencia cambia prioridad, con motivo y a un valor distinto
- Editar: solo Pendiente, y solo el solicitante o un gestor
- Eliminar: solo Gerencia y el Encargado de mantenimiento
- El Técnico solo ve las solicitudes que tiene asignadas; los demás roles ven todas
- El Técnico no ve el historial de la solicitud

### `sgm.solicitudes.negocio.CalidadReglasTest`: Validación de Calidad con firma (6)
- Permisos por rol, estado y validación previa
- Requiere validación antes de concluir
- El sello es determinista y cambia si cambia cualquier dato
- Decodifica un PNG válido y rechaza firmas vacías o inválidas
- Sello corto agrupado

### `sgm.solicitudes.negocio.SolicitudPdfTest`: PDF de la solicitud (7)
- Genera un PDF con encabezado, datos, activo, historial, evidencias y firmas
- Incluye la firma digital de Calidad y dibuja su imagen
- Sin historial, evidencias, técnico ni logo también se genera
- Para el Técnico sale sin la sección de historial
- Un historial largo ocupa varias páginas numeradas; los caracteres fuera de Cp1252 no se pierden

### `sgm.solicitudes.negocio.EvidenciaReglasTest`: Evidencias fotográficas (5)
- Reconoce JPG, PNG y WEBP por su contenido; rechaza archivos vacíos, que no son foto o de más de 10 MB
- Quién sube y quién quita fotos; tamaño legible

### `sgm.calendario.negocio.CalendarioReglasTest`: Calendario anual (12)
- Carga por mes (solo preventivos internos), saturación a partir de 4 y advertencia que sugiere meses con menos carga
- La calibración no puede ir antes del preventivo; el desfase exige justificación; no se marca realizado un mes que no llega
- Permisos de edición por rol y departamento; fecha programada dentro del año; mover de mes conserva el día

### `sgm.comun.negocio.PanelReglasTest`: Panel de Gerencia (3)
- Situación de cada activo, porcentajes redondeados y la dona con `conic-gradient`

### `sgm.comun.negocio.UsuarioReglasTest`: Alta y filtros de usuarios (6)
- Contraseña y correo válidos; búsqueda sin acentos ni mayúsculas y por número de empleado; filtros combinados de departamento, rol y situación

### Otras clases
- `GarantiaReglasTest` (5), `ActivoServiceTest` (2), `AuthFilterTest` (5, incluye Departamentos para todos menos el Técnico), `FilaReglasTest` (3), `SeguridadTest` (3, PBKDF2) y `FolioReglasTest` (3, folio UUID y su forma corta).
