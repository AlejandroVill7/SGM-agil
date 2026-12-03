# SIGMA-SGM

Sistema Integral de Gestión de Mantenimiento y Calibración. Servicio Geológico Mexicano, Centro Experimental Oaxaca. Entrega C4 de DWEA.

La especificación completa está en `docs/SPEC-C4.md`.

## Plataforma

- **Jakarta EE 10** (`jakarta.*`): Jakarta Faces 4.0 (Facelets), CDI 4.0, Enterprise Beans Lite `@Stateless` y Jakarta Persistence 3.1 (EclipseLink) sobre PostgreSQL, vía JNDI (`jdbc/sigmaSGM`).
- **JDK 21**.
- **Payara Server Community 7** (probado con 7.2026.11). También es compatible con **GlassFish 7** (probado con 7.0.26), porque solo usa APIs estándar de EE 10, sin extensiones de Payara.
- Proyecto **NetBeans Ant de formato libre** (`build.xml` + `nbproject/project.xml`), sin Maven.
- Un solo **WAR** `dist/sgm.war` con los EJB Lite dentro. Contexto `/sgm`, HTTP en el puerto **8180** y administración en el **4848**.
- Solo usa componentes estándar de Faces (`h:`, `f:`, `ui:`, `cc:`), sin PrimeFaces.

## Estructura

```
build.xml, build.properties(.example), nbproject/project.xml
source/                      Source Packages
  META-INF/persistence.xml   unidad sigmaPU (JTA, jdbc/sigmaSGM, sin generación de DDL)
  sgm/comun/                 modelo (Departamento, Usuario, Bitacora, Rol, Ejecutor), datos (AbstractFacade<T>,
                             DepartamentoFacade, UsuarioFacade, BitacoraFacade), negocio (BitacoraService,
                             DepartamentoService, UsuarioService + UsuarioReglas), util (FacesUtil,
                             Seguridad/PBKDF2, Texto), controlador (IndiceBean, DepartamentoBean, UsuarioBean),
                             ReglaNegocioException
  sgm/seguridad/             negocio (AuthService), controlador (LoginBean, SesionBean, ContrasenaBean), filtro (AuthFilter)
  sgm/activos/               modelo (Activo…), datos (ActivoFacade), negocio (ActivoService), controlador (ActivoBean)
  sgm/solicitudes/           modelo (SolicitudMantenimiento, EvidenciaMantenimiento…), datos (SolicitudFacade),
                             negocio (SolicitudService + FolioReglas, SolicitudReglas, GarantiaReglas, FilaReglas),
                             controlador (SolicitudListaBean, SolicitudFormBean, SolicitudDetalleBean)
  sgm/calendario/            modelo (ProgramaAnual…), datos (ProgramaAnualFacade),
                             negocio (ProgramaAnualService + CalendarioReglas), controlador (CalendarioBean)
  sgm/auditoria/             controlador (BitacoraBean)
test/sgm/…                   Test Packages (JUnit 5, reglas puras)
web/                         Web Pages
  index.xhtml                índice de módulos (tarjetas según rol) + resumen
  login.xhtml
  plantillas/template.xhtml  plantilla Facelets (basada en template-css-1 de NetBeans)
  componentes/               fragmentos ui:include: encabezado, menu, mensajes
  resources/componentes/     componentes compuestos: tarjetaModulo, badgeEstado, badgePrioridad, campoFormulario
  resources/css/             default.css y cssLayout.css (originales de la plantilla) + sigma.css
  resources/img/              logo-sgm.png (logo oficial SGM), logo-sgm-600.png, favicon-sgm.png
  vistas/activos|solicitudes|calendario|departamentos|usuarios|cuenta|auditoria, vistas/contacto.xhtml, vistas/error.xhtml
db/sigma_sgm.sql             DDL, trigger de bitácora inmutable y datos semilla
docs/                        documentación de la entrega
```

Cada módulo separa sus subpaquetes así:

- `modelo`: entidades JPA y enums.
- `datos`: beans de acceso a datos, que son facades EJB con `EntityManager`.
- `negocio`: EJB con las reglas. Las reglas puras están en clases `*Reglas` que no dependen del contenedor, para poder probarlas con JUnit.
- `controlador`: beans CDI `@Named` que usan las vistas.

## Requisitos

- JDK 21, Apache Ant 1.10 y Payara 7 (o GlassFish 7).
- PostgreSQL con `psql` en el `PATH`.
- La primera compilación descarga de Maven Central `jakarta.jakartaee-api` 10.0.0 (solo para compilar), el driver `postgresql` 42.7.4 y `junit-platform-console-standalone` 1.10.2. Todo se guarda en `lib/`.

