# Diagramas de la entrega C4 — SIGMA-SGM

Notación UWE según Kappel et al., *Web Engineering*, cap. 3, figuras 3-5 a 3-11; la arquitectura sigue la §4.5 (figuras 4-4 y 4-5). Los estereotipos UML van entre «» y en inglés, como en el libro. Todos los diagramas se hicieron a partir del código real (`source/`, `web/`, `db/sigma_sgm.sql`). Las fuentes PlantUML están en `docs/diagramas/` y las imágenes (PNG y SVG) en esta carpeta.

## 1. Modelo de navegación (hipertexto)

**01-navegacion — Modelo de estructura de hipertexto (Fig. 3-7).** Los nodos «navigation class» (Indice, Usuario, Activo, SolicitudMantenimiento, ProgramaAnual, Departamento, Bitacora) están unidos por asociaciones dirigidas «navigation link». Las «process class» marcan dónde empieza un proceso de negocio (Login, AltaEdicionActivo, RegistrarSolicitud, GestionarSolicitud, ProgramarMover, MarcarRealizado, AltaDepartamento) y se llega a ellas por «process link». Una nota indica qué rol puede seguir cada enlace, según AuthFilter, SesionBean y los servicios EJB.

**01b-modelo-acceso — Modelo de acceso (Fig. 3-8).** Refina el modelo anterior con estructuras de acceso. MenuPrincipal es un «menu» (tarjetas de index.xhtml y menu.xhtml, que funciona como landmark). Los «index» son ListaActivos, ColaSolicitudes, MisSolicitudes, HistorialSolicitud, CalendarioAnual, ListaDepartamentos y RegistrosBitacora. Los «query» son BuscarActivo por código, inventario, serie o nombre, FiltrarSolicitudes, FiltrarCalendario y FiltrarBitacora. Hay además un «guided tour» que va de un activo a la nueva solicitud y luego a su detalle. Cada elemento indica el .xhtml y el id del componente Faces que lo implementa.

**01c-mapa-paginas — Mapa de páginas y outcomes (complemento técnico).** Muestra la navegación real entre archivos .xhtml, con las acciones y outcomes (`?faces-redirect=true`) en las flechas, las decisiones de AuthFilter (redirección a login, 403 a error.xhtml), las restricciones por rol de `ROLES_POR_RUTA` y las páginas de error que declara web.xml.

## 2. Modelo de presentación

**02-presentacion — Páginas login, índice y lista de activos (Fig. 3-9).** Usa composición anidada: «page» → «presentation unit» → elementos «text», «image», «anchor», «anchor collection», «input form» y «button». Los campos de cada formulario se detallan como «text input» y «selection». Cada elemento indica la propiedad EL o la acción del bean que lo respalda.

**02a-presentacion-detalle — Página de detalle de solicitud.** Contiene las unidades Solicitud, CambiarEstado, AsignarTecnico, CambiarPrioridad, Ejecutor e Historial, cada una con su condición `rendered` (puedeCambiarEstado, puedeGestionar, puedeCambiarPrioridad) y los campos y botones reales de detalle.xhtml.

**02b-presentacion-calendario — Página del calendario anual.** Contiene las unidades de filtros (año, departamento y tipo), la cuadrícula con chips seleccionables y la fila de carga por mes con marca de saturación, el formulario Programar o mover y el panel Marcar realizado con mes real y justificación.

**02c-composicion-facelets — Composición técnica de Facelets.** Muestra la plantilla `template.xhtml` con sus `ui:insert` (metadata, titulo, top, content), los fragmentos que incluye con `ui:include` (encabezado, menú y mensajes) y las 12 vistas que la usan mediante `ui:define`. También indica qué componente compuesto (`sgm:tarjetaModulo`, `badgeEstado`, `badgePrioridad`, `campoFormulario`) usa cada vista.

**02d-maquetas — Wireframes.** Maquetas en Salt del índice de módulos y del calendario anual. Los datos salen de la semilla para el usuario Encargado de mantenimiento: conteo por estado, posición en la fila y septiembre saturado con 5 preventivos internos.

## 3. Modelo de contenido y de datos

**03-modelo-datos-er — Modelo relacional.** Muestra las 7 tablas de `db/sigma_sgm.sql` con su PK, sus FK, tipos, NULL/NOT NULL, UNIQUE (simples y compuestas) y las CHECK principales. Las cardinalidades van en notación pata de gallo. Las FK que admiten nulos son opcionales (tecnico_id, autorizada_por y usuario_id de la bitácora), y la bitácora es inmutable por triggers.

**04-modelo-clases-entidades — Modelo de contenido (Fig. 3-5).** Diagrama de clases de las 7 entidades JPA y los 9 enums, organizado por paquete de módulo. Todas las asociaciones son `@ManyToOne` con su multiplicidad. Incluye en notas los invariantes del folio, de la excepción de garantía, de la conclusión con trabajo realizado y del desfase en el calendario.

