#!/usr/bin/env python3
"""Genera el PDF y el zip de la entrega C4 (DWEA) de SIGMA-SGM.

Uso (desde la carpeta del proyecto "web page"):
    python3 docs/entrega/generar_entrega.py

Salida en entrega-out/ (ignorada por git):
    DWEA-A-C4_SIGMA-SGM.pdf
    DWEA-A-C4_SIGMA-SGM.zip  -> PDF + script SQL (.txt) + proyecto (zip) + enlace (.txt)

Los datos de la portada se editan en portada.json (junto a este script).
"""
import html
import json
import re
import shutil
import subprocess
import sys
import zipfile
from datetime import date
from pathlib import Path

AQUI = Path(__file__).resolve().parent
PROYECTO = AQUI.parent.parent
NOMBRE = "DWEA-A-C4_SIGMA-SGM"
SALIDA = PROYECTO / "entrega-out"
DIAGRAMAS = AQUI / "diagramas"
CAPTURAS = AQUI / "capturas"
PRUEBAS = AQUI / "pruebas"
LOGO = PROYECTO / "web" / "resources" / "img" / "logo-sgm-600.png"
REPO = "https://github.com/AlejandroVill7/SGM-agil"

# docs/ no va en el proyecto: los diagramas y capturas ya están dentro del PDF (y ahí vive este script)
EXCLUIR_PROYECTO = {".runtime", "build", "dist", "lib", "entrega-out", "nbproject/private", ".git", "docs"}

# ---------------------------------------------------------------- markdown mínimo


def inline(texto: str) -> str:
    t = html.escape(texto, quote=False)
    t = re.sub(r"`([^`]+)`", r"<code>\1</code>", t)
    t = re.sub(r"\*\*([^*]+)\*\*", r"<strong>\1</strong>", t)
    t = re.sub(r"(?<![\w*])\*([^*\n]+)\*(?!\w)", r"<em>\1</em>", t)
    return t


def md_a_html(md: str, nivel_base: int = 0) -> str:
    """Convierte el subconjunto de Markdown que usan los README de la entrega."""
    out, parrafo, lista, tabla = [], [], [], []

    def cerrar():
        if parrafo:
            out.append("<p>" + inline(" ".join(parrafo)) + "</p>")
            parrafo.clear()
        if lista:
            out.append("<ul>" + "".join(f"<li>{inline(i)}</li>" for i in lista) + "</ul>")
            lista.clear()
        if tabla:
            filas = [f for f in tabla if not re.match(r"^\|\s*:?-{2,}", f)]
            celdas = [[c.strip() for c in f.strip().strip("|").split("|")] for f in filas]
            h = "<table><thead><tr>" + "".join(f"<th>{inline(c)}</th>" for c in celdas[0]) + "</tr></thead><tbody>"
            for fila in celdas[1:]:
                h += "<tr>" + "".join(f"<td>{inline(c)}</td>" for c in fila) + "</tr>"
            out.append(h + "</tbody></table>")
            tabla.clear()

    for linea in md.splitlines():
        s = linea.rstrip()
        m = re.match(r"^(#{1,6})\s+(.*)", s)
        if m:
            cerrar()
            n = min(len(m.group(1)) + nivel_base, 6)
            out.append(f"<h{n}>{inline(m.group(2))}</h{n}>")
        elif s.startswith("|"):
            if parrafo or lista:
                cerrar()
            tabla.append(s)
        elif re.match(r"^\s*[-*]\s+", s):
            if parrafo or tabla:
                cerrar()
            lista.append(re.sub(r"^\s*[-*]\s+", "", s))
        elif not s.strip():
            cerrar()
        else:
            if tabla or lista:
                cerrar()
            parrafo.append(s.strip())
    cerrar()
    return "\n".join(out)


# ---------------------------------------------------------------- secciones


def descripciones_diagramas() -> dict:
    """Mapa 'NN-nombre' -> (titulo, html de la descripción) a partir del README de diagramas."""
    texto = (DIAGRAMAS / "README.md").read_text(encoding="utf-8")
    res = {}
    for m in re.finditer(r"^\*\*([0-9]{2}[a-z]?-[\w-]+) — ([^*]+?)\*\*\s*(.*)$", texto, re.M):
        res[m.group(1)] = (m.group(2).strip().rstrip("."), inline(m.group(3)))
    return res


