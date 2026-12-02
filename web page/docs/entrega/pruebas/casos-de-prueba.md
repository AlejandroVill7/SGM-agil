# SIGMA-SGM · Casos de prueba (entrega C4)

Ejecución: 02/12/2026 (segunda ronda, con el front rediseñado y el módulo de Usuarios). Después de corregir BUG-01 (commit 77647e6) se volvió a cargar la semilla y se rehicieron todas las capturas con sesión, de la 03 a la 52, con un script que maneja Chrome por CDP (viewport de 1366×768). Las capturas 00, 01, 02 y 28 son de la primera pasada de esta ronda, porque no muestran el encabezado con sesión. Aplicación desplegada en Payara Server 7 (`http://localhost:8180/sgm/`) con `ant deploy`, PostgreSQL local (`sigma_sgm`), partiendo de la semilla limpia (`ant load-db`). Navegador: Google Chrome con viewport de 1366×768; las capturas de página completa se tomaron cuando el resultado quedaba abajo. Las capturas están en `docs/entrega/capturas/`.

Usuarios de la semilla (contraseña `Sigma2026!`): E1001 Gerencia, E1002 Jefe de Química Analítica, E1006 Jefa de Mineralogía, E1003 Encargado de mantenimiento, E1004 Calidad, E1005 Técnico. Durante las pruebas se dio de alta E1007 (CP-29).

Los casos se ejecutaron en el orden de la tabla, así que los folios y las posiciones en la fila dependen de los casos anteriores. CP-40 se ejecutó entre CP-13 y CP-14, mientras la balanza estaba bloqueada.

## Pruebas funcionales en navegador

