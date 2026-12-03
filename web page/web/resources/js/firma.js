/*
 * Recuadro para dibujar la firma de calidad (componentes/modalFirmaCalidad.xhtml).
 *
 * Usa Pointer Events: el mismo código sirve con el mouse, el dedo y el lápiz.
 * Busca sus elementos por atributos data-firma-*: el canvas, el campo oculto donde deja el PNG
 * (como data URL), el botón «Volver a intentar» y el botón «✓ Firmar», que queda deshabilitado
 * hasta que haya un trazo. El servidor vuelve a validar la imagen al firmar.
 */
(function () {
    var canvas = document.querySelector('[data-firma-canvas]');
    if (!canvas) {
        return;
    }
    var formulario = canvas.closest('form');
    var campo = formulario.querySelector('[data-firma-dato]');
    var btnFirmar = formulario.querySelector('[data-firma-confirmar]');
    var btnBorrar = formulario.querySelector('[data-firma-borrar]');
    var lapiz = canvas.getContext('2d');
    var dibujando = false;

    // Un pixel del canvas por pixel real de pantalla, para que el trazo salga nítido
    var escala = window.devicePixelRatio || 1;
    canvas.width = Math.round(canvas.clientWidth * escala);
    canvas.height = Math.round(canvas.clientHeight * escala);
    lapiz.scale(escala, escala);
    lapiz.lineWidth = 2.5;
    lapiz.lineCap = 'round';
    lapiz.lineJoin = 'round';
    lapiz.strokeStyle = '#26262b';

    function punto(evento) {
        var c = canvas.getBoundingClientRect();
        return { x: evento.clientX - c.left - canvas.clientLeft, y: evento.clientY - c.top - canvas.clientTop };
    }

    function limpiar() {
        lapiz.clearRect(0, 0, canvas.clientWidth, canvas.clientHeight);
        campo.value = '';
        btnFirmar.disabled = true;
    }

    canvas.addEventListener('pointerdown', function (evento) {
        dibujando = true;
        canvas.setPointerCapture(evento.pointerId);
        var p = punto(evento);
        lapiz.beginPath();
        lapiz.moveTo(p.x, p.y);
        lapiz.lineTo(p.x, p.y);   // un toque sin mover deja un punto
        lapiz.stroke();
    });

    canvas.addEventListener('pointermove', function (evento) {
        if (!dibujando) {
            return;
        }
        var p = punto(evento);
        lapiz.lineTo(p.x, p.y);
        lapiz.stroke();
    });

    // Al terminar cada trazo se guarda la imagen y se habilita «✓ Firmar»
    function terminarTrazo() {
        if (!dibujando) {
            return;
        }
        dibujando = false;
        campo.value = canvas.toDataURL('image/png');
        btnFirmar.disabled = false;
    }
    canvas.addEventListener('pointerup', terminarTrazo);
    canvas.addEventListener('pointercancel', terminarTrazo);

    btnBorrar.addEventListener('click', limpiar);
    limpiar();
})();