En este equipo ya están en `.runtime/` (ignorado por Git): `jdk21`, `payara7` (domain1 en el puerto 8180), `glassfish7` y `ant`. `jdk17` y `payara5` son de la versión anterior y ya no se usan. Para usar el Ant local: `JAVA_HOME=.runtime/jdk21 .runtime/ant/bin/ant <target>`.

## Puesta en marcha

1. **Crear la base de datos** (una sola vez, como superusuario de PostgreSQL):
   ```sql
   CREATE ROLE sigma LOGIN PASSWORD 'sigma2026';
   CREATE DATABASE sigma_sgm OWNER sigma ENCODING 'UTF8';
   ```
2. **Configurar rutas.** Copia `build.properties.example` a `build.properties` y ajusta `payara.home`, `javac.executable` y `server.java.home` (JDK 21). Las propiedades `db.host`, `db.port`, `db.name`, `db.user` y `db.password` traen por defecto `localhost`, `5432`, `sigma_sgm`, `sigma` y `sigma2026`.
3. **Puerto 8180.** Si es un dominio nuevo, cambia `http-listener-1` a 8180 con `asadmin set configs.config.server-config.network-config.network-listeners.network-listener.http-listener-1.port=8180`.
4. `ant load-db` crea las 7 tablas, el trigger y la semilla con `psql`. Se puede repetir: borra y recrea todo.
5. `ant setup-db` copia el driver a `domains/domain1/lib`. Si lo copió, reinicia el dominio, porque el driver solo se carga al arrancar. Después crea el pool `SigmaPool` y el recurso `jdbc/sigmaSGM` si no existen, y hace `ping-connection-pool`. Es idempotente.
6. `ant run` (o F6 en NetBeans) compila, despliega `dist/sgm.war` y abre http://localhost:8180/sgm/. Para desplegar sin abrir el navegador usa `ant deploy`.

### Otros targets

| Target | Qué hace |
|---|---|
| `ant dist` | Compila y genera `dist/sgm.war` (no requiere servidor) |
| `ant test` | Compila `test/` y ejecuta JUnit 5; el reporte sale en consola |
| `ant start-server` / `ant stop-server` | Inicia o detiene domain1 |
| `ant undeploy` | Retira la aplicación |
| `ant clean` / `ant rebuild` | Limpia o recompila |

Para usar GlassFish 7 en vez de Payara: `ant -Dpayara.home=/ruta/glassfish7 setup-db deploy`.

> Nota: el `asadmin` de Payara 7 y de GlassFish 7 no encuentra la JVM cuando `JAVA_HOME` tiene espacios (como en la carpeta `web page`). En ese caso `build.xml` crea un enlace simbólico sin espacios en el directorio temporal (`/tmp/sgm-jdk-<usuario>`) y lo usa como `JAVA_HOME` de `asadmin`.

## NetBeans

Abre la carpeta con Archivo → Abrir proyecto. Es un proyecto Ant de formato libre y muestra estas carpetas: Source Packages, Test Packages, Web Pages, Base de datos y Documentación. Las acciones Build, Clean, Rebuild, Run y Test corresponden a los targets `dist`, `clean`, `rebuild`, `run` y `test`. El menú contextual también incluye `load-db`, `setup-db`, iniciar servidor y detener servidor. Usa JDK 21 para Ant (Herramientas → Opciones → Java → Ant).

## Usuarios de prueba

Todos usan la contraseña **`Sigma2026!`**. Puedes entrar con el número de empleado o con el correo.

| Usuario | Rol | Departamento | Puede |
|---|---|---|---|
| E1001 · gerencia@sigma.local | GERENCIA | Gerencia | Todo lo de consulta, alta de usuarios, cambiar prioridad, excepción de garantía, gestionar solicitudes, bitácora |
| E1002 · jefe.quimica@sigma.local | JEFE_DEPTO | Química Analítica | Solicitudes, activos y calendario de su departamento |
| E1006 · jefe.mineralogia@sigma.local | JEFE_DEPTO | Mineralogía | Igual que el anterior, para Mineralogía |
| E1003 · mantenimiento@sigma.local | ENCARGADO_MANT | Mantenimiento y S.A. | Gestionar solicitudes, asignar técnicos, excepción de garantía, calendario de cualquier activo |
| E1004 · calidad@sigma.local | CALIDAD | Calidad | Solo consulta y bitácora |
| E1005 · tecnico@sigma.local | TECNICO | Mantenimiento y S.A. | Cambiar el estado de las solicitudes que tiene asignadas |