### Seguridad, activos, solicitudes, calendario y bitácora (casos de la primera ronda, repetidos con el diseño nuevo)

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-01 | Seguridad | Pantalla de inicio de sesión | Abrir `/sgm/login.xhtml` sin sesión | Formulario vacío con usuario y contraseña | Formulario vacío con el logo del SGM y los usuarios de prueba al pie (ahora incluye E1006) | Pasó | `01-login-vacio.png` |
| CP-02 | Seguridad | Login con credenciales incorrectas | E1001 / `ClaveIncorrecta` | Se rechaza con un mensaje de error y no entra | "Número de empleado/correo o contraseña incorrectos." Queda en el login y se registra `LOGIN_FALLIDO` en la bitácora | Pasó | `02-login-error.png` |
| CP-03 | Seguridad | Login correcto | E1001 / `Sigma2026!` | Entra al índice de módulos | "Bienvenido(a), Mtra. Laura Ríos Gutiérrez." Muestra el índice con 7 tarjetas (ahora incluye Usuarios) y el resumen por estado | Pasó | `03-login-correcto-indice-gerencia.png` |
| CP-04 | Índice | Las tarjetas y el menú cambian según el rol | Login como E1005 (Técnico) | No aparecen Usuarios ni Bitácora; sí aparecen Activos, Solicitudes, Nueva solicitud, Calendario y Departamentos | 5 tarjetas, sin Usuarios ni Bitácora en las tarjetas ni en el menú. Gerencia tiene 7 (CP-03) | Pasó | `04-indice-tecnico.png` (comparar con `03-…`) |
| CP-05 | Activos | Lista de activos | E1003 abre Activos | Lista los 9 activos de la semilla con su cobertura y estado | "9 activo(s) encontrados." con insignias de Calidad, Garantía y Póliza | Pasó | `05-activos-lista.png` |
| CP-06 | Activos | Búsqueda por texto | Buscar = `balanza` | Solo aparece QUI-BAL-01 | "1 activo(s) encontrados.": QUI-BAL-01, Balanza analítica 0.1 mg | Pasó | `06-activos-busqueda-balanza.png` |
| CP-07 | Activos | Alta progresiva sin número de inventario ni de serie | Código `MSA-GEN-01`, nombre "Planta generadora de emergencia", tipo Equipo, depto. MSA, marca Cummins; inventario y serie vacíos | Se guarda y la lista muestra "Sin inventario / Sin serie" | "Activo registrado: MSA-GEN-01 - Planta generadora de emergencia". La lista tiene 10 activos. El combo Estado ofrece solo Operativo, En reparación y Fuera de servicio | Pasó | `07-activo-alta-formulario.png`, `08-activo-alta-sin-inventario-ok.png` |
| CP-08 | Activos | Rechazo por código interno duplicado | Código `QUI-BAL-01` (ya existe) | Se rechaza sin guardar | "Ya existe un activo con el código interno QUI-BAL-01." | Pasó | `09-activo-codigo-duplicado-rechazo.png` |
| CP-09 | Solicitudes | Rechazo por garantía vigente con ejecutor interno | E1002: activo MSA-COM-02 (garantía vigente), ejecutor Interno | Se rechaza y pide ejecutor externo o una excepción | "El activo tiene garantía vigente: debe atenderlo el proveedor (ejecutor EXTERNO). Solo Gerencia o el Encargado de mantenimiento pueden registrar una excepción." | Pasó | `10-solicitud-garantia-interno-rechazo.png` |
| CP-10 | Solicitudes | Nueva solicitud correcta con folio y posición en la fila | E1002: QUI-BAL-01, Correctivo, prioridad Alta, Interno, descripción de la falla | Se asigna el folio consecutivo SM-2026-NNNN y se muestra la posición en la fila | "Solicitud SM-2026-0008 registrada. Posición en la fila: 3." El detalle muestra "Posición en la fila: 3 de 6" | Pasó | `11-solicitud-nueva-folio-posicion.png` |
| CP-11 | Solicitudes | Excepción de garantía registrada por el Encargado | E1003: MSA-COM-02, Interno, casilla de excepción marcada, motivo capturado | Se acepta, el motivo queda visible y se registra en la bitácora | "Solicitud SM-2026-0009 registrada. Posición en la fila: 7." El ejecutor dice "Interno (excepción de garantía: …)" y la bitácora registra `EXCEPCION_GARANTIA` | Pasó | `12-solicitud-excepcion-garantia-formulario.png`, `13-solicitud-excepcion-garantia-ok.png` |
| CP-12 | Solicitudes | Cola con posiciones | E1003 abre Solicitudes (solo abiertas) | Ordena por prioridad (Alta > Media > Baja) y después por folio, con columna Fila | 7 abiertas: 0002, 0004 y 0008 (Alta), luego 0003, 0005, 0007 y 0009 (Media), numeradas del 1 al 7 | Pasó | `14-solicitudes-cola-posiciones.png` |
| CP-13 | Solicitudes | Paso a EN_PROCESO bloquea un activo que impacta calidad | E1003: SM-2026-0008 → En proceso | La solicitud queda en proceso y QUI-BAL-01 queda BLOQUEADO | "Solicitud SM-2026-0008 ahora está en «En proceso». Estado del activo: Bloqueado (calidad)." En la lista de activos, QUI-BAL-01 aparece como "Bloqueado (calidad)" | Pasó | `15-solicitud-en-proceso-activo-bloqueado.png`, `16-activos-balanza-bloqueada.png` |
| CP-14 | Solicitudes | Concluir sin describir el trabajo realizado | E1003: SM-2026-0008 → Concluido con el trabajo realizado vacío | Se rechaza | "Para concluir la solicitud describe el trabajo realizado." Sigue En proceso | Pasó | `17-solicitud-concluir-sin-trabajo-rechazo.png` |
| CP-15 | Solicitudes | Concluir con descripción, por el técnico asignado | E1003 asigna al técnico E1005; E1005: Concluido con la descripción del trabajo | Se concluye y el activo vuelve a OPERATIVO | "Técnico asignado: Téc. Miguel Hernández Pérez." Luego "Solicitud SM-2026-0008 ahora está en «Concluido». Estado del activo: Operativo." Quedan la fecha de cierre y el trabajo realizado | Pasó | `18-solicitud-concluida-por-tecnico-ok.png` |
| CP-16 | Solicitudes | Cambio de prioridad sin motivo | E1001: SM-2026-0003, Media → Alta, motivo vacío | Se rechaza | "El cambio de prioridad requiere un motivo." | Pasó | `19-prioridad-sin-motivo-rechazo.png` |
| CP-17 | Solicitudes | Cambio de prioridad por Gerencia con motivo | E1001: SM-2026-0003, Media → Alta, con motivo | Se cambia, se recalcula la fila y queda en la bitácora con quién la cambió y de qué valor a cuál | "Prioridad cambiada a Alta. Nueva posición en fila: 2." Historial: `CAMBIO_PRIORIDAD` "… cambió prioridad MEDIA → ALTA. Motivo: …" | Pasó | `20-prioridad-cambiada-gerencia-ok.png` |
| CP-18 | Calendario | Cuadrícula anual 2026 con la carga por mes | E1003 abre Calendario anual, año 2026 | Muestra los activos por mes y la fila "Carga por mes", con septiembre saturado | La fila "Carga por mes" marca septiembre con 5 ⚠ (umbral 4) y aparece un aviso de meses saturados | Pasó | `21-calendario-2026-carga-septiembre-saturado.png` |
| CP-19 | Calendario | Programar en un mes saturado | E1003: MSA-GEN-01, Preventivo, Interno, Septiembre | Se registra con una advertencia de saturación, sin bloquear | "Se programó preventivo de MSA-GEN-01 … a Septiembre 2026." + "Atención: Septiembre ya tiene 5 mantenimientos preventivos internos (umbral 4). Se registró, pero conviene negociar otro mes…". Carga de septiembre: 6 | Pasó | `22-calendario-advertencia-saturacion.png` |
| CP-20 | Calendario | Calibración antes del preventivo | E1003: QUI-BAL-01, Calibración, Externo, Marzo (su preventivo está en septiembre) | Se rechaza | "La calibración (Marzo) no puede programarse antes del mantenimiento preventivo (Septiembre) del mismo activo." | Pasó | `23-calendario-calibracion-antes-preventivo-rechazo.png` |
| CP-21 | Calendario | Marcar realizado con desfase y sin justificación | E1003: preventivo de MSA-GEN-01 (programado en septiembre), mes real Octubre, justificación vacía | Se rechaza | "Se realizó en Octubre pero estaba programado en Septiembre: captura la justificación del desfase." | Pasó | `24-calendario-realizado-sin-justificacion-rechazo.png` |
| CP-22 | Calendario | Marcar realizado con desfase y con justificación | Igual que CP-21, con la justificación capturada | Se marca como realizado y la celda indica el desfase | "Preventivo de MSA-GEN-01 … marcado como realizado con desfase justificado." La celda muestra "P ✓ →Oct" | Pasó | `25-calendario-realizado-con-justificacion-ok.png` |
| CP-23 | Seguridad | Bitácora con un rol sin permiso | E1005 (Técnico) abre `/vistas/auditoria/bitacora.xhtml` directamente | Se niega el acceso con la página 403 | HTTP 403 y la página "Acceso restringido. Tu rol no tiene permiso para abrir esta página…". Sin sesión, la misma URL redirige al login (302) | Pasó | `26-seguridad-bitacora-tecnico-403.png` |
| CP-24 | Auditoría | Bitácora vista por Calidad | E1004 abre Bitácora | Lista los eventos generados durante las pruebas | 25 eventos en la captura (en la pasada posterior a 77647e6 no se repitió CP-02, así que no aparece LOGIN_FALLIDO; en la primera pasada sí apareció y fueron 26): LOGIN, ALTA (activo y solicitudes), EXCEPCION_GARANTIA, CAMBIO_ESTADO, BLOQUEO_CALIDAD, EDICION (activo, de CP-40), ASIGNAR_TECNICO, DESBLOQUEO_CALIDAD, CAMBIO_PRIORIDAD, PROGRAMAR y MARCAR_REALIZADO, con usuario y detalle | Pasó | `27-bitacora-calidad-eventos.png` |
| CP-25 | Base de datos | La bitácora es inmutable | En psql: `UPDATE`, `DELETE` y `TRUNCATE` sobre `bitacora_auditoria` (script `bitacora-inmutable.sql`) | Las tres sentencias se rechazan y el registro sigue intacto | `ERROR: La bitácora de auditoría es inmutable: no se permite UPDATE/DELETE/TRUNCATE sobre bitacora_auditoria` (trigger `fn_bitacora_inmutable`). El registro 26 no cambió | Pasó | `28-bitacora-inmutable-psql.png` (salida en `bitacora-inmutable-salida.txt`) |