def figura(ruta: Path, titulo: str, desc: str, n: int, clase: str = "") -> str:
    rel = ruta.as_uri()
    if clase != "captura" and ruta.suffix == ".png":
        from PIL import Image
        with Image.open(ruta) as im:
            ancho, alto = im.size
        clase = "diagrama horizontal" if ancho / alto > 1.15 else "diagrama"
    return (f'<figure class="{clase}"><img src="{rel}" alt="{html.escape(titulo)}">'
            f"<figcaption><strong>Figura {n}.</strong> {html.escape(titulo)}</figcaption>"
            f'<div class="desc">{desc}</div></figure>')


GRUPOS = [
    ("1. Modelo de presentación y de navegación", ["01", "01b", "01c", "02", "02a", "02b", "02e", "02c", "02d"]),
    ("2. Modelo de datos", ["03", "04", "04b"]),
    ("3. Diagramas de secuencia", ["05", "06", "07", "08", "17", "09", "10", "11", "15", "16"]),
    ("4. Diagramas de interacción de la funcionalidad realizada", ["12", "13"]),
    ("5. Arquitectura (complemento)", ["14"]),
]


def seccion_diagramas(contador: list) -> str:
    desc = descripciones_diagramas()
    imagenes = {p.stem: p for p in DIAGRAMAS.glob("*.svg")} or {p.stem: p for p in DIAGRAMAS.glob("*.png")}
    pngs = {p.stem: p for p in DIAGRAMAS.glob("*.png")}
    usados, partes = set(), []
    for titulo, prefijos in GRUPOS:
        partes.append(f'<h1 class="salto">{titulo}</h1>')
        if titulo.startswith("1."):
            partes.append("<p>Notación UWE según Kappel, Pröll, Reich y Retschitzegger, <em>Web Engineering</em>, "
                          "cap. 3 (figuras 3-5 a 3-11). Todos los diagramas se elaboraron a partir del código "
                          "real del proyecto.</p>")
        for pref in prefijos:
            for stem in sorted(imagenes):
                if stem.split("-")[0] == pref and stem not in usados:
                    usados.add(stem)
                    t, d = desc.get(stem, (stem, ""))
                    img = imagenes[stem]
                    # los SVG muy anchos se ven mejor como PNG en impresión
                    if img.suffix == ".svg" and stem in pngs:
                        img = pngs[stem]
                    contador[0] += 1
                    partes.append(figura(img, f"{stem} — {t}", d, contador[0]))
    # cualquier diagrama no clasificado
    for stem in sorted(set(imagenes) - usados):
        t, d = desc.get(stem, (stem, ""))
        contador[0] += 1
        partes.append(figura(pngs.get(stem, imagenes[stem]), f"{stem} — {t}", d, contador[0]))
    return "\n".join(partes)


def seccion_pruebas(contador: list) -> str:
    md = (PRUEBAS / "casos-de-prueba.md").read_text(encoding="utf-8")
    partes = ['<h1 class="salto">6. Captura de ejecución de las pruebas</h1>', md_a_html(md, nivel_base=1)]
    # pies de figura desde la tabla de casos: fila con ID CP-xx y nombre de captura
    pies = {}
    for fila in md.splitlines():
        if fila.startswith("|") and "CP-" in fila:
            celdas = [c.strip() for c in fila.strip("|").split("|")]
            for c in celdas:
                for archivo in re.findall(r"([0-9]{2}-[\w-]+\.png)", c):
                    pies.setdefault(archivo, f"{celdas[0]} · {re.sub(r'[`*]', '', celdas[2] if len(celdas) > 2 else '')}")
    partes.append('<h2 class="salto">6.1 Capturas</h2>')
    for img in sorted(CAPTURAS.glob("*.png")):
        pie = pies.get(img.name, img.stem.split("-", 1)[-1].replace("-", " ").capitalize())
        contador[0] += 1
        partes.append(figura(img, f"{img.name} — {pie}", "", contador[0], "captura"))
    return "\n".join(partes)


