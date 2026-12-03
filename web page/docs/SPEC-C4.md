# SIGMA-SGM — Especificación de la entrega C4 (DWEA)

Sistema Integral de Gestión de Mantenimiento y Calibración — Servicio Geológico Mexicano, Centro Experimental Oaxaca.
## Plataforma (DECISIÓN DEL USUARIO — 2026-11-30, reemplaza Java EE 8 / Payara 5)
- **Jakarta EE 10** (paquetes `jakarta.*`): Jakarta Faces 4.0 (Facelets), CDI 4.0, Enterprise Beans Lite `@Stateless`, Jakarta Persistence 3.1 (EclipseLink) → PostgreSQL vía JNDI. Compilar contra `jakarta.platform:jakarta.jakartaee-api:10.0.0` (provided, no se empaqueta). No usar APIs exclusivas de EE 11.
- **JDK 21** (Payara 7 lo exige; GlassFish 7 también lo soporta). Descargar a `.runtime/jdk21` (Temurin o Zulu 21) y apuntar `build.properties`.
- **Servidor principal: Payara Server Community 7** (la versión 7.x más reciente disponible en Maven Central `fish.payara.distributions:payara`, se presenta como "Payara 7.2"). Instalar en `.runtime/payara7`. **Compatible con GlassFish 7** (Jakarta EE 10): no usar extensiones propietarias de Payara; descriptor opcional solo estándar. Opcionalmente instalar GlassFish 7.0.x en `.runtime/glassfish7` y verificar que también despliega.
- Proyecto **NetBeans Ant freeform** (se presenta en NetBeans): `build.xml` + `nbproject/project.xml`. Sin Maven.
- **Un solo WAR** `dist/sgm.war` (Jakarta EE 10 permite EJB Lite dentro del WAR) — se elimina el EAR, `config/application.xml` y `sgm-ejb.jar`. Contexto `/sgm`, HTTP **8180**, admin 4848 (configurar el dominio nuevo con esos puertos).
- `web.xml` 6.0, `beans.xml` 4.0, namespaces Faces 4: `jakarta.faces.html`, `jakarta.faces.core`, `jakarta.faces.facelets`, `jakarta.faces.composite`.

## Estructura del proyecto (por módulos, con índice)
```
web page/
├── build.xml, build.properties(.example), nbproject/project.xml, README.md
├── source/                       ← Source Packages (todo el Java del WAR)
│   ├── META-INF/persistence.xml  ← se copia a WEB-INF/classes/META-INF
│   └── sgm/
│       ├── comun/        (modelo: Departamento, Usuario, Bitacora, enums; datos: AbstractFacade<T>, DepartamentoFacade, UsuarioFacade, BitacoraFacade; util: FacesUtil, Seguridad/PBKDF2; ReglaNegocioException)
│       ├── seguridad/    (controlador: LoginBean, SesionBean; filtro: AuthFilter; negocio: AuthService)
│       ├── activos/      (modelo: Activo; datos: ActivoFacade; negocio: ActivoService; controlador: ActivoBean)
│       ├── solicitudes/  (modelo: SolicitudMantenimiento, EvidenciaMantenimiento; datos: SolicitudFacade; negocio: SolicitudService + reglas; controlador: SolicitudListaBean, SolicitudFormBean, SolicitudDetalleBean)
│       ├── calendario/   (modelo: ProgramaAnual; datos: ProgramaAnualFacade; negocio: ProgramaAnualService + reglas; controlador: CalendarioBean)
│       └── auditoria/    (controlador: BitacoraBean)
│   Cada módulo usa los subpaquetes: `modelo` (entidades JPA), `datos` (**beans de acceso a datos**: EJB @Stateless facades con EntityManager), `negocio` (EJB @Stateless con reglas; reglas puras en clases `*Reglas` sin contenedor), `controlador` (beans CDI @Named para las vistas).
├── web/                          ← raíz del WAR
│   ├── index.xhtml               ← ÍNDICE de módulos (tarjetas a cada módulo según rol)
│   ├── login.xhtml
│   ├── plantillas/template.xhtml ← plantilla Facelets (encabezado, menú por rol, contenido, pie)
│   ├── componentes/              ← fragmentos ui:include reutilizables (menu.xhtml, mensajes.xhtml, encabezado.xhtml)
│   ├── resources/componentes/    ← componentes compuestos Faces (cc): tarjetaModulo.xhtml, badgeEstado.xhtml, badgePrioridad.xhtml, campoFormulario.xhtml
│   ├── resources/css/            ← default.css, cssLayout.css (originales) + sigma.css
│   ├── resources/img/            ← logo
│   ├── vistas/activos/  vistas/solicitudes/  vistas/calendario/  vistas/departamentos/  vistas/auditoria/  vistas/contacto.xhtml  vistas/error.xhtml
│   └── WEB-INF/web.xml, beans.xml
├── db/sigma_sgm.sql
├── test/sgm/...                  ← JUnit 5
└── docs/
```
NetBeans `project.xml`: carpetas visibles "Source Packages" (source), "Test Packages" (test), "Web Pages" (web) con plantillas/vistas/componentes, "Base de datos" (db), "Documentación" (docs).