### Módulo de Usuarios y «Mi contraseña»

Acceso: la ruta `/vistas/usuarios/` solo la abre **Gerencia** (`AuthFilter`), y el enlace del menú y la tarjeta del índice solo se muestran a Gerencia (`SesionBean.isPuedeAdministrarUsuarios`). Además, `UsuarioService` exige el rol Gerencia en cada operación. «Mi contraseña» (`/vistas/cuenta/contrasena.xhtml`) la puede usar cualquier usuario con sesión.

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-26 | Usuarios | Lista de usuarios vista por Gerencia | E1001 abre Usuarios | Lista a los usuarios con número de empleado, nombre, correo, rol, departamento, situación y acciones | Lista los 6 usuarios de la semilla ordenados por nombre, todos Activos. Cada uno tiene "Editar" y "Desactivar", excepto E1001, que solo tiene "Editar" (no puede desactivarse a sí misma) | Pasó | `29-usuarios-lista-gerencia.png` |
| CP-27 | Usuarios | Alta con número de empleado duplicado | E1001: No. empleado `E1003` (ya existe), resto de los datos válidos | Se rechaza sin guardar | "Ya existe un usuario con el número de empleado E1003." La lista sigue con 6 usuarios | Pasó | `30-usuario-numero-duplicado-rechazo.png` |
| CP-28 | Usuarios | Alta con confirmación de contraseña distinta | E1001: `E1007`, contraseña `Tecnico2026!`, confirmación `Tecnico2027!` | Se rechaza (`UsuarioReglas.validarContrasena`) | "La contraseña y su confirmación no coinciden." No se crea el usuario | Pasó | `31-usuario-confirmacion-distinta-rechazo.png` |
| CP-29 | Usuarios | Alta correcta | E1001: `E1007`, "Ing. Patricia Luna Ortiz", `patricia.luna@sigma.local`, rol Técnico, depto. MSA, contraseña `Tecnico2026!` dos veces | Se guarda y aparece en la lista como Activo | "Usuario E1007 registrado. Ya puede iniciar sesión." Aparece en la lista; bitácora `ALTA` sobre `usuarios` | Pasó | `32-usuario-alta-formulario.png`, `33-usuario-alta-ok.png` |
| CP-30 | Usuarios | Edición de un usuario | E1001 → Editar E1007: rol Jefe de departamento, depto. Preparación de Muestras | Se guarda; el número de empleado no se puede cambiar | El formulario muestra "Editar usuario E1007" sin campo de número de empleado. "Usuario E1007 actualizado." La lista muestra Jefe de departamento / Laboratorio de Preparación de Muestras; bitácora `EDICION` con "Técnico, MSA → Jefe de departamento, Preparación" | Pasó | `34-usuario-edicion-formulario.png`, `35-usuario-edicion-ok.png` |
| CP-31 | Usuarios | Desactivar un usuario impide su login | E1001 → Desactivar E1007; luego login E1007 / `Tecnico2026!` | Queda Inactivo y no puede entrar | "Usuario E1007 desactivado." Situación: Inactivo (acción cambia a "Activar"). El login se rechaza con "Número de empleado/correo o contraseña incorrectos." (`LOGIN_FALLIDO`) | Pasó | `36-usuario-desactivado.png`, `37-usuario-inactivo-login-rechazado.png` |
| CP-32 | Usuarios | Reactivar y entrar con el correo | E1001 → Activar E1007; login `patricia.luna@sigma.local` / `Tecnico2026!` | Vuelve a entrar; el encabezado muestra el rol y departamento editados | "Usuario E1007 activado." Login: "Bienvenido(a), Ing. Patricia Luna Ortiz." Encabezado: Jefe de departamento · Laboratorio de Preparación de Muestras | Pasó | `38-usuario-nuevo-reactivado-login-ok.png` |
| CP-33 | Seguridad | Usuarios con un rol sin permiso | E1003 (Encargado) abre `/vistas/usuarios/lista.xhtml` directamente | Se niega el acceso con la página 403; el menú no muestra Usuarios | HTTP 403 y "Acceso restringido…". Comprobado también por HTTP (primera pasada) para lista y `form.xhtml?id=2`: E1001 → 200; E1002, E1003, E1004, E1005 y E1006 → 403; sin sesión → 302 al login | Pasó | `45-usuarios-encargado-403.png` |
| CP-34 | Mi contraseña | Cambio con la contraseña actual incorrecta | E1007: actual `ClaveEquivocada1`, nueva `Preparacion2026!` dos veces | Se rechaza | "La contraseña actual no es correcta." | Pasó | `39-contrasena-actual-incorrecta-rechazo.png` |
| CP-35 | Mi contraseña | Cambio con confirmación distinta | E1007: actual correcta, nueva `Laboratorio2026!`, confirmación `Laboratorio2027!` | Se rechaza | "La contraseña y su confirmación no coinciden." | Pasó | `42-contrasena-confirmacion-distinta-rechazo.png` |
| CP-36 | Mi contraseña | Cambio correcto y login con la nueva | E1007: actual `Tecnico2026!`, nueva `Preparacion2026!` dos veces; cerrar sesión; login con la anterior y luego con la nueva | Se cambia; la anterior deja de servir y la nueva entra | "Tu contraseña se cambió. Úsala la próxima vez que inicies sesión." (bitácora `CAMBIO_CONTRASENA`). Login con `Tecnico2026!`: rechazado. Login E1007 / `Preparacion2026!`: "Bienvenido(a), Ing. Patricia Luna Ortiz." | Pasó | `40-contrasena-cambiada-ok.png`, `41-login-con-contrasena-nueva-ok.png` |
| CP-37 | Usuarios | Gerencia no puede quitarse su propio rol | E1001 → Editar E1001, rol Calidad | Se rechaza | "No puedes quitarte a ti mismo el rol de Gerencia." El encabezado sigue en Gerencia | Pasó | `43-usuario-quitarse-gerencia-rechazo.png` |
| CP-38 | Usuarios | Gerencia restablece una contraseña | E1001 → Editar E1007 → Restablecer contraseña `Restablecida2026` dos veces | Se cambia la contraseña del usuario | "Contraseña de E1007 restablecida." (bitácora `RESTABLECER_CONTRASENA`). Verificado por HTTP en la primera pasada: E1007 entra con `Restablecida2026` y ya no con `Preparacion2026!` | Pasó | `44-usuario-contrasena-restablecida-gerencia.png` |