def portada(datos: dict) -> str:
    integrantes = "".join(f"<li>{html.escape(i)}</li>" for i in datos["integrantes"])
    return f"""
<section class="portada">
  <div class="inst">{html.escape(datos['institucion'])}</div>
  <div class="carrera">{html.escape(datos['carrera'])}</div>
  <div class="materia">{html.escape(datos['materia'])}</div>
  <img class="logo" src="{LOGO.as_uri()}" alt="Servicio Geológico Mexicano">
  <h1 class="titulo">{html.escape(datos['proyecto'])}</h1>
  <div class="subtitulo">{html.escape(datos['subtitulo'])}</div>
  <div class="actividad">{html.escape(datos['actividad'])}</div>
  <div class="bloque"><h3>Equipo</h3><ul>{integrantes}</ul></div>
  <div class="bloque"><h3>Docente</h3><p>{html.escape(datos['docente'])}</p></div>
  <div class="pie">Grupo {html.escape(datos['grupo'])} · {html.escape(datos['lugar'])} · {html.escape(datos['fecha'])}</div>
</section>"""


def seccion_intro() -> str:
    return f"""
<h1 class="salto">Introducción</h1>
<p><strong>SIGMA-SGM</strong> (Sistema Integral de Gestión de Mantenimiento y Calibración) es una aplicación web
empresarial para el Servicio Geológico Mexicano, Centro Experimental Oaxaca. Atiende al Departamento de
Mantenimiento y Servicios Auxiliares y a los departamentos técnicos del centro, acreditado en ISO/IEC 17025.</p>
<p>Funcionalidad realizada hasta el momento: inicio de sesión por rol; panel de Gerencia con indicadores y
gráficas; activos (equipos, inmuebles y sistemas con alta progresiva, búsqueda por código, inventario o serie, y
bandera de garantía y póliza); solicitudes de mantenimiento con folio UUID, prioridad, estados, posición en la
fila, bloqueo de calidad, validación de Calidad con firma dibujada, evidencias fotográficas y PDF formal de cada
solicitud; permisos del Técnico (solo ve lo que tiene asignado); calendario anual compartido con alerta de meses
saturados, control de programado contra real y enlace de cada marca con su solicitud; catálogo de departamentos;
administración de usuarios con filtros y cambio de contraseña; filtros que se aplican sin botón; y bitácora de
auditoría inmutable y paginada.</p>
<h2>Tecnología</h2>
<ul>
<li>Jakarta EE 10: Jakarta Faces 4 (Facelets), CDI 4, Enterprise Beans <code>@Stateless</code> y Jakarta Persistence 3.1 (EclipseLink).</li>
<li>Payara Server 7 (compatible con GlassFish 7), JDK 21, un solo WAR <code>sgm.war</code>.</li>
<li>PostgreSQL vía JNDI <code>jdbc/sigmaSGM</code>; proyecto NetBeans con Apache Ant; pruebas con JUnit 5.</li>
<li>Organización por módulos (<code>sgm.&lt;modulo&gt;.modelo | datos | negocio | controlador</code>) y web con plantillas, vistas y componentes.</li>
</ul>
<p>Repositorio: <code>{REPO}</code></p>"""


CSS = """
@page { size: Letter; margin: 16mm 14mm 16mm 14mm; }
body { font-family: "Liberation Sans", Arial, sans-serif; font-size: 10.5pt; color: #222; line-height: 1.4; }
h1 { color: #691932; font-size: 18pt; border-bottom: 2px solid #BE9659; padding-bottom: 4px; margin: 0 0 10px; }
h2 { color: #A22044; font-size: 13.5pt; margin: 16px 0 6px; }
h3 { color: #691932; font-size: 11.5pt; margin: 12px 0 4px; }
.salto { break-before: page; }
code { font-family: "Liberation Mono", monospace; font-size: 9pt; background: #f4eef0; padding: 0 3px; border-radius: 3px; }
table { border-collapse: collapse; width: 100%; font-size: 8pt; margin: 8px 0 14px; }
th, td { border: 1px solid #cfc4c8; padding: 3px 5px; vertical-align: top; text-align: left; }
th { background: #691932; color: #fff; }
tr { break-inside: avoid; }
figure { margin: 10px 0 18px; break-inside: avoid; text-align: center; }
figure img { max-width: 100%; max-height: 225mm; object-fit: contain; border: 1px solid #ddd; }
figure.captura img { max-height: 200mm; }
@page horizontal { size: Letter landscape; margin: 12mm; }
figure.diagrama { break-before: page; }
figure.horizontal { page: horizontal; }
figure.diagrama img { max-height: 205mm; }
figure.horizontal img { max-height: 160mm; }
figcaption { font-size: 9pt; color: #444; margin-top: 4px; }
.desc { font-size: 9pt; text-align: justify; color: #333; margin-top: 4px; }
.portada { height: 245mm; display: flex; flex-direction: column; align-items: center; text-align: center; }
.portada .inst { font-size: 16pt; font-weight: bold; color: #691932; margin-top: 4mm; }
.portada .carrera { font-size: 12pt; margin-top: 2mm; }
.portada .materia { font-size: 12pt; margin-top: 1mm; color: #555; }
.portada .logo { width: 70mm; margin: 14mm 0 6mm; }
.portada .titulo { border: none; font-size: 26pt; margin: 0; color: #A22044; }
.portada .subtitulo { font-size: 12.5pt; margin-top: 2mm; max-width: 150mm; }
.portada .actividad { font-size: 12pt; margin: 8mm 0 6mm; font-weight: bold; color: #691932; }
.portada .bloque h3 { margin: 4mm 0 1mm; }
.portada .bloque ul { list-style: none; padding: 0; margin: 0; }
.portada .pie { margin-top: auto; font-size: 11pt; color: #444; border-top: 1px solid #BE9659; padding-top: 3mm; width: 100%; }
.indice li { margin: 2px 0; }
"""


