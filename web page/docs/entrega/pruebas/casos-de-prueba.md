# SIGMA-SGM · Casos de prueba (entrega C4)

Ejecución: 30/11/2026. Aplicación desplegada en Payara Server 7 (`http://localhost:8180/sgm/`), PostgreSQL local (`sigma_sgm`), partiendo de la semilla limpia (`ant load-db`). Navegador: Google Chrome con ventana de 1366×768. Las capturas están en `docs/entrega/capturas/`.

Usuarios (contraseña `Sigma2026!`): E1001 Gerencia, E1002 Jefe de Química Analítica, E1003 Encargado de mantenimiento, E1004 Calidad, E1005 Técnico.

## Pruebas funcionales en navegador

| ID | Módulo | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado | Captura |
|---|---|---|---|---|---|---|---|
| CP-01 | Seguridad | Pantalla de inicio de sesión | Abrir `/sgm/login.xhtml` sin sesión | Formulario vacío con usuario y contraseña | Formulario vacío con los usuarios de prueba al pie | Pasó | `01-login-vacio.png` |
| CP-02 | Seguridad | Login con credenciales incorrectas | E1001 / `ClaveIncorrecta` | Se rechaza con un mensaje de error y no entra | "Número de empleado/correo o contraseña incorrectos." Queda en el login y se registra `LOGIN_FALLIDO` en la bitácora | Pasó | `02-login-error.png` |
| CP-03 | Seguridad | Login correcto | E1001 / `Sigma2026!` | Entra al índice de módulos | "Bienvenido(a), Mtra. Laura Ríos Gutiérrez." Muestra el índice con 6 tarjetas y el resumen por estado | Pasó | `03-login-correcto-indice-gerencia.png` |
| CP-04 | Índice | Las tarjetas y el menú cambian según el rol | Login como E1005 (Técnico) | No aparece Bitácora; sí aparecen Activos, Solicitudes, Nueva solicitud, Calendario y Departamentos | 5 tarjetas, sin Bitácora en las tarjetas ni en el menú. Gerencia tiene 6 (CP-03) | Pasó | `04-indice-tecnico.png` (comparar con `03-…`) |
| CP-05 | Activos | Lista de activos | E1003 abre Activos | Lista los 9 activos de la semilla con su cobertura y estado | "9 activo(s) encontrados." con insignias de Calidad, Garantía y Póliza | Pasó | `05-activos-lista.png` |
| CP-06 | Activos | Búsqueda por texto | Buscar = `balanza` | Solo aparece QUI-BAL-01 | "1 activo(s) encontrados.": QUI-BAL-01, Balanza analítica 0.1 mg | Pasó | `06-activos-busqueda-balanza.png` |
| CP-07 | Activos | Alta progresiva sin número de inventario ni de serie | Código `MSA-GEN-01`, nombre "Planta generadora de emergencia", tipo Equipo, depto. MSA, marca Cummins; inventario y serie vacíos | Se guarda y la lista muestra "Sin inventario / Sin serie" | "Activo registrado: MSA-GEN-01 - Planta generadora de emergencia". La lista tiene 10 activos | Pasó | `07-activo-alta-formulario.png`, `08-activo-alta-sin-inventario-ok.png` |
| CP-08 | Activos | Rechazo por código interno duplicado | Código `QUI-BAL-01` (ya existe) | Se rechaza sin guardar | "Ya existe un activo con el código interno QUI-BAL-01." | Pasó | `09-activo-codigo-duplicado-rechazo.png` |
| CP-09 | Solicitudes | Rechazo por garantía vigente con ejecutor interno | E1002: activo MSA-COM-02 (garantía vigente), ejecutor Interno | Se rechaza y pide ejecutor externo o una excepción | "El activo tiene garantía vigente: debe atenderlo el proveedor (ejecutor EXTERNO). Solo Gerencia o el Encargado de mantenimiento pueden registrar una excepción." | Pasó | `10-solicitud-garantia-interno-rechazo.png` |
| CP-10 | Solicitudes | Nueva solicitud correcta con folio y posición en la fila | E1002: QUI-BAL-01, Correctivo, prioridad Alta, Interno, descripción de la falla | Se asigna el folio consecutivo SM-2026-NNNN y se muestra la posición en la fila | "Solicitud SM-2026-0008 registrada. Posición en la fila: 3." El detalle muestra "Posición en la fila: 3 de 6" | Pasó | `11-solicitud-nueva-folio-posicion.png` |
| CP-11 | Solicitudes | Excepción de garantía registrada por el Encargado | E1003: MSA-COM-02, Interno, casilla de excepción marcada, motivo capturado | Se acepta, el motivo queda visible y se registra en la bitácora | "Solicitud SM-2026-0009 registrada. Posición en la fila: 7." El ejecutor dice "Interno (excepción de garantía: …)" y la bitácora registra `EXCEPCION_GARANTIA` | Pasó | `12-solicitud-excepcion-garantia-formulario.png`, `13-solicitud-excepcion-garantia-ok.png` |
| CP-12 | Solicitudes | Cola con posiciones | E1003 abre Solicitudes (solo abiertas) | Ordena por prioridad (Alta > Media > Baja) y después por folio, con columna Fila | 7 abiertas: 0002, 0004 y 0008 (Alta), luego 0003, 0005, 0007 y 0009 (Media), numeradas del 1 al 7 | Pasó | `14-solicitudes-cola-posiciones.png` |
| CP-13 | Solicitudes | Paso a EN_PROCESO bloquea un activo que impacta calidad | E1003: SM-2026-0008 → En proceso | La solicitud queda en proceso y QUI-BAL-01 queda BLOQUEADO | "Solicitud SM-2026-0008 ahora está en «En proceso». Estado del activo: Bloqueado (calidad)." En la lista de activos, QUI-BAL-01 aparece como "Bloqueado (calidad)" | Pasó | `15-solicitud-en-proceso-activo-bloqueado.png`, `16-activos-balanza-bloqueada.png` |
| CP-14 | Solicitudes | Concluir sin describir el trabajo realizado | E1003: SM-2026-0008 → Concluido con el trabajo realizado vacío | Se rechaza | "Para concluir la solicitud describe el trabajo realizado." Sigue En proceso | Pasó | `17-solicitud-concluir-sin-trabajo-rechazo.png` |
| CP-15 | Solicitudes | Concluir con descripción, por el técnico asignado | E1003 asigna al técnico E1005; E1005: Concluido con la descripción del trabajo | Se concluye y el activo vuelve a OPERATIVO | "Solicitud SM-2026-0008 ahora está en «Concluido». Estado del activo: Operativo." Quedan la fecha de cierre y el trabajo realizado | Pasó | `18-solicitud-concluida-por-tecnico-ok.png` |
| CP-16 | Solicitudes | Cambio de prioridad sin motivo | E1001: SM-2026-0003, Media → Alta, motivo vacío | Se rechaza | "El cambio de prioridad requiere un motivo." | Pasó | `19-prioridad-sin-motivo-rechazo.png` |
| CP-17 | Solicitudes | Cambio de prioridad por Gerencia con motivo | E1001: SM-2026-0003, Media → Alta, con motivo | Se cambia, se recalcula la fila y queda en la bitácora con quién la cambió y de qué valor a cuál | "Prioridad cambiada a Alta. Nueva posición en fila: 2." Historial: `CAMBIO_PRIORIDAD` "… cambió prioridad MEDIA → ALTA. Motivo: …" | Pasó | `20-prioridad-cambiada-gerencia-ok.png` |
| CP-18 | Calendario | Cuadrícula anual 2026 con la carga por mes | E1003 abre Calendario anual, año 2026 | Muestra los activos por mes y la fila "Carga por mes", con septiembre saturado | La fila "Carga por mes" marca septiembre con 5 ⚠ (umbral 4) y aparece un aviso de meses saturados | Pasó | `21-calendario-2026-carga-septiembre-saturado.png` |
| CP-19 | Calendario | Programar en un mes saturado | E1003: MSA-GEN-01, Preventivo, Interno, Septiembre | Se registra con una advertencia de saturación, sin bloquear | "Se programó preventivo de MSA-GEN-01 … a Septiembre 2026." + "Atención: Septiembre ya tiene 5 mantenimientos preventivos internos (umbral 4). Se registró, pero conviene negociar otro mes…". Carga de septiembre: 6 | Pasó | `22-calendario-advertencia-saturacion.png` |
| CP-20 | Calendario | Calibración antes del preventivo | E1003: QUI-BAL-01, Calibración, Externo, Marzo (su preventivo está en septiembre) | Se rechaza | "La calibración (Marzo) no puede programarse antes del mantenimiento preventivo (Septiembre) del mismo activo." | Pasó | `23-calendario-calibracion-antes-preventivo-rechazo.png` |
| CP-21 | Calendario | Marcar realizado con desfase y sin justificación | E1003: preventivo de MSA-GEN-01 (programado en septiembre), mes real Octubre, justificación vacía | Se rechaza | "Se realizó en Octubre pero estaba programado en Septiembre: captura la justificación del desfase." | Pasó | `24-calendario-realizado-sin-justificacion-rechazo.png` |
| CP-22 | Calendario | Marcar realizado con desfase y con justificación | Igual que CP-21, con la justificación capturada | Se marca como realizado y la celda indica el desfase | "Preventivo de MSA-GEN-01 … marcado como realizado con desfase justificado." La celda muestra "P ✓ →Oct" | Pasó | `25-calendario-realizado-con-justificacion-ok.png` |
| CP-23 | Seguridad | Bitácora con un rol sin permiso | E1005 (Técnico) abre `/vistas/auditoria/bitacora.xhtml` directamente | Se niega el acceso con la página 403 | HTTP 403 y la página "Acceso restringido. Tu rol no tiene permiso para abrir esta página…". Sin sesión, la misma URL redirige al login (302) | Pasó | `26-seguridad-bitacora-tecnico-403.png` |
| CP-24 | Auditoría | Bitácora vista por Calidad | E1004 abre Bitácora | Lista los eventos generados durante las pruebas | Aparecen LOGIN_FALLIDO, LOGIN, ALTA (activo y solicitudes), EXCEPCION_GARANTIA, CAMBIO_ESTADO, BLOQUEO_CALIDAD, ASIGNAR_TECNICO, DESBLOQUEO_CALIDAD, CAMBIO_PRIORIDAD, PROGRAMAR y MARCAR_REALIZADO, con usuario y detalle | Pasó | `27-bitacora-calidad-eventos.png` |
| CP-25 | Base de datos | La bitácora es inmutable | En psql: `UPDATE`, `DELETE` y `TRUNCATE` sobre `bitacora_auditoria` (script `bitacora-inmutable.sql`) | Las tres sentencias se rechazan y el registro sigue intacto | `ERROR: La bitácora de auditoría es inmutable: no se permite UPDATE/DELETE/TRUNCATE sobre bitacora_auditoria` (trigger `fn_bitacora_inmutable`). El registro 25 no cambió | Pasó | `28-bitacora-inmutable-psql.png` (salida en `bitacora-inmutable-salida.txt`) |