### Ajustes del compañero en departamentos, activos, solicitudes y encabezado

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-39 | Departamentos | Editar el nombre de un departamento | E1003 → Departamentos → "Editar" en PRE; nombre "Laboratorio de Preparación y Molienda de Muestras" | El formulario pasa a "Editar departamento", la clave no se puede cambiar y se guarda el nombre | Título "Editar departamento", clave `PRE` deshabilitada con la ayuda "La clave no se puede cambiar.", botones "Guardar cambios" y "Cancelar". "Departamento PRE actualizado." Bitácora `EDICION`: nombre «…» → «…» | Pasó | `46-departamento-edicion-formulario.png`, `47-departamento-edicion-ok.png` |
| CP-40 | Activos | El bloqueo por calidad no se cambia a mano | Con QUI-BAL-01 bloqueado (después de CP-13): E1003 → Editar QUI-BAL-01 → Guardar | El estado se muestra como texto, sin combo, y al guardar sigue Bloqueado | El campo Estado dice "Bloqueado (calidad)" con la ayuda "Bloqueado por calidad: se libera al concluir o cancelar su solicitud." "Activo actualizado: QUI-BAL-01…" y en la lista sigue "Bloqueado (calidad)". En el alta (CP-07) el combo no ofrece Bloqueado | Pasó | `48-activo-bloqueado-formulario.png`, `49-activo-bloqueado-guardado-sigue-bloqueado.png` |
| CP-41 | Solicitudes | El solicitante solo puede cancelar | E1002 (Jefe, solicitante) abre SM-2026-0008 en Pendiente | "Cambiar estado" solo ofrece Cancelado | El combo ofrece solo "Cancelado". En la misma solicitud, E1003 ve En proceso y Cancelado. Para la captura se le puso `size` al combo con JavaScript, porque una lista desplegada no sale en las capturas; no se cambiaron los datos | Pasó | `50-solicitante-solo-cancelar.png` |
| CP-42 | Solicitudes | No se libera el activo si otra solicitud sigue en curso | QUI-ICP-01 ya está Bloqueado por SM-2026-0002 (En proceso). E1003: nueva SM-2026-0010 (Preventivo, Externo) → En proceso → Concluido con trabajo | Al concluir SM-2026-0010 el activo sigue Bloqueado | "Solicitud SM-2026-0010 registrada. Posición en la fila: 7." → "…«En proceso». Estado del activo: Bloqueado (calidad)." → "…«Concluido». Estado del activo: Bloqueado (calidad)." | Pasó | `51-solicitud-concluida-activo-sigue-bloqueado.png` |
| CP-43 | Encabezado | Encabezado: botón «Mi contraseña» legible | Cualquier usuario con sesión (p. ej. E1001) abre el índice | A la izquierda de "Cerrar sesión" se lee un botón "Mi contraseña" | Se lee "Mi contraseña" en vino sobre blanco (color `rgb(105, 25, 50)`, fondo `rgb(255, 255, 255)`). En la primera pasada falló (BUG-01); después de la corrección 77647e6 pasa | Pasó | `52-encabezado-mi-contrasena.png` |

