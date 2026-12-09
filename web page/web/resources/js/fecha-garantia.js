/*
 * Formulario de activo: límites del campo «Fin de garantía» según la casilla «Garantía vigente».
 *
 * - Marcada: la fecha es obligatoria y va de hoy a hoy + 20 años.
 * - Sin marcar: la fecha es opcional y solo puede ser hoy o del pasado (una garantía que ya venció).
 *
 * Es solo ayuda en el navegador: ActivoReglas.validarGarantia vuelve a validar todo en el servidor.
 */
(function () {
    document.querySelectorAll('input[data-garantia]').forEach(function (fecha) {
        var casilla = document.getElementById(fecha.dataset.garantia);
        if (!casilla) {
            return;
        }
        function ajustar() {
            if (casilla.checked) {
                fecha.min = fecha.dataset.hoy;
                fecha.max = fecha.dataset.max;
                fecha.required = true;
            } else {
                fecha.removeAttribute('min');
                fecha.max = fecha.dataset.hoy;
                fecha.required = false;
            }
        }
        casilla.addEventListener('change', ajustar);
        ajustar();
    });
})();
