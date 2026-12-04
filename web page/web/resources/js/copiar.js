/* Delegación: también funciona cuando Faces reemplaza la tabla. */
document.addEventListener('click', async function (event) {
    const boton = event.target.closest('.copiar-correo');
    if (!boton) return;
    const correo = boton.dataset.correo;
    let copiado = false;
    try {
        await navigator.clipboard.writeText(correo);
        copiado = true;
    } catch (error) {
        // Respaldo para navegadores sin permiso de portapapeles.
        const temporal = document.createElement('textarea');
        temporal.value = correo;
        temporal.style.position = 'fixed';
        temporal.style.opacity = '0';
        document.body.appendChild(temporal);
        temporal.select();
        try { copiado = document.execCommand('copy'); } catch (error) { /* Se informa abajo. */ }
        temporal.remove();
        boton.focus();
    }
    const estado = boton.querySelector('.copiar-estado');
    estado.textContent = copiado ? '✓ Copiado' : 'No se pudo copiar';
    boton.classList.toggle('correo-copiado', copiado);
    clearTimeout(boton.copiarTemporizador);
    boton.copiarTemporizador = setTimeout(function () {
        estado.textContent = '';
        boton.classList.remove('correo-copiado');
    }, 1500);
});