**Resumen:** 43 casos ejecutados. Pasaron 43 y fallaron 0. En la primera pasada falló CP-43 (BUG-01), que se corrigió en el commit 77647e6 y se volvió a probar.

## Bugs encontrados

### BUG-01: el botón «Mi contraseña» del encabezado no se leía (CP-43). Encontrado en pruebas y corregido en 77647e6

- **Pasos para reproducirlo (antes de 77647e6):** 1) `ant load-db` y `ant deploy`. 2) Entrar como E1001 / `Sigma2026!` (o cualquier otro usuario). 3) Ver el encabezado, a la izquierda de "Cerrar sesión".
- **Esperado:** un botón delineado con el texto "Mi contraseña", igual que "Cerrar sesión".
- **Obtenido:** un recuadro blanco sin texto. El enlace existía (`<a href="/sgm/vistas/cuenta/contrasena.xhtml" class="btn btn-claro">Mi contraseña</a>`) y llevaba a la página con un clic, pero su texto era blanco sobre blanco (`rgb(255,255,255)` sobre `rgb(255,255,255)`).
- **Causa:** la regla `#top a:link, #top a:visited { color: white; }` de `web/resources/css/cssLayout.css` tenía más especificidad que `.btn-claro { color: var(--vino); }` de `sigma.css`. "Cerrar sesión" no tenía el problema porque es un `<input type="submit">` y no un `<a>`.
- **Corrección:** commit 77647e6 agrega en `sigma.css` `#top a.btn-claro:link, #top a.btn-claro:visited { color: var(--vino); }`.
- **Verificación:** después de `ant load-db` con la app desplegada, el botón se lee en vino (`rgb(105, 25, 50)`). CP-43 pasa y todas las capturas con sesión (03 a 52) se rehicieron con el botón visible.