**Resumen:** 25 casos ejecutados. Pasaron 25 y fallaron 0.

### Observaciones (no son fallas)

- La carga de septiembre se sigue contando con el preventivo de MSA-GEN-01 aunque se haya realizado en octubre. La fila "Carga por mes" cuenta el mes programado, no el mes real.
- Un Jefe de departamento puede crear solicitudes para activos de otros departamentos (por ejemplo, E1002 sobre MSA-COM-02). La SPEC no lo restringe de forma explícita.

## Pruebas unitarias (JUnit 5)

Comando: `ant test`. Salida completa en `junit-salida.txt` y captura en `capturas/00-junit.png`.

Resultado: **43 tests encontrados, 43 exitosos, 0 fallidos y 0 omitidos** (12 contenedores). BUILD SUCCESSFUL.

### `sgm.solicitudes.negocio.GarantiaReglasTest`: Garantía / póliza (5)
- Sin garantía ni póliza, INTERNO se acepta sin excepción
- Con garantía, EXTERNO siempre se acepta
- Con garantía o póliza, INTERNO sin excepción se rechaza
- Solo Gerencia o Encargado autorizan la excepción, y con motivo
- La garantía vence después de su fecha de fin

### `sgm.solicitudes.negocio.SolicitudReglasTest`: Transiciones, bloqueo de calidad y prioridad (18)
- transicionesValidas (7 casos parametrizados): PENDIENTE→EN_PROCESO, PENDIENTE→CANCELADO, EN_PROCESO→ESPERA_PROVEEDOR, EN_PROCESO→CONCLUIDO, EN_PROCESO→CANCELADO, ESPERA_PROVEEDOR→EN_PROCESO, ESPERA_PROVEEDOR→CANCELADO
- transicionesInvalidas (6 casos parametrizados): PENDIENTE→CONCLUIDO, PENDIENTE→ESPERA_PROVEEDOR, ESPERA_PROVEEDOR→CONCLUIDO, CONCLUIDO→EN_PROCESO, CANCELADO→PENDIENTE, EN_PROCESO→PENDIENTE
- Los estados finales no tienen salida
- Concluir exige trabajo realizado
- Activo que impacta calidad: EN_PROCESO bloquea, CONCLUIDO/CANCELADO libera
- Activo que no impacta calidad no cambia de estado
- Solo Gerencia cambia prioridad, con motivo y a un valor distinto

### `sgm.seguridad.filtro.AuthFilterTest`: Restricción de páginas por rol (3)
- Login, error y recursos son públicos
- Bitácora solo para Gerencia y Calidad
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