## Base de datos
- PostgreSQL local `localhost:5432`, base `sigma_sgm`, usuario `sigma`, contraseña `sigma2026`.
- Esquema definido a mano en `db/sigma_sgm.sql` (DDL + datos semilla). Es entregable. JPA **no** genera tablas (`eclipselink.ddl-generation` = none).
- JNDI: pool `SigmaPool`, recurso `jdbc/sigmaSGM`. Driver PostgreSQL JDBC 42.x descargado por Ant a `lib/` y copiado a `domains/domain1/lib`. Target Ant `setup-db` crea pool y recurso con `asadmin` (idempotente).
- Unidad de persistencia `sigmaPU` (JTA, persistence 3.0/3.1 schema) en `source/META-INF/persistence.xml` (empaquetado en `WEB-INF/classes/META-INF/` del WAR). Driver en `${server}/glassfish/domains/domain1/lib`.

### Tablas (7 entidades core)
1. `departamentos` (id, clave, nombre, activo bool).
2. `usuarios` (id, num_empleado único, nombre, correo, password_hash, salt, rol, departamento_id FK, activo). Roles: `GERENCIA`, `JEFE_DEPTO`, `ENCARGADO_MANT`, `CALIDAD`, `TECNICO`. Hash PBKDF2WithHmacSHA256.
3. `activos` (id, codigo_interno único NOT NULL, numero_inventario NULL, numero_serie NULL, nombre, tipo `EQUIPO|INMUEBLE|SISTEMA`, departamento_id FK, ubicacion, marca, modelo, anio_adquisicion NULL, impacta_calidad bool, garantia_vigente bool, fecha_fin_garantia NULL, poliza_activa bool, estado `OPERATIVO|EN_REPARACION|FUERA_SERVICIO|BLOQUEADO`, fecha_alta). Alta progresiva: sin precarga obligatoria.
4. `programa_anual` (id, activo_id FK, anio, mes 1..12, tipo `PREVENTIVO|CALIBRACION`, ejecutor `INTERNO|EXTERNO`, estado `PROGRAMADO|REALIZADO|REPROGRAMADO`, mes_real NULL, justificacion_desfase NULL, registrado_por FK, fecha_registro). Único (activo_id, anio, tipo). Incluye UI en C4 (calendario).
5. `solicitudes_mantenimiento` (id, folio único UUID (se muestra corto: 8 caracteres), tipo `PREVENTIVO|CORRECTIVO`, activo_id FK, departamento_id FK, solicitante_id FK, descripcion, prioridad `ALTA|MEDIA|BAJA`, estado `PENDIENTE|EN_PROCESO|ESPERA_PROVEEDOR|CONCLUIDO|CANCELADO`, ejecutor `INTERNO|EXTERNO`, tecnico_id NULL FK, autorizada_por NULL FK, excepcion_garantia bool, motivo_excepcion NULL, fecha_solicitud, fecha_inicio NULL, fecha_cierre NULL, trabajo_realizado NULL).
6. `evidencias_mantenimiento` (id, solicitud_id FK, tipo `REPORTE_FIRMADO|INFORME_EXTERNO|CERTIFICADO_CALIBRACION|FOTO`, ruta_archivo, sha256 char(64), tamano_bytes, subido_por FK, fecha). Solo tabla/entidad en C4.
7. `bitacora_auditoria` (id, fecha, usuario_id FK NULL, accion, entidad, entidad_id, detalle). **Inmutable**: trigger que rechaza UPDATE y DELETE.

Semilla: 3 departamentos técnicos + Mantenimiento y Servicios Auxiliares + Gerencia + Calidad; un usuario por rol (contraseña `Sigma2026!`); ~8 activos de ejemplo realistas (difractómetro, ICP, mufla, balanza, sistema de aire comprimido sin inventario, extractor, compresor nuevo con garantía, trituradora); algunas solicitudes en distintos estados.