### Observaciones (no son fallas)

- La carga de septiembre se sigue contando con el preventivo de MSA-GEN-01 aunque se haya realizado en octubre. La fila "Carga por mes" cuenta el mes programado, no el mes real.
- Un Jefe de departamento puede crear solicitudes para activos de otros departamentos (por ejemplo, E1002 sobre MSA-COM-02). La SPEC no lo restringe de forma explícita.
- Al guardar el formulario de un activo sin cambios se registra un evento `EDICION` en la bitácora (CP-40).
- En Departamentos, el campo Clave deshabilitado al editar se ve igual que uno editable; solo la ayuda "La clave no se puede cambiar." lo indica.
- Restablecer la contraseña de un usuario o desactivarlo no cierra las sesiones que ya tenga abiertas. Los efectos se comprobaron en el siguiente inicio de sesión.

## Pruebas unitarias (JUnit 5)

Comando: `ant test`. Salida completa en `junit-salida.txt` y captura en `capturas/00-junit.png`.

Resultado: **52 tests encontrados, 52 exitosos, 0 fallidos y 0 omitidos** (14 contenedores). BUILD SUCCESSFUL.

### `sgm.comun.negocio.UsuarioReglasTest`: Alta de usuarios (4)
- Contraseña de 8 o más caracteres que coincide con la confirmación
- Acepta correos con forma usuario@dominio
- Rechaza contraseña corta o distinta de la confirmación
- Rechaza correos vacíos o mal formados