**Administración de usuarios (solo Gerencia, menú Usuarios):**
- **Alta:** número de empleado, nombre, correo, rol, departamento y contraseña (mínimo 8 caracteres). El número de empleado y el correo no se pueden repetir, y la contraseña se guarda con hash PBKDF2.
- **Editar** (`vistas/usuarios/form.xhtml`): nombre, correo, rol y departamento. El número de empleado no cambia, y Gerencia no puede quitarse su propio rol.
- **Activar o desactivar:** un usuario inactivo no puede iniciar sesión. Nadie puede desactivarse a sí mismo.
- **Restablecer contraseña:** para cuando un usuario la olvida.

**Mi contraseña** (enlace junto a «Cerrar sesión», `vistas/cuenta/contrasena.xhtml`): cualquier usuario cambia su contraseña escribiendo la actual.

**Departamentos:** además del alta y de activar o desactivar, se puede editar el nombre (la clave no cambia).

Todos estos cambios quedan en la bitácora.

La semilla trae 6 departamentos, 9 activos, el programa 2026 y 7 solicitudes en distintos estados. En el programa 2026, **septiembre está saturado** con 5 preventivos internos (el umbral es 4).

## Reglas implementadas

- **Folio:** es un UUID (`FolioReglas.nuevo()`), único en la base. En pantallas y mensajes se muestra su forma corta, los primeros 8 caracteres en mayúsculas (`3F2A9C1E`), y el UUID completo aparece en el detalle.
- **Garantía/póliza:** si el activo tiene garantía o póliza, el ejecutor INTERNO se rechaza. La excepción solo la registran GERENCIA o ENCARGADO_MANT, con motivo, y queda en bitácora.
- **Bloqueo de calidad:** si el activo impacta calidad, la solicitud EN_PROCESO lo pasa a BLOQUEADO. Al concluir, cancelar o eliminar vuelve a OPERATIVO, salvo que otra solicitud del mismo activo siga en curso.
- **Transiciones válidas:** las definidas en la SPEC. Concluir exige capturar el trabajo realizado.
- **Prioridad:** solo GERENCIA la cambia, con motivo. La bitácora registra quién la cambió, de qué valor y a cuál.
- **Fila visible:** ordena por prioridad y, a igual prioridad, por antigüedad (fecha de solicitud). La posición aparece en el índice, en la cola y en el detalle.
- **CRUD de solicitudes:**
  - **Lista** (`lista.xhtml`): filtros y acciones por renglón (Ver, Editar, Eliminar).
  - **Crear y editar:** en el panel deslizable (`componentes/panelSolicitud.xhtml`), con `?nueva=true` o `?editar=ID`.
  - **Ver** (`detalle.xhtml`): datos, historial y acciones del ciclo de vida.
  - **Editar:** solo mientras está *Pendiente*, y solo el solicitante, GERENCIA o ENCARGADO_MANT. La prioridad no se edita ahí: la cambia GERENCIA con motivo.
  - **Eliminar:** solo GERENCIA y ENCARGADO_MANT, con confirmación. Borra la solicitud y sus evidencias; la bitácora conserva qué se eliminó y quién lo hizo.
- **Evidencias fotográficas** (detalle de la solicitud):
  - **Formatos:** JPG, PNG o WEBP, reconocidos por su contenido. Hasta 10 MB por foto y 10 por envío.
  - **Quién sube:** el solicitante, el técnico asignado, GERENCIA y ENCARGADO_MANT; no en solicitudes canceladas. CALIDAD solo las ve.
  - **Quién quita:** quien subió la foto, GERENCIA o ENCARGADO_MANT.
  - **Dónde se guardan:** en disco, en `~/.sigma-sgm/evidencias/AAAA/FOLIO/uuid.ext` del usuario que corre Payara. Se cambia con la propiedad del sistema `sgm.evidencias.dir` o la variable `SGM_EVIDENCIAS_DIR`.
  - **En la base** (`evidencias_mantenimiento`) quedan la ruta, el SHA-256, el tamaño, quién la subió y cuándo.
  - **Cómo se ven:** las entrega `/evidencia?id=N`, solo con sesión iniciada.
  - **Al eliminar la solicitud** se borran también sus archivos.
- **Calendario:** el Jefe de departamento edita solo los activos de su departamento y el Encargado edita cualquiera. Si el mes ya tiene 4 o más preventivos internos (`CalendarioReglas.UMBRAL_SATURACION`), se muestra una advertencia, pero el registro no se bloquea. La calibración no puede quedar antes del preventivo. Marcar como realizado en otro mes exige justificación.
- **Bitácora inmutable:** un trigger de PostgreSQL rechaza `UPDATE`, `DELETE` y `TRUNCATE`.