def construir_html(datos: dict) -> str:
    contador = [0]
    cuerpo = [portada(datos),
              '<h1 class="salto">Contenido</h1><ol class="indice">'
              "<li>Introducción</li><li>Modelo de presentación y de navegación</li><li>Modelo de datos</li>"
              "<li>Diagramas de secuencia</li><li>Diagramas de interacción de la funcionalidad realizada</li>"
              "<li>Arquitectura (complemento)</li><li>Captura de ejecución de las pruebas</li></ol>",
              seccion_intro(), seccion_diagramas(contador), seccion_pruebas(contador)]
    return ("<!doctype html><html lang='es'><head><meta charset='utf-8'><title>" + NOMBRE +
            "</title><style>" + CSS + "</style></head><body>" + "\n".join(cuerpo) + "</body></html>")


def chrome() -> str:
    for c in ("google-chrome", "chromium", "chromium-browser"):
        if shutil.which(c):
            return c
    sys.exit("No se encontró Chrome/Chromium para imprimir el PDF.")


def zip_proyecto(destino: Path):
    with zipfile.ZipFile(destino, "w", zipfile.ZIP_DEFLATED) as z:
        for p in sorted(PROYECTO.rglob("*")):
            rel = p.relative_to(PROYECTO)
            partes = rel.as_posix()
            if any(partes == e or partes.startswith(e + "/") for e in EXCLUIR_PROYECTO):
                continue
            if rel.name == "build.properties" or rel.suffix == ".py" or p.is_dir():
                continue
            z.write(p, Path("SIGMA-SGM") / rel)


def main():
    datos = json.loads((AQUI / "portada.json").read_text(encoding="utf-8"))
    datos.setdefault("fecha", date.today().strftime("%d/%m/%Y"))
    SALIDA.mkdir(exist_ok=True)
    html_path = SALIDA / f"{NOMBRE}.html"
    pdf_path = SALIDA / f"{NOMBRE}.pdf"
    html_path.write_text(construir_html(datos), encoding="utf-8")
    subprocess.run([chrome(), "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                    "--allow-file-access-from-files", f"--print-to-pdf={pdf_path}", html_path.as_uri()],
                   check=True, capture_output=True)

    carpeta = SALIDA / NOMBRE
    if carpeta.exists():
        shutil.rmtree(carpeta)
    carpeta.mkdir()
    shutil.copy(pdf_path, carpeta / pdf_path.name)
    shutil.copy(PROYECTO / "db" / "sigma_sgm.sql", carpeta / "script_bd_sigma_sgm.txt")
    zip_proyecto(carpeta / "proyecto_SIGMA-SGM.zip")
    (carpeta / "enlace_proyecto.txt").write_text(
        "SIGMA-SGM — Sistema Integral de Gestión de Mantenimiento y Calibración\n"
        f"Repositorio con las clases y páginas del proyecto: {REPO}\n"
        "Rama principal: main\n"
        "El proyecto completo (NetBeans, Ant) también va en proyecto_SIGMA-SGM.zip dentro de este paquete.\n",
        encoding="utf-8")
    zip_final = SALIDA / f"{NOMBRE}.zip"
    with zipfile.ZipFile(zip_final, "w", zipfile.ZIP_DEFLATED) as z:
        for p in sorted(carpeta.rglob("*")):
            z.write(p, Path(NOMBRE) / p.relative_to(carpeta))
    print(pdf_path)
    print(zip_final)


if __name__ == "__main__":
    main()