### `sgm.solicitudes.negocio.GarantiaReglasTest`: Garantía / póliza (5)
- Sin garantía ni póliza, INTERNO se acepta sin excepción
- Con garantía, EXTERNO siempre se acepta
- Con garantía o póliza, INTERNO sin excepción se rechaza
- Solo Gerencia o Encargado autorizan la excepción, y con motivo
- La garantía vence después de su fecha de fin

### `sgm.solicitudes.negocio.SolicitudReglasTest`: Transiciones, bloqueo de calidad y prioridad (20)
- transicionesValidas (7 casos parametrizados): PENDIENTE→EN_PROCESO, PENDIENTE→CANCELADO, EN_PROCESO→ESPERA_PROVEEDOR, EN_PROCESO→CONCLUIDO, EN_PROCESO→CANCELADO, ESPERA_PROVEEDOR→EN_PROCESO, ESPERA_PROVEEDOR→CANCELADO
- transicionesInvalidas (6 casos parametrizados): PENDIENTE→CONCLUIDO, PENDIENTE→ESPERA_PROVEEDOR, ESPERA_PROVEEDOR→CONCLUIDO, CONCLUIDO→EN_PROCESO, CANCELADO→PENDIENTE, EN_PROCESO→PENDIENTE
- Los estados finales no tienen salida
- Concluir exige trabajo realizado
- Activo que impacta calidad: EN_PROCESO bloquea, CONCLUIDO/CANCELADO libera
- Activo que no impacta calidad no cambia de estado
- Se libera aunque le hayan quitado la marca de calidad mientras estaba bloqueado
- No se libera el activo si otra solicitud suya sigue en curso
- Solo Gerencia cambia prioridad, con motivo y a un valor distinto

### `sgm.activos.negocio.ActivoServiceTest`: Estado del activo en el formulario (2)
- El bloqueo por calidad no se pone ni se quita a mano
- Se puede cambiar entre Operativo, En reparación y Fuera de servicio

### `sgm.seguridad.filtro.AuthFilterTest`: Restricción de páginas por rol (4)
- Login, error y recursos son públicos
- Bitácora solo para Gerencia y Calidad
- Usuarios solo para Gerencia
- Calidad no registra solicitudes ni edita activos; todos consultan el calendario

### `sgm.solicitudes.negocio.FilaReglasTest`: Fila visible de mantenimiento (3)
- Ordena por prioridad ALTA > MEDIA > BAJA y luego por folio
- Asigna posiciones 1..n
- Un folio de año anterior va antes a igual prioridad; la lista original no se modifica

### `sgm.comun.util.SeguridadTest`: Hash de contraseñas PBKDF2 (3)
- Verifica la contraseña correcta y rechaza una incorrecta
- Sales distintas producen hashes distintos; el hash es determinista
- Coincide con un hash de la semilla SQL (usuario E1001)

### `sgm.solicitudes.negocio.FolioReglasTest`: Folio SM-AAAA-NNNN (4)
- Formatea año y consecutivo con ceros a la izquierda
- El primer folio del año es 1 y luego máximo + 1
- Rechaza consecutivos fuera de rango y agotamiento de folios
- Valida y descompone folios

### `sgm.calendario.negocio.CalendarioReglasTest`: Calendario anual (7)
- Carga por mes cuenta solo preventivos internos
- Saturado a partir del umbral (4)
- Advierte (no bloquea) al programar un preventivo interno en mes saturado
- La calibración no puede ir antes del mantenimiento preventivo
- Desfase: mes real distinto exige justificación
- Permisos de edición: Jefe solo su departamento, Encargado cualquiera, resto consulta
- Nombres de mes y validación de rango