**04b-estados-solicitud — Máquinas de estado (Fig. 3-6).** La primera es la de SolicitudMantenimiento (PENDIENTE, EN_PROCESO, ESPERA_PROVEEDOR, CONCLUIDO, CANCELADO), con eventos `cambiarEstado(...)`, guardas como `[trabajo_realizado != null]` y la acción de bloquear o desbloquear el activo cuando impacta la calidad. La segunda es la de ProgramaAnual (PROGRAMADO, REPROGRAMADO, REALIZADO), con la regla de mantenimiento antes de calibración y la justificación del desfase.

## 4. Diagramas de secuencia (Fig. 3-11)

Cada secuencia va en un marco `sd`. Sus líneas de vida siguen las capas reales: actor, «page», «input form», «controller» (bean CDI), «service» (EJB), «rules», «data access» (facade), «entity manager» y PostgreSQL. Los rechazos se modelan con `alt`/`opt` como `ReglaNegocioException` → `FacesUtil.error` → FacesMessage.

**05-seq-login — Iniciar sesión.** AuthFilter redirige al login a quien no tiene sesión. Después, `LoginBean.entrar()` llama a `AuthService.autenticar()`, que hace `UsuarioFacade.buscarPorIdentificador()` y verifica con PBKDF2. Se registra LOGIN o LOGIN_FALLIDO en la bitácora, se ejecutan `changeSessionId()` y `SesionBean.iniciar()`, y la petición se redirige a /index con el filtro aplicando el rol.

**06-seq-alta-activo — Registrar activo.** La página form.xhtml ejecuta su viewAction `cargar()`. Al guardar se llama a `ActivoService.guardar()`, que valida usuario vigente, departamento, permiso por departamento, código único (`existeCodigo`), año y fecha de garantía. Si todo pasa, hace `createAndFlush` y registra ALTA en la bitácora; luego redirige a la lista.

**07-seq-registrar-solicitud — Registrar solicitud.** Primero se aplica la regla de garantía o póliza (`GarantiaReglas.validar`). El folio se obtiene con `LOCK TABLE … SHARE ROW EXCLUSIVE` y `SELECT MAX(consecutivo)`, y luego `FolioReglas` lo formatea como SM-AAAA-NNNN. Se hace el INSERT, se registra ALTA y, si hubo excepción, EXCEPCION_GARANTIA en la bitácora. Al final se calcula la posición en la fila con `FilaReglas.posiciones`.

**08-seq-cambiar-estado-solicitud — Cambiar estado.** Primero se verifica el permiso: gestor, técnico asignado o solicitante que cancela. Luego `SolicitudReglas.validarTransicion` revisa la transición y el trabajo realizado, se actualizan las fechas y `estadoActivoTras` decide si hay bloqueo de calidad (EN_PROCESO → activo BLOQUEADO) o desbloqueo. Los cambios se guardan por dirty checking al hacer commit JTA.

**09-seq-cambiar-prioridad — Cambiar prioridad.** La solicitud debe estar abierta y `validarCambioPrioridad` exige que el rol sea Gerencia, que la prioridad cambie y que haya motivo. Se registra CAMBIO_PRIORIDAD en la bitácora, indicando quién la cambió y de qué valor a cuál, y se recalcula la posición en la fila.

**10-seq-programar-calendario — Programar o mover.** Se validan el mes, el permiso por rol y departamento y que el registro no esté ya realizado, y se aplica la regla de mantenimiento antes de calibración. La saturación se calcula con `cargaPreventivaInterna` y `advertenciaSaturacion`: produce una advertencia que no bloquea. Después se hace el alta (PROGRAMAR) o el movimiento (REPROGRAMAR) y se refresca la cuadrícula.

**11-seq-marcar-realizado — Marcar realizado.** Al seleccionar un chip se abre el panel. Luego `marcarRealizado()` verifica el permiso y aplica `validarDesfase`, que exige justificación si el mes real es distinto del programado. Se actualiza el registro, se escribe MARCAR_REALIZADO en la bitácora y la base de datos refuerza la regla con la CHECK `ck_programa_desfase`.

## 5. Interacción

**12-interaccion-general — Diagrama de comunicación.** Muestra los objetos (filtro, páginas, controladores, servicios, facades y EntityManager) y los mensajes numerados de forma anidada (1, 2.1, 2.1.1, …) del flujo principal: login → índice → registrar solicitud → cambiar estado → programar en el calendario.

**13-interaccion-vision-general — Visión general de la interacción (Fig. 3-10).** Es un diagrama de actividad dentro de un marco `sd`. Sus nodos son `ref sd` que remiten a las secuencias 05 a 11 y se conectan con decisiones: credenciales válidas, si el activo existe, si Gerencia reordena la fila y un ciclo hasta que la solicitud quede CONCLUIDO o CANCELADO.

## 6. Arquitectura

**14-arquitectura — Arquitectura en N capas y despliegue (Fig. 4-4 y 4-5).** La capa de presentación contiene AuthFilter, FacesServlet (controlador MVC), las vistas Facelets y los beans CDI de cada módulo. La de negocio contiene los servicios EJB `@Stateless` y las clases de reglas puras. La de datos contiene las facades EJB, JPA/EclipseLink con `sigmaPU`, el recurso JNDI `jdbc/sigmaSGM` (pool SigmaPool) y PostgreSQL. Todo se despliega como un solo `sgm.war` en Payara Server 7 y es compatible con GlassFish 7.