## Reglas de negocio (capa EJB)
- **Folio** UUID generado por la aplicación (`FolioReglas.nuevo()`); en pantalla se muestra su forma corta (`3F2A9C1E`). *(Cambio del 2026-12-03: antes era consecutivo `SM-AAAA-NNNN`.)*
- **Garantía/póliza**: si el activo tiene `garantia_vigente` o `poliza_activa`, una solicitud con ejecutor `INTERNO` se rechaza, salvo que un usuario `GERENCIA` o `ENCARGADO_MANT` registre excepción con motivo (queda en bitácora).
- **Bloqueo de calidad**: cuando una solicitud de un activo con `impacta_calidad` pasa a `EN_PROCESO`, el activo pasa a `BLOQUEADO`; al `CONCLUIDO`/`CANCELADO` vuelve a `OPERATIVO`.
- **Transiciones válidas**: PENDIENTE→EN_PROCESO|CANCELADO; EN_PROCESO→ESPERA_PROVEEDOR|CONCLUIDO|CANCELADO; ESPERA_PROVEEDOR→EN_PROCESO|CANCELADO. Concluir exige `trabajo_realizado`.
- **Prioridad**: solo `GERENCIA` puede cambiarla; requiere motivo; queda en bitácora (quién, de qué a qué).
- **Fila visible**: posición de cada solicitud abierta en la cola de mantenimiento, ordenada por prioridad (ALTA>MEDIA>BAJA) y luego folio.
- **Calendario anual compartido**: solo `JEFE_DEPTO` (activos de su departamento) y `ENCARGADO_MANT` (cualquiera) registran o mueven fechas; `GERENCIA` y `CALIDAD` solo consultan. Umbral de saturación configurable (constante, default 4 preventivos INTERNO por mes): al registrar en un mes que ya llega o supera el umbral, el servicio devuelve una advertencia (no bloquea) y la UI la muestra para negociar otro mes. Marcar realizado: si `mes_real` ≠ `mes`, exige `justificacion_desfase`. Calibración y mantenimiento del mismo activo: el mes de CALIBRACION no puede ser anterior al de PREVENTIVO (mantenimiento siempre antes que calibración).
- Toda alta/cambio relevante escribe en `bitacora_auditoria`.

## Paquetes Java
Ver «Estructura del proyecto». Nombres de clases: los servicios de la sección de reglas viven en `sgm.<modulo>.negocio`; los beans de acceso a datos en `sgm.<modulo>.datos`; los controladores en `sgm.<modulo>.controlador`.

## Páginas (Facelets, todas usan `plantillas/template.xhtml`)
- `login.xhtml` (pública).
- `index.xhtml` — ÍNDICE: tarjetas de módulos (componente `tarjetaModulo`) visibles según rol + resumen: conteo por estado, mis solicitudes con posición en fila. Reemplaza a `vistas/inicio.xhtml` (borrarla).
- `vistas/activos/lista.xhtml` (búsqueda por código / inventario / serie / nombre, filtro por tipo) y `vistas/activos/form.xhtml` (alta/edición).
- `vistas/solicitudes/lista.xhtml` (cola con posición, filtros y panel deslizable «Nueva solicitud» con `?nueva=true`), `vistas/solicitudes/detalle.xhtml` (cambiar estado, asignar técnico, cambiar prioridad si es Gerencia, excepción de garantía).
- `vistas/calendario/calendario.xhtml` — cuadrícula anual: filas = activos programados (filtro por departamento y tipo), columnas = 12 meses, celda marcada con color por departamento/estado; fila final de **carga por mes** con resaltado de meses saturados; selector de año; formulario para programar/mover un activo a un mes con la advertencia de saturación; acción "marcar realizado" con mes real y justificación.
- `vistas/departamentos/lista.xhtml` (catálogo simple).
- `vistas/auditoria/bitacora.xhtml` (solo GERENCIA y CALIDAD).
- `vistas/contacto.xhtml` (se conserva).
- Menú de navegación en la plantilla según rol. Navegación con outcomes implícitos y `?faces-redirect=true`.
- UI sobria, colores institucionales (guinda/gris), español.

## Pruebas
- JUnit 5 (console launcher descargado por Ant) para reglas puras (generación de folio formateado, transiciones de estado, reglas de garantía, orden de fila, hash de contraseña, saturación de meses, regla mantenimiento-antes-de-calibración, justificación de desfase). Target `ant test` con reporte en consola.
- Pruebas funcionales en navegador con capturas de pantalla en `docs/entrega/capturas/`.
